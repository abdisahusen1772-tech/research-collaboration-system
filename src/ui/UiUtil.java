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

    public static final String[] SUPPORTED_CURRENCIES = {"USD", "ETB"};
    private static String defaultCurrency = "USD";

    public static String normalizeCurrency(String currency) {
        return "ETB".equalsIgnoreCase(currency) ? "ETB" : "USD";
    }

    public static String getDefaultCurrency() {
        return defaultCurrency;
    }

    public static void setDefaultCurrency(String currency) {
        defaultCurrency = normalizeCurrency(currency);
    }

    public static String currencyDisplayName(String currency) {
        return "ETB".equalsIgnoreCase(currency) ? "ETB (Ethiopian Birr)" : "USD (US Dollar)";
    }

    public static String fmtCurrency(double amount) {
        return fmtCurrency(amount, defaultCurrency);
    }

    public static String fmtCurrency(double amount, String currency) {
        if ("ETB".equalsIgnoreCase(currency)) {
            return String.format("ETB %,.2f", amount);
        }
        return String.format("$%,.2f", amount);
    }

    public static String fmtCurrencyCompact(double amount, String currency) {
        if ("ETB".equalsIgnoreCase(currency)) {
            return String.format("ETB %,.0f", amount);
        }
        return String.format("$%,.0f", amount);
    }
}
