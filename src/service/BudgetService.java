package service;

import model.Expense;
import model.ExpenseCategory;
import model.ExpenseStatus;
import model.ResearchProject;
import model.User;
import storage.AppException;
import storage.DataStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Manages project expense recording, Leader approval/rejection, spending totals,
 * and spending breakdown by category.
 */
public class BudgetService {
    private final DataStore store;
    private final ProjectService projects;
    private final HistoryService history;

    public BudgetService(DataStore store, ProjectService projects, HistoryService history) {
        this.store = store;
        this.projects = projects;
        this.history = history;
    }

    public List<Expense> listAccessibleExpenses(User user) {
        Set<String> allowed = projects.getAccessibleProjectIds(user);
        List<Expense> result = new ArrayList<>();
        for (Expense e : store.getState().getExpenses()) {
            if (allowed.contains(e.getProjectId())) result.add(e);
        }
        return result;
    }

    public Expense recordExpense(
            User actor,
            String projectId,
            ExpenseCategory category,
            String description,
            LocalDate date,
            double amount) {
        if (!actor.getPermissions().canRecordExpense()) {
            throw new AppException("You do not have permission to record expenses.");
        }
        ResearchProject project = projects.assertAccess(actor, projectId);
        projects.assertWritable(project);

        String cleanDesc = description == null ? "" : description.trim();
        if (cleanDesc.length() < 2) throw new AppException("Expense description is required.");
        if (date == null) throw new AppException("Valid expense date is required.");
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new AppException("Expense amount must be a positive monetary value.");
        }

        String id = "exp-" + UUID.randomUUID().toString().substring(0, 8);
        double rounded = Math.round(amount * 100.0) / 100.0;
        Expense expense = new Expense(id, projectId, category, cleanDesc, date, rounded, actor.getId());
        store.getState().getExpenses().add(0, expense);

        String amtText = "ETB".equalsIgnoreCase(project.getCurrency())
                ? String.format("ETB %.2f", rounded)
                : String.format("$%.2f", rounded);
        history.record(projectId, actor.getId(), "EXPENSE_RECORDED", "Expense Recorded",
                "Recorded " + amtText + " (" + expense.getCategory().getDisplayName() + "): " + cleanDesc);
        store.save();
        return expense;
    }

    public Expense reviewExpense(User actor, String expenseId, ExpenseStatus status, String notes) {
        if (!actor.getPermissions().canApproveExpenses()) {
            throw new AppException("Only Project Leaders can approve or reject expenses.");
        }
        Expense expense = null;
        for (Expense e : store.getState().getExpenses()) {
            if (e.getId().equals(expenseId)) {
                expense = e;
                break;
            }
        }
        if (expense == null) throw new AppException("Expense record not found.");
        ResearchProject project = projects.assertAccess(actor, expense.getProjectId());
        projects.assertWritable(project);

        if (status != ExpenseStatus.APPROVED && status != ExpenseStatus.REJECTED) {
            throw new AppException("Expense review must be Approved or Rejected.");
        }
        expense.review(actor.getId(), status, notes);
        String revAmt = "ETB".equalsIgnoreCase(project.getCurrency())
                ? String.format("ETB %.2f", expense.getAmount())
                : String.format("$%.2f", expense.getAmount());
        history.record(project.getId(), actor.getId(), "EXPENSE_REVIEWED", "Expense " + status.getDisplayName(),
                status.getDisplayName() + " " + revAmt + " for " + expense.getDescription());
        store.save();
        return expense;
    }

    public Map<ExpenseCategory, Double> getApprovedSpendByCategory(User user, String projectIdFilter) {
        Map<ExpenseCategory, Double> map = new EnumMap<>(ExpenseCategory.class);
        for (Expense e : listAccessibleExpenses(user)) {
            if (projectIdFilter != null && !projectIdFilter.isEmpty() && !projectIdFilter.equals(e.getProjectId())) {
                continue;
            }
            if (e.getStatus() == ExpenseStatus.APPROVED) {
                map.put(e.getCategory(), map.getOrDefault(e.getCategory(), 0.0) + e.getAmount());
            }
        }
        return map;
    }
}
