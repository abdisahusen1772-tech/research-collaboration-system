package ui.charts;

import ui.theme.ThemeManager;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Custom Java2D horizontal bar chart for budget spending categories and task status counts.
 */
public class BarChartPanel extends JPanel {
    private final Map<String, Double> data = new LinkedHashMap<>();
    private final Color barColor;
    private final boolean currencyFormat;
    private String currencyCode = "USD";

    public BarChartPanel(Color barColor, boolean currencyFormat) {
        this.barColor = barColor;
        this.currencyFormat = currencyFormat;
        setOpaque(false);
        setPreferredSize(new Dimension(320, 180));
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = "ETB".equalsIgnoreCase(currencyCode) ? "ETB" : "USD";
        repaint();
    }

    public void setData(Map<String, Double> newData) {
        data.clear();
        if (newData != null) data.putAll(newData);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (data.isEmpty()) {
            g2.setFont(ThemeManager.fontBody());
            g2.setColor(ThemeManager.textMuted());
            String msg = "No chart data recorded yet.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
            g2.dispose();
            return;
        }

        double maxVal = 1.0;
        for (Double v : data.values()) {
            if (v != null && v > maxVal) maxVal = v;
        }

        int labelWidth = 118;
        int valueWidth = "ETB".equalsIgnoreCase(currencyCode) && currencyFormat ? 104 : 80;
        int barAreaWidth = Math.max(60, getWidth() - labelWidth - valueWidth - 20);
        int rowHeight = Math.max(22, Math.min(34, (getHeight() - 12) / data.size()));
        int y = 10;

        g2.setFont(ThemeManager.fontSmall());
        for (Map.Entry<String, Double> entry : data.entrySet()) {
            double val = entry.getValue() == null ? 0.0 : Math.max(0.0, entry.getValue());
            String label = entry.getKey();
            String valText;
            if (currencyFormat) {
                valText = "ETB".equalsIgnoreCase(currencyCode)
                        ? String.format("ETB %,.0f", val)
                        : String.format("$%,.0f", val);
            } else {
                valText = String.format("%.0f", val);
            }

            // Label
            g2.setColor(ThemeManager.textSecondary());
            g2.drawString(truncate(label, 16), 4, y + rowHeight / 2 + 4);

            // Track
            int barY = y + (rowHeight - 12) / 2;
            g2.setColor(ThemeManager.bgSurfaceAlt());
            g2.fill(new RoundRectangle2D.Float(labelWidth, barY, barAreaWidth, 12f, 6f, 6f));

            // Bar fill
            int fillW = (int) Math.round((val / maxVal) * barAreaWidth);
            if (fillW > 0) {
                g2.setColor(barColor == null ? ThemeManager.primary() : barColor);
                g2.fill(new RoundRectangle2D.Float(labelWidth, barY, Math.max(6, fillW), 12f, 6f, 6f));
            }

            // Value
            g2.setColor(ThemeManager.textPrimary());
            g2.drawString(valText, labelWidth + barAreaWidth + 8, y + rowHeight / 2 + 4);
            y += rowHeight;
        }

        g2.dispose();
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
