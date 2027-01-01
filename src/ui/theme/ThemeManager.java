package ui.theme;

import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Centralized design system for the desktop interface.
 * Supports comfortable Light / Dark palettes and dynamic font scaling (sm / md / lg).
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
    public static void setDarkMode(boolean dark) { darkMode = dark; applyLookAndFeel(); }
    public static void toggleDarkMode() { setDarkMode(!darkMode); }

    /**
     * Applies the palette to every standard Swing component, including dialogs, dropdowns,
     * scroll bars and file choosers. Metal is used because native themes ignore custom colors.
     */
    public static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not set the look and feel", ex);
        }
        UIManager.put("swing.boldMetal", Boolean.FALSE);

        String[] surfaces = {"Panel", "OptionPane", "Viewport", "ScrollPane", "FileChooser", "ColorChooser",
                "CheckBox", "RadioButton", "Label", "TabbedPane", "SplitPane", "ToolBar", "MenuBar", "Menu",
                "MenuItem", "PopupMenu", "Slider", "ScrollBar", "Separator", "RootPane"};
        for (String k : surfaces) {
            put(k + ".background", bgSurface());
            put(k + ".foreground", textPrimary());
        }
        String[] inputs = {"TextField", "PasswordField", "FormattedTextField", "TextArea", "TextPane",
                "EditorPane", "ComboBox", "List", "Table", "Tree", "Spinner"};
        for (String k : inputs) {
            put(k + ".background", inputBg());
            put(k + ".foreground", textPrimary());
            put(k + ".inactiveForeground", textSecondary());
            put(k + ".disabledForeground", textMuted());
            put(k + ".inactiveBackground", bgSurfaceAlt());
            put(k + ".disabledBackground", bgSurfaceAlt());
            put(k + ".caretForeground", textPrimary());
            put(k + ".selectionBackground", primarySoft());
            put(k + ".selectionForeground", textPrimary());
        }
        for (String k : new String[]{"Button", "ToggleButton", "TableHeader"}) {
            put(k + ".background", bgSurfaceAlt());
            put(k + ".foreground", textPrimary());
        }
        put("OptionPane.messageForeground", textPrimary());
        put("Button.select", border());
        put("TitledBorder.titleColor", textPrimary());
        put("TabbedPane.selected", bgSurfaceAlt());
        put("ScrollBar.thumb", border());
        put("ScrollBar.thumbHighlight", border());
        put("ScrollBar.thumbShadow", border());
        put("ScrollBar.track", bgSurface());
        put("control", bgSurface());
        put("text", textPrimary());

        java.util.List<Object> flat = java.util.Arrays.asList(0f, 0f,
                new ColorUIResource(bgSurfaceAlt()), new ColorUIResource(bgSurfaceAlt()),
                new ColorUIResource(bgSurfaceAlt()));
        for (String k : new String[]{"Button", "ToggleButton", "ScrollBar", "CheckBox", "RadioButton", "MenuBar"}) {
            UIManager.put(k + ".gradient", flat);
        }
    }

    private static void put(String key, Color color) {
        UIManager.put(key, new ColorUIResource(color));
    }

    public static float getFontScale() { return fontScale; }
    public static void setFontScale(float scale) { fontScale = Math.max(0.85f, Math.min(1.25f, scale)); }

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
        return darkMode ? new Color(203, 213, 225) : new Color(71, 85, 105);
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
        return darkMode ? new Color(30, 58, 110) : new Color(239, 246, 255);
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
