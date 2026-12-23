package storage;

import model.DatabaseState;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handles reliable local persistence using standard Java Serialization (.ser),
 * atomic temporary-file writes, automatic corrupted-file quarantine, manual backups,
 * and physical document version archiving via java.nio.file.Files.
 */
public class DataStore {
    private static final DateTimeFormatter BACKUP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Path dataDir;
    private final Path stateFile;
    private final Path backupDir;
    private final Path documentsDir;

    private DatabaseState state;
    private String lastLoadWarning;

    public DataStore() {
        this(Paths.get("data"));
    }

    public DataStore(Path baseDir) {
        this.dataDir = baseDir.toAbsolutePath().normalize();
        this.stateFile = this.dataDir.resolve("rcpms.ser");
        this.backupDir = this.dataDir.resolve("backups");
        this.documentsDir = this.dataDir.resolve("documents");
        ensureDirectories();
        load();
    }

    private void ensureDirectories() {
        try {
            Files.createDirectories(dataDir);
            Files.createDirectories(backupDir);
            Files.createDirectories(documentsDir);
        } catch (IOException ex) {
            throw new AppException("Could not initialize local data folders at " + dataDir, ex);
        }
    }

    public synchronized void load() {
        lastLoadWarning = null;
        if (!Files.exists(stateFile)) {
            this.state = new DatabaseState();
            return;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(stateFile)))) {
            Object obj = ois.readObject();
            if (obj instanceof DatabaseState) {
                this.state = (DatabaseState) obj;
            } else {
                quarantineCorruptedFile("Unexpected data format found in " + stateFile.getFileName());
            }
        } catch (Exception ex) {
            quarantineCorruptedFile("Saved data file was unreadable (" + ex.getClass().getSimpleName() + ").");
        }
    }

    private void quarantineCorruptedFile(String reason) {
        String stamp = LocalDateTime.now().format(BACKUP_FMT);
        Path quarantined = backupDir.resolve("corrupted-" + stamp + ".ser");
        try {
            Files.copy(stateFile, quarantined, StandardCopyOption.REPLACE_EXISTING);
            lastLoadWarning = reason + " A safety copy was moved to " + quarantined.getFileName()
                    + " and a clean empty workspace was opened.";
        } catch (IOException copyEx) {
            lastLoadWarning = reason + " Starting with a clean empty workspace.";
        }
        this.state = new DatabaseState();
    }

    /**
     * Saves the entire DatabaseState safely using a temp file + atomic move fallback
     * so crashes mid-write cannot corrupt existing project data.
     */
    public synchronized void save() {
        ensureDirectories();
        Path tempFile = dataDir.resolve("rcpms.ser.tmp");
        try {
            try (ObjectOutputStream oos = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(tempFile)))) {
                oos.writeObject(state);
                oos.flush();
            }
            try {
                Files.move(tempFile, stateFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicEx) {
                Files.move(tempFile, stateFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new AppException("Failed to save workspace data to disk: " + ex.getMessage(), ex);
        }
    }

    public synchronized Path createBackup(String label) {
        save();
        String cleanLabel = (label == null || label.trim().isEmpty()) ? "manual" : label.trim().replaceAll("[^a-zA-Z0-9_-]", "");
        String fileName = "rcpms-" + cleanLabel + "-" + LocalDateTime.now().format(BACKUP_FMT) + ".ser";
        Path target = backupDir.resolve(fileName);
        try {
            Files.copy(stateFile, target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException ex) {
            throw new AppException("Could not create backup file: " + ex.getMessage(), ex);
        }
    }

    public synchronized List<Path> listBackups() {
        List<Path> list = new ArrayList<>();
        if (!Files.exists(backupDir)) return list;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(backupDir, "*.ser")) {
            for (Path p : stream) {
                list.add(p);
            }
        } catch (IOException ignored) {
            return list;
        }
        list.sort(Collections.reverseOrder());
        return list;
    }

    /**
     * Archives a physical document file safely into data/documents/{docId}/v{version}_{name}.
     * Returns an ArchiveResult indicating honestly whether physical backup succeeded.
     */
    public ArchiveResult archiveDocumentFile(String documentId, int versionNumber, String sourceFilePath) {
        if (sourceFilePath == null || sourceFilePath.trim().isEmpty()) {
            return new ArchiveResult(false, "", 0L, "", "No local file path provided; metadata recorded only.");
        }
        Path source;
        try {
            source = Paths.get(sourceFilePath.trim()).toAbsolutePath().normalize();
        } catch (Exception ex) {
            return new ArchiveResult(false, "", 0L, sourceFilePath, "Invalid file path syntax; no physical backup created.");
        }

        if (!Files.exists(source) || !Files.isRegularFile(source)) {
            return new ArchiveResult(false, "", 0L, source.getFileName().toString(),
                    "Source file was missing or not a regular file; no physical backup created.");
        }
        if (!Files.isReadable(source)) {
            return new ArchiveResult(false, "", 0L, source.getFileName().toString(),
                    "Source file is not readable due to permissions; no physical backup created.");
        }

        String safeName = sanitizeFileName(source.getFileName().toString());
        Path docFolder = documentsDir.resolve(sanitizeFileName(documentId));
        Path target = docFolder.resolve("v" + versionNumber + "_" + safeName);

        try {
            Files.createDirectories(docFolder);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            long size = Files.size(target);
            return new ArchiveResult(true, target.toAbsolutePath().toString(), size,
                    source.getFileName().toString(), "Physical file archived safely.");
        } catch (IOException ex) {
            return new ArchiveResult(false, "", 0L, source.getFileName().toString(),
                    "File copy failed (" + ex.getMessage() + "); no physical backup created.");
        }
    }

    public static String sanitizeFileName(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "file";
        return raw.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public DatabaseState getState() { return state; }
    public Path getDataDir() { return dataDir; }
    public Path getStateFile() { return stateFile; }
    public Path getDocumentsDir() { return documentsDir; }
    public String getLastLoadWarning() { return lastLoadWarning; }

    /** Outcome value returned by physical document archiving. */
    public static class ArchiveResult {
        private final boolean success;
        private final String archivedPath;
        private final long sizeBytes;
        private final String fileName;
        private final String note;

        public ArchiveResult(boolean success, String archivedPath, long sizeBytes, String fileName, String note) {
            this.success = success;
            this.archivedPath = archivedPath;
            this.sizeBytes = sizeBytes;
            this.fileName = fileName;
            this.note = note;
        }

        public boolean isSuccess() { return success; }
        public String getArchivedPath() { return archivedPath; }
        public long getSizeBytes() { return sizeBytes; }
        public String getFileName() { return fileName; }
        public String getNote() { return note; }
    }
}
