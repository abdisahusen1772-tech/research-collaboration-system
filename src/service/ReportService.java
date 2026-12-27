package service;

import model.Document;
import model.Expense;
import model.Milestone;
import model.ProjectHistoryEntry;
import model.ProjectMetrics;
import model.ResearchActivity;
import model.ResearchProject;
import model.Task;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

/**
 * Generates CSV task/budget exports and formatted HTML research dossiers purely in Java
 * using StringBuilder and PrintWriter (with proper CSV and HTML escaping).
 */
public class ReportService {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DataStore store;
    private final AuthService auth;
    private final ProjectService projects;
    private final TaskService tasks;

    public ReportService(DataStore store, AuthService auth, ProjectService projects, TaskService tasks) {
        this.store = store;
        this.auth = auth;
        this.projects = projects;
        this.tasks = tasks;
    }

    public void exportTasksCsv(User user, String projectIdFilter, Path targetFile) {
        StringBuilder sb = new StringBuilder();
        sb.append("Project,Title,Assignee,Priority,Status,Deadline,Blocked,Prerequisites\n");
        for (Task t : tasks.listAccessibleTasks(user)) {
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(t.getProjectId())) continue;
            ResearchProject p = projects.findById(t.getProjectId());
            sb.append(csvCell(p == null ? "" : p.getCode())).append(',');
            sb.append(csvCell(t.getTitle())).append(',');
            sb.append(csvCell(auth.getUserDisplayName(t.getAssigneeId()))).append(',');
            sb.append(csvCell(t.getPriority().getDisplayName())).append(',');
            sb.append(csvCell(t.getEffectiveStatus().getDisplayName())).append(',');
            sb.append(csvCell(String.valueOf(t.getDeadline()))).append(',');
            sb.append(csvCell(tasks.isTaskBlocked(t) ? "Yes" : "No")).append(',');
            sb.append(csvCell(String.join("; ", tasks.getIncompletePrerequisiteTitles(t)))).append('\n');
        }
        writeFile(targetFile, sb.toString());
    }

    public void exportBudgetCsv(User user, String projectIdFilter, Path targetFile) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        StringBuilder sb = new StringBuilder();
        sb.append("Project,Date,Category,Description,Amount,Currency,Status,RecordedBy,ReviewNotes\n");
        for (Expense e : store.getState().getExpenses()) {
            if (!allowed.contains(e.getProjectId())) continue;
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(e.getProjectId())) continue;
            ResearchProject p = projects.findById(e.getProjectId());
            String cur = p == null ? "USD" : p.getCurrency();
            sb.append(csvCell(p == null ? "" : p.getCode())).append(',');
            sb.append(csvCell(String.valueOf(e.getDate()))).append(',');
            sb.append(csvCell(e.getCategory().getDisplayName())).append(',');
            sb.append(csvCell(e.getDescription())).append(',');
            sb.append(String.format("%.2f", e.getAmount())).append(',');
            sb.append(csvCell(cur)).append(',');
            sb.append(csvCell(e.getStatus().getDisplayName())).append(',');
            sb.append(csvCell(auth.getUserDisplayName(e.getRecordedByUserId()))).append(',');
            sb.append(csvCell(e.getReviewNotes())).append('\n');
        }
        writeFile(targetFile, sb.toString());
    }

    public void exportHtmlDossier(User user, String projectId, Path targetFile) {
        ResearchProject p = projects.assertAccess(user, projectId);
        ProjectMetrics m = projects.computeMetrics(projectId);
        String curPrefix = "ETB".equalsIgnoreCase(p.getCurrency()) ? "ETB " : "$";

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">");
        html.append("<title>Research Dossier - ").append(esc(p.getCode())).append("</title>");
        html.append("<style>body{font-family:Segoe UI,Arial,sans-serif;max-width:960px;margin:32px auto;padding:0 20px;color:#1e293b;line-height:1.5}");
        html.append("h1,h2{color:#0f172a;border-bottom:1px solid #cbd5e1;padding-bottom:6px}");
        html.append(".meta{display:grid;grid-template-columns:repeat(4,1fr);gap:12px;margin:16px 0}");
        html.append(".card{background:#f8fafc;border:1px solid #e2e8f0;padding:12px;border-radius:8px}");
        html.append("table{width:100%;border-collapse:collapse;margin:12px 0;font-size:13px}");
        html.append("th,td{border:1px solid #cbd5e1;padding:8px;text-align:left}th{background:#f1f5f9}</style></head><body>");

        html.append("<h1>").append(esc(p.getCode())).append(" — ").append(esc(p.getName())).append("</h1>");
        html.append("<p><strong>Generated:</strong> ").append(esc(LocalDateTime.now().format(DT_FMT)))
            .append(" | <strong>Leader:</strong> ").append(esc(auth.getUserDisplayName(p.getLeaderId())))
            .append(" | <strong>Status:</strong> ").append(esc(p.getStatus().getDisplayName())).append("</p>");
        html.append("<p>").append(esc(p.getDescription())).append("</p>");

        html.append("<div class=\"meta\">");
        html.append("<div class=\"card\"><strong>Health</strong><br>").append(esc(m.getHealth().toString())).append("</div>");
        html.append("<div class=\"card\"><strong>Progress</strong><br>").append(m.getCompletionPercentage())
            .append("% (").append(m.getCompletedTasks()).append("/").append(m.getTotalTasks()).append(")</div>");
        html.append("<div class=\"card\"><strong>Approved Spend</strong><br>").append(curPrefix)
            .append(String.format("%,.2f", m.getTotalApprovedSpend())).append(" / ").append(curPrefix)
            .append(String.format("%,.2f", p.getBudget())).append("</div>");
        html.append("<div class=\"card\"><strong>Remaining</strong><br>").append(curPrefix)
            .append(String.format("%,.2f", m.getRemainingBudget())).append("</div></div>");

        html.append("<h2>Tasks</h2><table><tr><th>Title</th><th>Assignee</th><th>Priority</th><th>Status</th><th>Deadline</th></tr>");
        for (Task t : store.getState().getTasks()) {
            if (!projectId.equals(t.getProjectId())) continue;
            html.append("<tr><td>").append(esc(t.getTitle())).append("</td><td>")
                .append(esc(auth.getUserDisplayName(t.getAssigneeId()))).append("</td><td>")
                .append(esc(t.getPriority().getDisplayName())).append("</td><td>")
                .append(esc(t.getEffectiveStatus().getDisplayName())).append("</td><td>")
                .append(esc(String.valueOf(t.getDeadline()))).append("</td></tr>");
        }
        html.append("</table>");

        html.append("<h2>Research Activities &amp; Results</h2><table><tr><th>Date</th><th>Title</th><th>Methodology</th><th>Result / Verification</th></tr>");
        for (ResearchActivity a : store.getState().getActivities()) {
            if (!projectId.equals(a.getProjectId())) continue;
            String res = a.getResult() == null ? "No result submitted"
                    : a.getResult().getVerificationStatus().getDisplayName() + ": " + a.getResult().getSummary();
            html.append("<tr><td>").append(esc(String.valueOf(a.getDate()))).append("</td><td>")
                .append(esc(a.getTitle())).append("</td><td>")
                .append(esc(a.getMethodology())).append("</td><td>")
                .append(esc(res)).append("</td></tr>");
        }
        html.append("</table>");

        html.append("<h2>Documents</h2><table><tr><th>Title</th><th>Category</th><th>Version</th><th>Last Updated</th></tr>");
        for (Document d : store.getState().getDocuments()) {
            if (!projectId.equals(d.getProjectId())) continue;
            html.append("<tr><td>").append(esc(d.getTitle())).append("</td><td>")
                .append(esc(d.getCategory().getDisplayName())).append("</td><td>v")
                .append(d.getCurrentVersionNumber()).append("</td><td>")
                .append(esc(d.getUpdatedAt().format(DT_FMT))).append("</td></tr>");
        }
        html.append("</table>");

        html.append("<h2>Milestones</h2><table><tr><th>Title</th><th>Target Date</th><th>Status</th></tr>");
        for (Milestone ms : store.getState().getMilestones()) {
            if (!projectId.equals(ms.getProjectId())) continue;
            html.append("<tr><td>").append(esc(ms.getTitle())).append("</td><td>")
                .append(esc(String.valueOf(ms.getTargetDate()))).append("</td><td>")
                .append(ms.isCompleted() ? "Completed" : (ms.isMissed() ? "Missed" : "Pending")).append("</td></tr>");
        }
        html.append("</table>");

        html.append("<h2>Audit History</h2><table><tr><th>Timestamp</th><th>Event</th><th>Details</th></tr>");
        List<ProjectHistoryEntry> hist = store.getState().getHistory();
        for (ProjectHistoryEntry h : hist) {
            if (!projectId.equals(h.getProjectId())) continue;
            html.append("<tr><td>").append(esc(h.getTimestamp().format(DT_FMT))).append("</td><td>")
                .append(esc(h.getTitle())).append("</td><td>")
                .append(esc(h.getDetails())).append("</td></tr>");
        }
        html.append("</table></body></html>");

        writeFile(targetFile, html.toString());
    }

    private void writeFile(Path targetFile, String content) {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(targetFile, StandardCharsets.UTF_8))) {
            out.print(content);
        } catch (IOException ex) {
            throw new AppException("Failed to export report file: " + ex.getMessage(), ex);
        }
    }

    private String csvCell(String val) {
        if (val == null) return "\"\"";
        String s = val.replace("\r", " ").replace("\n", " ");
        if (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@")) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private String esc(String raw) {
        if (raw == null) return "";
        return raw.replace("&", "&amp;")
                  .replace("<", "&lt;")
                  .replace(">", "&gt;")
                  .replace("\"", "&quot;")
                  .replace("'", "&#39;");
    }
}
