package ui;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * Loads bundled Yengnacollab brand assets (logo image and window icon) cleanly
 * from either the classpath (resources on classpath / JAR) or local disk.
 */
public final class AppAssets {
    public static final String APP_NAME = "Yengnacollab";
    public static final String APP_TAGLINE = "Research. Collaborate. Innovate.";
    public static final String WINDOW_TITLE = "Yengnacollab — Research Collaboration & Project Management";

    private static final String LOGO_RESOURCE = "/yengnacollab_logo.png";
    private static final String[] LOGO_DISK_PATHS = {
            "resources/yengnacollab_logo.png",
            "java-app/resources/yengnacollab_logo.png"
    };

    private static BufferedImage cachedLogo;
    private static boolean logoAttempted;

    private AppAssets() {}

    public static BufferedImage loadLogo() {
        if (logoAttempted) {
            return cachedLogo;
        }
        logoAttempted = true;
        try (InputStream in = AppAssets.class.getResourceAsStream(LOGO_RESOURCE)) {
            if (in != null) {
                cachedLogo = ImageIO.read(in);
                if (cachedLogo != null) {
                    return cachedLogo;
                }
            }
        } catch (Exception ignored) {
            // Fall through to disk path fallback.
        }
        for (String path : LOGO_DISK_PATHS) {
            try {
                File f = new File(path);
                if (f.isFile()) {
                    cachedLogo = ImageIO.read(f);
                    if (cachedLogo != null) {
                        return cachedLogo;
                    }
                }
            } catch (Exception ignored) {
                // Try next path.
            }
        }
        return null;
    }

    /** Applies the Yengnacollab logo as the window titlebar / taskbar icon when available. */
    public static void applyWindowIcon(Window window) {
        BufferedImage logo = loadLogo();
        if (logo == null || window == null) return;
        // Crop tightly around the graphic if rectangular by scaling smoothly into a square canvas.
        int size = 64;
        BufferedImage icon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = icon.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fill(new RoundRectangle2D.Float(0, 0, size, size, 14, 14));
        double scale = Math.min((size - 6.0) / logo.getWidth(), (size - 6.0) / logo.getHeight());
        int dw = (int) Math.round(logo.getWidth() * scale);
        int dh = (int) Math.round(logo.getHeight() * scale);
        g2.drawImage(logo, (size - dw) / 2, (size - dh) / 2, dw, dh, null);
        g2.dispose();
        window.setIconImage(icon);
    }

    /**
     * Renders the Yengnacollab logo inside a crisp rounded white badge so it remains
     * clearly visible and well-contrasted in both Light Mode and Dark Mode.
     */
    public static JPanel createLogoBadge(int maxWidth, int maxHeight, int padX, int padY) {
        JPanel badge = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14f, 14f));
                g2.setColor(new Color(226, 232, 240));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 14f, 14f));
                g2.dispose();
            }
        };
        badge.setOpaque(false);
        badge.setBorder(new EmptyBorder(padY, padX, padY, padX));

        BufferedImage logo = loadLogo();
        if (logo != null) {
            double scale = Math.min((double) maxWidth / logo.getWidth(), (double) maxHeight / logo.getHeight());
            int w = Math.max(1, (int) Math.round(logo.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(logo.getHeight() * scale));
            Image scaled = logo.getScaledInstance(w, h, Image.SCALE_SMOOTH);
            JLabel lbl = new JLabel(new ImageIcon(scaled), SwingConstants.CENTER);
            badge.add(lbl, BorderLayout.CENTER);
            badge.setMaximumSize(new Dimension(w + padX * 2, h + padY * 2));
        } else {
            JLabel fallback = new JLabel(APP_NAME, SwingConstants.CENTER);
            fallback.setForeground(new Color(15, 23, 42));
            fallback.setFont(fallback.getFont().deriveFont(java.awt.Font.BOLD, 16f));
            badge.add(fallback, BorderLayout.CENTER);
        }
        return badge;
    }

    /** Resolves an InputStream for any bundled audio/image resource on classpath or disk. */
    public static InputStream openResourceStream(String resourceName, String[] diskFallbacks) {
        InputStream in = AppAssets.class.getResourceAsStream("/" + resourceName);
        if (in != null) return in;
        for (String path : diskFallbacks) {
            File f = new File(path);
            if (f.isFile()) {
                try {
                    return new java.io.FileInputStream(f);
                } catch (Exception ignored) {
                    // Try next fallback path.
                }
            }
        }
        return null;
    }
}
