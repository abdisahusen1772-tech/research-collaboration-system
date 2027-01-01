package ui.theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Reusable factory for styled Swing buttons, cards, inputs, tables, and empty states.
 * Eliminates default clunky Swing visuals while maintaining full keyboard focusability.
 */
public final class StyledControls {
    private StyledControls() {}

    public enum ButtonVariant { PRIMARY, SECONDARY, DESTRUCTIVE, GHOST, NAV }

    public static JButton createButton(String text, ButtonVariant variant) {
        JButton btn = new JButton(text) {
            private boolean hovered = false;
            private boolean pressed = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                    @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                    @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg;
                Color fg;
                Color stroke = null;
                boolean activeNav = Boolean.TRUE.equals(getClientProperty("navActive"));

                if (!isEnabled()) {
                    bg = ThemeManager.bgSurfaceAlt();
                    fg = ThemeManager.textMuted();
                    stroke = ThemeManager.border();
                } else if (variant == ButtonVariant.PRIMARY) {
                    bg = pressed ? ThemeManager.primaryHover().darker()
                            : (hovered ? ThemeManager.primaryHover() : ThemeManager.primary());
                    fg = Color.WHITE;
                } else if (variant == ButtonVariant.DESTRUCTIVE) {
                    bg = pressed ? ThemeManager.dangerHover().darker()
                            : (hovered ? ThemeManager.dangerHover() : ThemeManager.danger());
                    if (ThemeManager.isDarkMode()) bg = bg.darker();
                    fg = Color.WHITE;
                } else if (variant == ButtonVariant.SECONDARY) {
                    bg = pressed ? ThemeManager.border()
                            : (hovered ? ThemeManager.bgSurfaceAlt() : ThemeManager.bgSurface());
                    fg = ThemeManager.textPrimary();
                    stroke = ThemeManager.border();
                } else if (variant == ButtonVariant.NAV) {
                    bg = activeNav ? ThemeManager.primarySoft()
                            : (hovered ? ThemeManager.bgSurfaceAlt() : new Color(0, 0, 0, 0));
                    fg = activeNav ? (ThemeManager.isDarkMode() ? Color.WHITE : ThemeManager.primary()) : ThemeManager.textSecondary();
                } else {
                    bg = hovered ? ThemeManager.bgSurfaceAlt() : new Color(0, 0, 0, 0);
                    fg = ThemeManager.textSecondary();
                }

                RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 8f, 8f);
                g2.setColor(bg);
                g2.fill(shape);
                if (stroke != null) {
                    g2.setColor(stroke);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(shape);
                }
                if (isFocusOwner()) {
                    g2.setColor(ThemeManager.primary());
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, getWidth() - 3f, getHeight() - 3f, 8f, 8f));
                }

                setForeground(fg);
                g2.dispose();
                super.paintComponent(g);
            }
        };

        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        btn.setFont(variant == ButtonVariant.NAV ? ThemeManager.fontBody() : ThemeManager.fontButton());
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (variant == ButtonVariant.NAV) {
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        } else {
            btn.setBorder(new EmptyBorder(7, 14, 7, 14));
        }
        return btn;
    }

    public static JPanel createCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ThemeManager.bgSurface());
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1f, getHeight() - 1f, 12f, 12f));
                g2.setColor(ThemeManager.border());
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 12f, 12f));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        return card;
    }

    public static JPanel createKpiCard(String label, String value, String hint, Color accentColor) {
        JPanel card = createCard();
        card.setLayout(new BorderLayout(4, 4));
        JLabel lblTitle = new JLabel(label);
        lblTitle.setFont(ThemeManager.fontLabel());
        lblTitle.setForeground(ThemeManager.textSecondary());

        JLabel lblVal = new JLabel(value);
        lblVal.setFont(ThemeManager.fontCardValue());
        lblVal.setForeground(accentColor == null ? ThemeManager.textPrimary() : accentColor);

        JLabel lblHint = new JLabel(hint);
        lblHint.setFont(ThemeManager.fontSmall());
        lblHint.setForeground(ThemeManager.textMuted());

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(lblVal, BorderLayout.CENTER);
        card.add(lblHint, BorderLayout.SOUTH);
        return card;
    }

    public static JLabel createPageTitle(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeManager.fontPageTitle());
        lbl.setForeground(ThemeManager.textPrimary());
        return lbl;
    }

    public static JLabel createSubtitle(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeManager.fontBody());
        lbl.setForeground(ThemeManager.textSecondary());
        return lbl;
    }

    public static JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ThemeManager.fontLabel());
        lbl.setForeground(ThemeManager.textSecondary());
        return lbl;
    }

    public static JTextField createTextField(int columns) {
        JTextField field = new JTextField(columns);
        styleInput(field);
        return field;
    }

    public static JPasswordField createPasswordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        styleInput(field);
        return field;
    }

    public static JTextArea createTextArea(int rows, int cols) {
        JTextArea area = new JTextArea(rows, cols);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(ThemeManager.fontBody());
        area.setForeground(ThemeManager.textPrimary());
        area.setBackground(ThemeManager.inputBg());
        area.setCaretColor(ThemeManager.textPrimary());
        area.setBorder(new EmptyBorder(6, 8, 6, 8));
        return area;
    }

    public static <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> combo = new JComboBox<>(items);
        combo.setFont(ThemeManager.fontBody());
        combo.setBackground(ThemeManager.inputBg());
        combo.setForeground(ThemeManager.textPrimary());
        return combo;
    }

    private static void styleInput(JTextField field) {
        field.setFont(ThemeManager.fontBody());
        field.setForeground(ThemeManager.textPrimary());
        field.setBackground(ThemeManager.inputBg());
        field.setCaretColor(ThemeManager.textPrimary());
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.border(), 1, true),
                new EmptyBorder(6, 10, 6, 10)));
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 34));
    }

    public static void styleTable(JTable table) {
        table.setFont(ThemeManager.fontBody());
        table.setForeground(ThemeManager.textPrimary());
        table.setBackground(ThemeManager.bgSurface());
        table.setSelectionBackground(ThemeManager.primarySoft());
        table.setSelectionForeground(ThemeManager.textPrimary());
        table.setGridColor(ThemeManager.border());
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(ThemeManager.fontBodyBold());
        header.setBackground(ThemeManager.bgSurfaceAlt());
        header.setForeground(ThemeManager.textSecondary());
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer pad = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                if (c instanceof JLabel) {
                    ((JLabel) c).setBorder(new EmptyBorder(0, 10, 0, 10));
                }
                if (!sel) {
                    c.setBackground(row % 2 == 0 ? ThemeManager.bgSurface() : ThemeManager.bgSurfaceAlt());
                    c.setForeground(ThemeManager.textPrimary());
                }
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, pad);
    }

    public static JScrollPane wrapScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createLineBorder(ThemeManager.border(), 1, true));
        sp.getViewport().setBackground(ThemeManager.bgSurface());
        return sp;
    }

    public static JPanel createEmptyState(String title, String message) {
        JPanel panel = createCard();
        panel.setLayout(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(32, 24, 32, 24));
        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(ThemeManager.fontSectionTitle());
        t.setForeground(ThemeManager.textPrimary());
        JLabel m = new JLabel("<html><div style='text-align:center'>" + escapeSimple(message) + "</div></html>", SwingConstants.CENTER);
        m.setFont(ThemeManager.fontBody());
        m.setForeground(ThemeManager.textSecondary());
        panel.add(t, BorderLayout.NORTH);
        panel.add(m, BorderLayout.CENTER);
        return panel;
    }

    private static String escapeSimple(String raw) {
        return raw == null ? "" : raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
