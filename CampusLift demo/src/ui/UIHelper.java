package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Enumeration;
import java.util.Locale;

/**
 * Shared colours, fonts and small factory methods, so every screen looks the same.
 * Also contains the two custom-painted components (RoundedPanel and RoundedButton).
 */
public final class UIHelper {

    private UIHelper() { }

    // ---- colour palette: deep teal + amber accent ----
    public static final Color SIDEBAR = new Color(0x0B3C49);
    public static final Color SIDEBAR_HOVER = new Color(0x14566A);
    public static final Color SIDEBAR_ACTIVE = new Color(0x1A6A80);
    public static final Color SIDEBAR_TEXT_MUTED = new Color(0xA9C7D0);
    public static final Color PRIMARY = new Color(0x12808F);
    public static final Color ACCENT = new Color(0xF5A623);
    public static final Color BG = new Color(0xF3F7F8);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1F2D33);
    public static final Color MUTED = new Color(0x6B7C85);
    public static final Color BORDER = new Color(0xD9E3E7);
    public static final Color DANGER = new Color(0xD64545);
    public static final Color SUCCESS = new Color(0x2E8B5E);
    public static final Color WARNING = new Color(0xC47F0A);
    private static final Color ZEBRA = new Color(0xF7FAFB);
    private static final Color SELECTION = new Color(0xD5EBEF);
    private static final Color HEADER_BG = new Color(0xEAF2F4);
    private static final Color SECONDARY_BG = new Color(0xE2ECEF);

    // ---- fonts ----
    private static final String FONT_NAME = "SansSerif";
    public static final Font TITLE_FONT = new Font(FONT_NAME, Font.BOLD, 24);
    public static final Font HEADING_FONT = new Font(FONT_NAME, Font.BOLD, 16);
    public static final Font BODY_FONT = new Font(FONT_NAME, Font.PLAIN, 13);
    public static final Font BOLD_FONT = new Font(FONT_NAME, Font.BOLD, 13);
    public static final Font SMALL_FONT = new Font(FONT_NAME, Font.PLAIN, 12);
    public static final Font BIG_NUMBER_FONT = new Font(FONT_NAME, Font.BOLD, 36);

    /** Makes every Swing component (including JOptionPane) use the same font. */
    public static void applyDefaultFonts() {
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, new FontUIResource(BODY_FONT));
            }
        }
    }

    // ------------------------------------------------------------ small factories

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    public static JPanel pageHeader(String title, String subtitle) {
        return pageHeader(label(title, TITLE_FONT, TEXT), label(subtitle, BODY_FONT, MUTED));
    }

    public static JPanel pageHeader(JLabel title, JLabel subtitle) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(4));
        panel.add(subtitle);
        return panel;
    }

    /** Common look of every page: background colour, padding and layout. */
    public static void stylePage(JPanel page) {
        page.setLayout(new BorderLayout(0, 18));
        page.setBackground(BG);
        page.setBorder(new EmptyBorder(24, 28, 24, 28));
    }

    public static RoundedPanel card(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(layout, 18, CARD);
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));
        return panel;
    }

    public static RoundedButton primaryButton(String text) {
        return new RoundedButton(text, PRIMARY, Color.WHITE);
    }

    public static RoundedButton accentButton(String text) {
        return new RoundedButton(text, ACCENT, TEXT);
    }

    public static RoundedButton secondaryButton(String text) {
        return new RoundedButton(text, SECONDARY_BG, TEXT);
    }

    public static RoundedButton dangerButton(String text) {
        return new RoundedButton(text, DANGER, Color.WHITE);
    }

    /** A row of buttons placed side by side, aligned to the left. */
    public static JPanel buttonRow(JComponent... buttons) {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        for (int i = 0; i < buttons.length; i++) {
            if (i > 0) row.add(Box.createHorizontalStrut(10));
            row.add(buttons[i]);
        }
        row.add(Box.createHorizontalGlue());
        return row;
    }

    public static void styleField(JTextComponent field) {
        field.setFont(BODY_FONT);
        field.setForeground(TEXT);
        field.setBackground(Color.WHITE);
        field.setCaretColor(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true), new EmptyBorder(7, 10, 7, 10)));
    }

    public static void styleCombo(JComboBox<?> combo) {
        combo.setFont(BODY_FONT);
        combo.setBackground(Color.WHITE);
        combo.setForeground(TEXT);
    }

    /** A small caption above an input component. */
    public static JPanel fieldBlock(String caption, JComponent input) {
        JPanel block = new JPanel(new BorderLayout(0, 6));
        block.setOpaque(false);
        block.add(label(caption, new Font(FONT_NAME, Font.BOLD, 12), MUTED), BorderLayout.NORTH);
        block.add(input, BorderLayout.CENTER);
        return block;
    }

    // ------------------------------------------------------------------ tables

    /** A table model whose cells cannot be edited by typing. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(BODY_FONT);
        table.setForeground(TEXT);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(0xEDF2F4));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new CellRenderer());

        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        return table;
    }

    /** Sets the relative width of each column (extra space is shared in the same proportion). */
    public static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(new LineBorder(BORDER));
        pane.getViewport().setBackground(Color.WHITE);
        return pane;
    }

    private static Color statusColor(String status) {
        switch (status) {
            case "Active":
            case "Accepted":
            case "Completed":
                return SUCCESS;
            case "Pending":
            case "Full":
                return WARNING;
            case "Cancelled":
            case "Rejected":
                return DANGER;
            default:
                return TEXT;
        }
    }

    /** Striped rows, padding, and coloured text in any column called "Status". */
    private static class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setForeground(TEXT);
            setFont(BODY_FONT);
            if (!isSelected) setBackground(row % 2 == 0 ? Color.WHITE : ZEBRA);
            if (value != null && "Status".equals(table.getColumnName(column))) {
                setForeground(statusColor(value.toString()));
                setFont(BOLD_FONT);
            }
            return this;
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setBackground(HEADER_BG);
            setForeground(MUTED);
            setFont(new Font(FONT_NAME, Font.BOLD, 12));
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setHorizontalAlignment(SwingConstants.LEFT);
            return this;
        }
    }

    // ----------------------------------------------------------- text and dialogs

    /** ACTIVE becomes "Active", PENDING becomes "Pending", and so on. */
    public static String pretty(Enum<?> value) {
        String name = value.name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }

    public static String money(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "CampusLift", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "CampusLift", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "CampusLift",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // ------------------------------------------------------- custom components

    /** A panel with rounded corners, a fill colour and a thin outline. */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fill;

        public RoundedPanel(LayoutManager layout, int radius, Color fill) {
            super(layout);
            this.radius = radius;
            this.fill = fill;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** A flat rounded button that gets slightly darker when the mouse is over it. */
    public static class RoundedButton extends JButton {
        private Color base;
        private Color hoverColor;
        private boolean hover;

        public RoundedButton(String text, Color base, Color textColor) {
            super(text);
            setFont(BOLD_FONT);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(new EmptyBorder(9, 18, 9, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setStyle(base, textColor);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        /** Changes the colours later (used by the two switch buttons in My Rides). */
        public void setStyle(Color base, Color textColor) {
            this.base = base;
            this.hoverColor = new Color((int) (base.getRed() * 0.88),
                    (int) (base.getGreen() * 0.88), (int) (base.getBlue() * 0.88));
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (!isEnabled()) {
                g2.setColor(new Color(0xCBD5D9));
            } else {
                g2.setColor(hover ? hoverColor : base);
            }
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
