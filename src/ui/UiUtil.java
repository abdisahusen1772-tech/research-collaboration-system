package ui;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Shared UI formatting and user-friendly dialog helpers.
 */
public final class UiUtil {
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private UiUtil() {}

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Action Could Not Be Completed", JOptionPane.ERROR_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String title, String message) {
        int choice = JOptionPane.showConfirmDialog(
                parent, message, title, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return choice == JOptionPane.YES_OPTION;
    }

    public static LocalDate parseDateOrNull(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(raw.trim(), DATE_FMT);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public static String fmtDate(LocalDate d) {
        return d == null ? "—" : d.format(DATE_FMT);
    }

    public static String fmtDateTime(LocalDateTime dt) {
        return dt == null ? "—" : dt.format(DATETIME_FMT);
    }

    public static String fmtCurrency(double amount) {
        return String.format("$%,.2f", amount);
    }
}
