package service;

import model.Document;
import model.DocumentCategory;
import model.DocumentVersion;
import model.ResearchProject;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Manages registered documents, genuine physical file archiving via Files.copy,
 * opening local files with java.awt.Desktop, and safe non-destructive version restoration.
 */
public class DocumentService {
    private final DataStore store;
    private final ProjectService projects;
    private final HistoryService history;

    public DocumentService(DataStore store, ProjectService projects, HistoryService history) {
        this.store = store;
        this.projects = projects;
        this.history = history;
    }

    public List<Document> listAccessibleDocuments(User user) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        List<Document> result = new ArrayList<>();
        for (Document d : store.getState().getDocuments()) {
            if (allowed.contains(d.getProjectId())) result.add(d);
        }
        return result;
    }

    public Document findById(String docId) {
        for (Document d : store.getState().getDocuments()) {
            if (d.getId().equals(docId)) return d;
        }
        return null;
    }

    public Document registerDocument(
            User actor,
            String projectId,
            String title,
            String description,
            DocumentCategory category,
            String localFilePath,
            String changeNotes) {
        if (!actor.getPermissions().canManageDocuments()) {
            throw new AppException("You do not have permission to register documents.");
        }
        ResearchProject project = projects.assertAccess(actor, projectId);
        projects.assertWritable(project);

        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.length() < 2) throw new AppException("Document title is required.");

        String id = "doc-" + UUID.randomUUID().toString().substring(0, 8);
        Document doc = new Document(id, projectId, cleanTitle, description, category);

        DataStore.ArchiveResult archived = store.archiveDocumentFile(id, 1, localFilePath);
        String fileName = archived.getFileName().isEmpty() ? DataStore.sanitizeFileName(cleanTitle) : archived.getFileName();
        DocumentVersion v1 = new DocumentVersion(
                1,
                fileName,
                localFilePath == null ? "" : localFilePath.trim(),
                archived.getArchivedPath(),
                archived.isSuccess(),
                archived.getNote(),
                archived.getSizeBytes(),
                actor.getId(),
                (changeNotes == null || changeNotes.trim().isEmpty()) ? "Initial version registered." : changeNotes.trim());
        doc.addVersion(v1);

        store.getState().getDocuments().add(0, doc);
        history.record(projectId, actor.getId(), "DOCUMENT_REGISTERED", "Document Registered",
                "Registered '" + cleanTitle + "' (v1). " + archived.getNote());
        store.save();
        return doc;
    }

    public DocumentVersion addNewVersion(
            User actor,
            String documentId,
            String newLocalFilePath,
            String changeNotes) {
        store.refresh();
        if (!actor.getPermissions().canManageDocuments()) {
            throw new AppException("You do not have permission to update documents.");
        }
        Document doc = findById(documentId);
        if (doc == null) throw new AppException("Document not found.");
        ResearchProject project = projects.assertAccess(actor, doc.getProjectId());
        projects.assertWritable(project);

        if (changeNotes == null || changeNotes.trim().isEmpty()) {
            throw new AppException("Please enter change notes describing what changed in this version.");
        }

        int nextVer = doc.getCurrentVersionNumber() + 1;
        DataStore.ArchiveResult archived = store.archiveDocumentFile(doc.getId(), nextVer, newLocalFilePath);
        String fileName = archived.getFileName().isEmpty() ? "v" + nextVer : archived.getFileName();

        DocumentVersion version = new DocumentVersion(
                nextVer,
                fileName,
                newLocalFilePath == null ? "" : newLocalFilePath.trim(),
                archived.getArchivedPath(),
                archived.isSuccess(),
                archived.getNote(),
                archived.getSizeBytes(),
                actor.getId(),
                changeNotes.trim());
        doc.addVersion(version);

        history.record(project.getId(), actor.getId(), "DOCUMENT_UPDATED", "Document Version Uploaded",
                "Updated '" + doc.getTitle() + "' to v" + nextVer + ". " + archived.getNote());
        store.save();
        return version;
    }

    /**
     * Safely restores an older version by creating a NEW version entry copied from the archived
     * physical file (never overwriting or deleting historical versions).
     */
    public DocumentVersion restoreVersion(User actor, String documentId, int sourceVersionNumber) {
        store.refresh();
        if (!actor.getPermissions().canManageDocuments()) {
            throw new AppException("You do not have permission to restore document versions.");
        }
        Document doc = findById(documentId);
        if (doc == null) throw new AppException("Document not found.");
        ResearchProject project = projects.assertAccess(actor, doc.getProjectId());
        projects.assertWritable(project);

        DocumentVersion targetVer = doc.findVersion(sourceVersionNumber);
        if (targetVer == null) throw new AppException("Requested version v" + sourceVersionNumber + " does not exist.");

        int nextVer = doc.getCurrentVersionNumber() + 1;
        String sourceToCopy = targetVer.isPhysicalBackupCreated() && !targetVer.getArchivedFilePath().isEmpty()
                ? targetVer.getArchivedFilePath()
                : targetVer.getOriginalFilePath();

        DataStore.ArchiveResult copyResult = store.archiveDocumentFile(doc.getId(), nextVer, sourceToCopy);
        String note = copyResult.isSuccess()
                ? "Restored physical file from v" + sourceVersionNumber + " as new version v" + nextVer + "."
                : "Restored metadata from v" + sourceVersionNumber + " (physical file unavailable: " + copyResult.getNote() + ")";

        DocumentVersion restored = new DocumentVersion(
                nextVer,
                targetVer.getOriginalFileName(),
                targetVer.getOriginalFilePath(),
                copyResult.getArchivedPath(),
                copyResult.isSuccess(),
                note,
                copyResult.getSizeBytes(),
                actor.getId(),
                "Restored from version v" + sourceVersionNumber);
        doc.addVersion(restored);

        history.record(project.getId(), actor.getId(), "DOCUMENT_RESTORED", "Document Version Restored",
                "Restored '" + doc.getTitle() + "' from v" + sourceVersionNumber + " into new v" + nextVer + ".");
        store.save();
        return restored;
    }

    /**
     * Opens the archived physical copy (or original local file if present) via java.awt.Desktop.
     */
    public void openVersionFile(User actor, String documentId, int versionNumber) {
        Document doc = findById(documentId);
        if (doc == null) throw new AppException("Document not found.");
        projects.assertAccess(actor, doc.getProjectId());

        DocumentVersion ver = doc.findVersion(versionNumber);
        if (ver == null) throw new AppException("Version v" + versionNumber + " not found.");

        Path pathToOpen = null;
        if (!ver.getArchivedFilePath().isEmpty()) {
            Path archived = Paths.get(ver.getArchivedFilePath());
            if (Files.exists(archived)) pathToOpen = archived;
        }
        if (pathToOpen == null && !ver.getOriginalFilePath().isEmpty()) {
            Path original = Paths.get(ver.getOriginalFilePath());
            if (Files.exists(original)) pathToOpen = original;
        }
        if (pathToOpen == null) {
            throw new AppException("Neither the archived copy nor the original local file exists on disk anymore.");
        }
        if (!Desktop.isDesktopSupported()) {
            throw new AppException("Desktop file opening is not supported on this OS. File path: " + pathToOpen);
        }
        try {
            Desktop.getDesktop().open(pathToOpen.toFile());
        } catch (IOException ex) {
            throw new AppException("Could not open file with system application: " + ex.getMessage(), ex);
        }
    }
}
