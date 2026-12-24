package ui.charts;

import model.ProjectHealth;
import ui.theme.ThemeManager;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Accessible non-color-only project health indicator combining symbol, text, and muted tone.
 */
public class HealthIndicatorPanel extends JPanel {
    private final ProjectHealth health;

    public HealthIndicatorPanel(ProjectHealth health) {
        this.health = health == null ? ProjectHealth.HEALTHY : health;
        setOpaque(false);
        setPreferredSize(new Dimension(168, 28));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fg;
        Color bg;
        if (health == ProjectHealth.AT_RISK) {
            fg = ThemeManager.danger();
            bg = new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), 26);
        } else if (health == ProjectHealth.NEEDS_ATTENTION) {
            fg = ThemeManager.warning();
            bg = new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), 26);
        } else {
            fg = ThemeManager.success();
            bg = new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), 26);
        }

        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Float(0, 1, getWidth() - 1f, getHeight() - 2f, 8f, 8f));
        g2.setColor(fg);
        g2.setFont(ThemeManager.fontSmall());
        String txt = health.getSymbol() + " " + health.getDisplayName();
        g2.drawString(txt, 10, (getHeight() + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2);
        g2.dispose();
    }
}
