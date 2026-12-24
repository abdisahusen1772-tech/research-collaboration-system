package ui.charts;

import ui.theme.ThemeManager;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;

/**
 * Custom Java2D antialiased radial progress ring calculated from real project task completion.
 */
public class ProgressRingPanel extends JPanel {
    private int percentage;
    private String label;
    private Color accentColor;

    public ProgressRingPanel(int percentage, String label, Color accentColor) {
        this.percentage = Math.max(0, Math.min(100, percentage));
        this.label = label == null ? "" : label;
        this.accentColor = accentColor;
        setOpaque(false);
        setPreferredSize(new Dimension(112, 112));
        setMinimumSize(new Dimension(92, 92));
    }

    public void setProgress(int percentage, Color accentColor) {
        this.percentage = Math.max(0, Math.min(100, percentage));
        this.accentColor = accentColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int size = Math.min(getWidth(), getHeight()) - 14;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2 - (label.isEmpty() ? 0 : 6);
        int stroke = 8;

        // Track ring
        g2.setColor(ThemeManager.border());
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Arc2D.Double(x, y, size, size, 0, 360, Arc2D.OPEN));

        // Progress arc
        g2.setColor(accentColor == null ? ThemeManager.primary() : accentColor);
        double extent = -(percentage / 100.0) * 360.0;
        g2.draw(new Arc2D.Double(x, y, size, size, 90, extent, Arc2D.OPEN));

        // Center percentage text
        String pctText = percentage + "%";
        g2.setFont(ThemeManager.fontSectionTitle().deriveFont(Font.BOLD, 16f));
        g2.setColor(ThemeManager.textPrimary());
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (size - fm.stringWidth(pctText)) / 2;
        int ty = y + (size + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(pctText, tx, ty);

        if (!label.isEmpty()) {
            g2.setFont(ThemeManager.fontSmall());
            g2.setColor(ThemeManager.textSecondary());
            FontMetrics lfm = g2.getFontMetrics();
            g2.drawString(label, (getWidth() - lfm.stringWidth(label)) / 2, y + size + 16);
        }

        g2.dispose();
    }
}
