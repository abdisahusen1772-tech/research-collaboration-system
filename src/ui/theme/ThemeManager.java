package ui.theme;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Centralized design system for Yengnacollab.
 * Supports high-contrast Light / Dark palettes and dynamic font scaling (sm / md / lg).
 */
public final class ThemeManager {
    private static boolean darkMode = false;
    private static float fontScale = 1.0f;
    private static final String BASE_FONT_FAMILY = resolveSafeFont();

    private ThemeManager() {}

    private static String resolveSafeFont() {
        Set<String> available = new HashSet<>(
                Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Text", "Noto Sans", "DejaVu Sans", "Liberation Sans", Font.SANS_SERIF};
        for (String f : preferred) {
            if (available.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    public static boolean isDarkMode() { return darkMode; }
    public static void setDarkMode(boolean dark) {
        darkMode = dark;
        applyUiDefaults();
    }
    public static void toggleDarkMode() {
        darkMode = !darkMode;
        applyUiDefaults();
    }

    public static float getFontScale() { return fontScale; }
    public static void setFontScale(float scale) { fontScale = Math.max(0.85f, Math.min(1.25f, scale)); }

    /** Applies consistent Light/Dark defaults across standard controls and modal dialogs. */
    public static void applyUiDefaults() {
        Color app = bgApp();
        Color surface = bgSurface();
        Color alt = bgSurfaceAlt();
        Color input = inputBg();
        Color text = textPrimary();
        Color textSec = textSecondary();
        Color selBg = selectionBg();

        UIManager.put("Panel.background", app);
        UIManager.put("Panel.foreground", text);
        UIManager.put("Label.foreground", text);
        UIManager.put("OptionPane.background", surface);
        UIManager.put("OptionPane.messageForeground", text);
        UIManager.put("OptionPane.foreground", text);
        UIManager.put("ComboBox.background", input);
        UIManager.put("ComboBox.foreground", text);
        UIManager.put("ComboBox.selectionBackground", selBg);
        UIManager.put("ComboBox.selectionForeground", text);
        UIManager.put("ComboBox.disabledBackground", alt);
        UIManager.put("ComboBox.disabledForeground", textSec);
        UIManager.put("List.background", input);
        UIManager.put("List.foreground", text);
        UIManager.put("List.selectionBackground", selBg);
        UIManager.put("List.selectionForeground", text);
        UIManager.put("TextField.background", input);
        UIManager.put("TextField.foreground", text);
        UIManager.put("TextField.caretForeground", text);
        UIManager.put("TextField.inactiveForeground", textSec);
        UIManager.put("PasswordField.background", input);
        UIManager.put("PasswordField.foreground", text);
        UIManager.put("PasswordField.caretForeground", text);
        UIManager.put("TextArea.background", input);
        UIManager.put("TextArea.foreground", text);
        UIManager.put("TextArea.caretForeground", text);
        UIManager.put("ScrollPane.background", surface);
        UIManager.put("Viewport.background", surface);
        UIManager.put("TabbedPane.background", surface);
        UIManager.put("TabbedPane.foreground", text);
        UIManager.put("TabbedPane.selected", alt);
        UIManager.put("TabbedPane.contentAreaColor", surface);
        UIManager.put("TabbedPane.focus", primary());
        UIManager.put("Slider.background", surface);
        UIManager.put("Slider.foreground", primary());
        UIManager.put("Table.background", surface);
        UIManager.put("Table.foreground", text);
        UIManager.put("Table.selectionBackground", selBg);
        UIManager.put("Table.selectionForeground", text);
        UIManager.put("Table.gridColor", border());
        UIManager.put("TableHeader.background", alt);
        UIManager.put("TableHeader.foreground", textSec);
        UIManager.put("ToolTip.background", alt);
        UIManager.put("ToolTip.foreground", text);
    }

    // --- Color Palette ---
    public static Color bgApp() {
        return darkMode ? new Color(11, 17, 30) : new Color(244, 246, 249);
    }
    public static Color bgSurface() {
        return darkMode ? new Color(20, 29, 46) : Color.WHITE;
    }
    public static Color bgSurfaceAlt() {
        return darkMode ? new Color(27, 38, 59) : new Color(248, 250, 252);
    }
    public static Color bgSidebar() {
        return darkMode ? new Color(15, 23, 42) : Color.WHITE;
    }
    public static Color border() {
        return darkMode ? new Color(46, 61, 86) : new Color(226, 232, 240);
    }
    public static Color textPrimary() {
        return darkMode ? new Color(241, 245, 249) : new Color(15, 23, 42);
    }
    public static Color textSecondary() {
        return darkMode ? new Color(180, 194, 212) : new Color(71, 85, 105);
    }
    public static Color textMuted() {
        return darkMode ? new Color(148, 163, 184) : new Color(100, 116, 139);
    }
    public static Color primary() {
        return darkMode ? new Color(59, 130, 246) : new Color(29, 78, 216);
    }
    public static Color primaryHover() {
        return darkMode ? new Color(37, 99, 235) : new Color(30, 64, 175);
    }
    public static Color primarySoft() {
        return darkMode ? new Color(30, 58, 138) : new Color(239, 246, 255);
    }
    public static Color selectionBg() {
        return darkMode ? new Color(30, 64, 135) : new Color(219, 234, 254);
    }
    public static Color success() {
        return darkMode ? new Color(52, 211, 153) : new Color(5, 150, 105);
    }
    public static Color warning() {
        return darkMode ? new Color(251, 191, 36) : new Color(180, 83, 9);
    }
    public static Color danger() {
        return darkMode ? new Color(248, 113, 113) : new Color(185, 28, 28);
    }
    public static Color dangerHover() {
        return darkMode ? new Color(239, 68, 68) : new Color(153, 27, 27);
    }
    public static Color inputBg() {
        return darkMode ? new Color(15, 23, 42) : Color.WHITE;
    }

    // --- Typography Hierarchy ---
    private static Font scaled(int style, float baseSize) {
        return new Font(BASE_FONT_FAMILY, style, Math.round(baseSize * fontScale));
    }

    public static Font fontPageTitle() { return scaled(Font.BOLD, 22f); }
    public static Font fontSectionTitle() { return scaled(Font.BOLD, 15f); }
    public static Font fontCardValue() { return scaled(Font.BOLD, 24f); }
    public static Font fontBody() { return scaled(Font.PLAIN, 13f); }
    public static Font fontBodyBold() { return scaled(Font.BOLD, 13f); }
    public static Font fontLabel() { return scaled(Font.PLAIN, 12f); }
    public static Font fontSmall() { return scaled(Font.PLAIN, 11.5f); }
    public static Font fontButton() { return scaled(Font.BOLD, 12.5f); }
}
