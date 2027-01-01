# Research Collaboration & Project Management System

Java desktop application (Swing and Java2D) with PostgreSQL storage through JDBC (`lib/postgresql.jar`).

## 1. Requirements
- **JDK 17 or newer** (standard `javac` and `java` on your `PATH`).
- Works on Windows, macOS, and Linux.
- No `.tsx`, `.ts`, `.html`, `.css`, or `.json` files are used inside the application itself.

## 2. Package & File Structure
```text
java-app/src/
├── Main.java                 # Entry point: loads DataStore, starts LoginFrame
├── model/                    # OOP domain entities, inheritance hierarchy, enums
│   ├── User.java             # Abstract base class (encapsulation + polymorphism)
│   ├── ProjectLeader.java    # Subclass: projects, teams, budgets, archives
│   ├── Researcher.java       # Subclass: tasks, experiments, results, docs
│   ├── Supervisor.java       # Subclass: progress review & result verification
│   ├── PermissionSet.java    # Capability flags enforced inside service/
│   ├── Role.java, ProjectStatus.java, ProjectHealth.java, TaskStatus.java,
│   │   TaskPriority.java, VerificationStatus.java, DocumentCategory.java,
│   │   ExpenseCategory.java, ExpenseStatus.java, ResourceCategory.java,
│   │   CommentTargetType.java, NotificationType.java
│   ├── ResearchProject.java, Task.java, ResearchTemplate.java
│   ├── ResearchActivity.java, ResearchResult.java, QuantitativeMeasurement.java
│   ├── Document.java, DocumentVersion.java, Expense.java, Milestone.java
│   ├── Comment.java, LabResource.java, NotificationItem.java, ProjectHistoryEntry.java
│   └── DatabaseState.java, ProjectMetrics.java, CalendarEvent.java, SearchResultItem.java, TeamWorkloadRow.java
├── storage/
│   ├── PostgresStore.java    # JDBC: PostgreSQL snapshot + readable rcpms_* tables
│   ├── DataStore.java        # Java Serialization (.ser), atomic writes, backups, Files.copy archiving
│   └── AppException.java     # Friendly business/validation error exception
├── service/                  # All business logic, validation, and RBAC enforcement
│   ├── PasswordUtil.java     # Salted PBKDF2WithHmacSHA256 hashing (no plain-text passwords)
│   ├── AuthService.java, HistoryService.java, ProjectService.java, TaskService.java
│   ├── ResearchService.java, DocumentService.java, BudgetService.java
│   ├── MilestoneService.java, CommentService.java, ResourceService.java
│   ├── CalendarService.java, SearchService.java, NotificationService.java
│   └── ReportService.java, ServiceRegistry.java
└── ui/
    ├── theme/                # ThemeManager.java (Light/Dark + font scale), StyledControls.java
    ├── charts/               # Java2D ProgressRingPanel, BarChartPanel, HealthIndicatorPanel
    ├── LoginFrame.java       # First-Run Setup (no default passwords) + Sign In / Create Account
    ├── MainFrame.java        # Sidebar + CardLayout across all 15 sections
    ├── DashboardPanel.java, MyWorkPanel.java, ProjectsPanel.java, TasksPanel.java
    ├── ResearchPanel.java, DocumentsPanel.java, CalendarPanel.java, MilestonesPanel.java
    ├── BudgetPanel.java, ResourcesPanel.java, TeamPanel.java, GlobalSearchPanel.java
    └── ReportsPanel.java, NotificationsPanel.java, SettingsPanel.java, MemberDialog.java, CommentDialog.java
```

## 3. Compile & Run (Command Line)

### Windows (PowerShell / CMD)
```powershell
cd java-app
mkdir out
Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName } | javac -d out @-
java -cp "out;lib/postgresql.jar" Main
```
*(Or in classic CMD:)*
```cmd
cd java-app
mkdir out
dir /s /B src\*.java > sources.txt
javac -d out @sources.txt
java -cp "out;lib/postgresql.jar" Main
```

### macOS / Linux
```bash
cd java-app
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp "out:lib/postgresql.jar" Main
```

## 4. Compile & Run in an IDE
Add `lib/postgresql.jar` to the project libraries, and run from the `java-app/` folder.
- **IntelliJ IDEA:** Open `java-app/` -> Mark `src/` as *Sources Root* -> Right-click `Main.java` -> *Run 'Main.main()'*.
- **Eclipse:** *File → New → Java Project* -> Point location to `java-app/` -> Run `Main.java`.
- **VS Code:** Open `java-app/` with the *Extension Pack for Java* installed -> Run `Main.java`.

## 5. Persistence & First-Run Setup
- The workspace starts **completely empty** (zero default users, projects, or passwords).
- On first launch, `LoginFrame` displays **First-Run Setup** so you create your own Project Leader account and password (salted PBKDF2 hash).
- Once signed in as Project Leader, add as many team members as you need from **Team Directory → + Add Team Member** (includes **Save & Add Another**) or inside **Projects → Inspect Workspace → Create & Assign Member**.
- Local data is saved automatically to `data/rcpms.ser` via atomic temp-file writes.
- Archived physical document versions are stored in `data/documents/<docId>/v<N>_<filename>` via `java.nio.file.Files.copy`.
- Manual backups are saved in `data/backups/`.

### PostgreSQL
1. Copy `db.properties.example` to `db.properties` and fill in your connection details (local or hosted).
2. Run the app. Tables are created automatically, and existing `data/rcpms.ser` data is uploaded if the database is empty.
3. The app loads from `rcpms_snapshot` (the serialized workspace). The other `rcpms_*` tables are a readable copy for SQL queries, rebuilt on every save, so edits made to them in SQL are not loaded back.
4. If two computers save at once, the second is told to reload instead of overwriting the first.
5. Attached document files stay on the computer that added them. Do not commit `db.properties` to GitHub.

## 6. Key OOP Concepts to Highlight in the Defense
1. **Abstraction & Inheritance:** `User` is an abstract base class extended by `ProjectLeader`, `Researcher`, and `Supervisor`.
2. **Polymorphism:** Each `User` subclass overrides `getRole()` and `getPermissions()` to supply its own capability flags.
3. **Encapsulation:** Private fields with controlled getters/setters across all models; business logic isolated in `service/`.
4. **Data Structures & Algorithms:** Depth-First Search (DFS) cycle detection in `TaskService.validateDependencies()` prevents circular task dependencies.
5. **Custom Java2D Rendering:** `ProgressRingPanel`, `BarChartPanel`, and `HealthIndicatorPanel` override `paintComponent(Graphics)` with antialiased `Graphics2D`.
6. **File I/O & Serialization:** `DataStore` uses `ObjectInputStream`/`ObjectOutputStream` with `serialVersionUID` and `java.nio.file.Files.copy` for physical document archiving.
7. **Security Hygiene:** Salted `PBKDF2WithHmacSHA256` hashing with constant-time comparison; CSV formula escaping and HTML escaping in `ReportService`.

## 7. Academic-Integrity Note
Please compile and test the project locally with JDK 17+, review each package so every group member can explain the code, and follow your course instructor's AI-disclosure guidelines before submission.
