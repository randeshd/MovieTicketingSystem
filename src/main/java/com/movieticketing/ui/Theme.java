package com.movieticketing.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * One place for all the colours and fancy painting, so every screen looks the same.
 * Call {@link #install()} once at start-up (after the Look and Feel is chosen):
 * it recolours buttons, tabs, text fields, combo boxes, scroll bars and dialogs for the whole app.
 */
public final class Theme {

    private Theme() { }

    // ---------- palette ----------
    public static final Color BG     = new Color(0xF4F1FF);   // soft lavender page background
    public static final Color SOFT   = new Color(0xEDE9FE);   // pale violet (selection, zebra rows)
    public static final Color LINE   = new Color(0xD8CFF7);   // borders
    public static final Color DEEP   = new Color(0x1E1B4B);   // dark text / midnight navy
    public static final Color VIOLET = new Color(0x7C3AED);
    public static final Color PINK   = new Color(0xDB2777);
    public static final Color ORANGE = new Color(0xEA580C);
    public static final Color TEAL   = new Color(0x0D9488);
    public static final Color BLUE   = new Color(0x2563EB);
    public static final Color GREEN  = new Color(0x16A34A);
    public static final Color RED    = new Color(0xE11D48);
    public static final Color SLATE  = new Color(0x64748B);
    public static final Color GLASS  = new Color(30, 27, 75, 150);   // translucent dark button on gradients

    /** Used in turn for tabs, movie stripes and so on. */
    public static final Color[] ACCENTS = {VIOLET, PINK, TEAL, ORANGE, BLUE};

    public static Color accent(int i) {
        return ACCENTS[Math.floorMod(i, ACCENTS.length)];
    }

    // ---------- install ----------

    public static void install() {
        Font base = new Font(pickFont(), Font.PLAIN, 14);
        for (Object key : Collections.list(UIManager.getDefaults().keys())) {
            if (key instanceof String s && s.endsWith(".font")) UIManager.put(s, new FontUIResource(base));
        }
        Font bold = base.deriveFont(Font.BOLD);
        UIManager.put("Button.font", new FontUIResource(bold));
        UIManager.put("TabbedPane.font", new FontUIResource(bold));
        UIManager.put("TitledBorder.font", new FontUIResource(bold));
        UIManager.put("TableHeader.font", new FontUIResource(bold));

        for (String k : new String[] {"Panel", "OptionPane", "CheckBox", "RadioButton", "Slider", "SplitPane"}) {
            UIManager.put(k + ".background", c(BG));
        }
        UIManager.put("OptionPane.messageForeground", c(DEEP));
        for (String k : new String[] {"Label", "CheckBox", "RadioButton", "TitledBorder", "OptionPane.message"}) {
            UIManager.put(k + ".foreground", c(DEEP));
        }
        UIManager.put("TitledBorder.titleColor", c(VIOLET));
        UIManager.put("TitledBorder.border", new BorderUIResource(new LineBorder(LINE, 1, true)));

        // inputs
        BorderUIResource fieldBorder = new BorderUIResource(BorderFactory.createCompoundBorder(
                new LineBorder(LINE, 1), new EmptyBorder(7, 10, 7, 10)));
        for (String k : new String[] {"TextField", "PasswordField", "FormattedTextField", "TextArea", "List"}) {
            UIManager.put(k + ".background", c(Color.WHITE));
            UIManager.put(k + ".foreground", c(DEEP));
            UIManager.put(k + ".selectionBackground", c(VIOLET));
            UIManager.put(k + ".selectionForeground", c(Color.WHITE));
        }
        UIManager.put("TextField.border", fieldBorder);
        UIManager.put("PasswordField.border", fieldBorder);
        UIManager.put("FormattedTextField.border", fieldBorder);
        UIManager.put("TextField.caretForeground", c(VIOLET));
        UIManager.put("PasswordField.caretForeground", c(VIOLET));
        UIManager.put("ComboBox.background", c(Color.WHITE));
        UIManager.put("ComboBox.foreground", c(DEEP));
        UIManager.put("ComboBox.selectionBackground", c(VIOLET));
        UIManager.put("ComboBox.selectionForeground", c(Color.WHITE));
        UIManager.put("CheckBox.focus", c(BG));
        UIManager.put("RadioButton.focus", c(BG));

        // scrolling
        UIManager.put("ScrollPane.border", new BorderUIResource(new LineBorder(LINE, 1)));
        UIManager.put("ScrollBar.thumb", c(new Color(0xA78BFA)));
        UIManager.put("ScrollBar.thumbShadow", c(VIOLET));
        UIManager.put("ScrollBar.thumbHighlight", c(new Color(0xC4B5FD)));
        UIManager.put("ScrollBar.track", c(SOFT));
        UIManager.put("ScrollBar.trackHighlight", c(LINE));
        UIManager.put("ToolTip.background", c(DEEP));
        UIManager.put("ToolTip.foreground", c(Color.WHITE));

        // buttons
        UIManager.put("Button.background", c(VIOLET));
        UIManager.put("Button.foreground", c(Color.WHITE));
        UIManager.put("ButtonUI", ColorButtonUI.class.getName());
        UIManager.put(ColorButtonUI.class.getName(), ColorButtonUI.class);
        UIManager.put("TabbedPaneUI", TabsUI.class.getName());
        UIManager.put(TabsUI.class.getName(), TabsUI.class);
        UIManager.put("ComboBoxUI", FlatComboUI.class.getName());
        UIManager.put(FlatComboUI.class.getName(), FlatComboUI.class);
    }

    private static ColorUIResource c(Color color) {
        return new ColorUIResource(color);
    }

    private static String pickFont() {
        Set<String> have = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[] {"Segoe UI", "Helvetica Neue", "Inter", "Noto Sans", "DejaVu Sans"}) {
            if (have.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    // ---------- colour helpers ----------

    /** Blend a toward b (t = 0 gives a, t = 1 gives b), keeping a's transparency. */
    public static Color mix(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                a.getAlpha());
    }

    public static Color lighter(Color a, float t) { return mix(a, Color.WHITE, t); }

    public static Color darker(Color a, float t) { return mix(a, Color.BLACK, t); }

    static void smooth(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    // ---------- ready-made pieces ----------

    /** A coloured button. The default colour is violet; pass another to match its job. */
    public static JButton button(String text, Color colour) {
        JButton b = new JButton(text);
        b.setBackground(colour);
        return b;
    }

    /** A panel with a diagonal two-colour gradient and some soft decorative circles. */
    public static class GradientPanel extends JPanel {
        private final Color from;
        private final Color to;

        public GradientPanel(LayoutManager layout, Color from, Color to) {
            super(layout);
            this.from = from;
            this.to = to;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, from, w, h, to));
            g2.fillRect(0, 0, w, h);
            int r = Math.min(w, h);
            g2.setColor(new Color(255, 255, 255, 30));
            g2.fillOval((int) (w * 0.88 - r * 0.8), (int) (-r * 0.5), (int) (r * 1.6), (int) (r * 1.6));
            g2.setColor(new Color(255, 255, 255, 22));
            g2.fillOval((int) (w * 0.70 - r * 0.4), (int) (h - r * 0.45), (int) (r * 0.9), (int) (r * 0.9));
            g2.dispose();
        }
    }

    /** The round "play" logo, painted with shapes so it needs no image file. */
    public static Icon logo(int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component comp, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                smooth(g2);
                g2.setColor(new Color(255, 255, 255, 235));
                g2.fillOval(x, y, size, size);
                g2.setPaint(new GradientPaint(x, y, PINK, x + size, y + size, ORANGE));
                Path2D tri = new Path2D.Float();
                tri.moveTo(x + size * 0.38, y + size * 0.27);
                tri.lineTo(x + size * 0.76, y + size * 0.5);
                tri.lineTo(x + size * 0.38, y + size * 0.73);
                tri.closePath();
                g2.fill(tri);
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }

            @Override
            public int getIconHeight() { return size; }
        };
    }

    /** The coloured banner across the top of a dashboard: logo, title, subtitle and some buttons on the right. */
    public static JPanel header(String title, String subtitle, Color from, Color to, JComponent... right) {
        GradientPanel p = new GradientPanel(new BorderLayout(), from, to);
        p.setBorder(new EmptyBorder(14, 20, 14, 20));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 22f));
        t.setForeground(Color.WHITE);
        JLabel s = new JLabel(subtitle);
        s.setForeground(new Color(255, 255, 255, 220));
        text.add(t);
        text.add(s);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(new JLabel(logo(44)));
        left.add(text);
        p.add(left, BorderLayout.WEST);

        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        r.setOpaque(false);
        for (JComponent comp : right) r.add(comp);
        p.add(r, BorderLayout.EAST);
        return p;
    }

    /** A see-through dark button for use on top of a gradient banner. */
    public static JButton glassButton(String text) {
        return button(text, GLASS);
    }

    /** Colours a table: gradient-style header, striped rows, coloured status words. */
    public static void styleTable(JTable table) {
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0xC4B5FD));
        table.setSelectionForeground(DEEP);
        table.setDefaultRenderer(Object.class, new RowRenderer());
        JTableHeader h = table.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 36));
        h.setDefaultRenderer(new HeaderRenderer());
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer() {
            setHorizontalAlignment(SwingConstants.LEFT);
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, v, false, false, row, col);
            setBackground(accent(col).equals(VIOLET) ? new Color(0x5B21B6) : darker(accent(col), 0.15f));
            setForeground(Color.WHITE);
            setFont(t.getTableHeader().getFont());
            setBorder(new EmptyBorder(0, 8, 0, 8));
            return this;
        }
    }

    private static final class RowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, false, row, col);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setFont(t.getFont());
            if (!sel) {
                setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF5F3FF));
                setForeground(DEEP);
                String s = v == null ? "" : v.toString();
                switch (s) {
                    case "Active", "NOW_SHOWING" -> status(GREEN);
                    case "Inactive", "ARCHIVED" -> status(RED);
                    case "COMING_SOON" -> status(ORANGE);
                    case "Yes" -> status(PINK);
                    default -> { }
                }
            }
            return this;
        }

        private void status(Color colour) {
            setForeground(colour);
            setFont(getFont().deriveFont(Font.BOLD));
        }
    }

    // ---------- custom look: buttons ----------

    /** Rounded, gradient, colour-from-getBackground() button. Installed for every JButton. */
    public static class ColorButtonUI extends BasicButtonUI {

        public static ComponentUI createUI(JComponent c) {
            return new ColorButtonUI();
        }

        @Override
        protected void installDefaults(AbstractButton b) {
            super.installDefaults(b);
            b.setOpaque(false);
            b.setBorder(new EmptyBorder(9, 18, 9, 18));
            b.setMargin(new Insets(0, 0, 0, 0));
            b.setFocusPainted(false);
            b.setRolloverEnabled(true);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            AbstractButton b = (AbstractButton) c;
            ButtonModel m = b.getModel();
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = c.getWidth(), h = c.getHeight();
            int arc = Math.min(16, h);
            Color base = b.getBackground();
            boolean solid = base.getAlpha() == 255;
            if (!b.isEnabled()) base = mix(base, Color.WHITE, 0.25f);
            if (m.isPressed() && m.isArmed()) base = darker(base, 0.18f);
            else if (m.isRollover()) base = lighter(base, 0.12f);
            if (solid) {
                g2.setColor(new Color(30, 27, 75, 40));
                g2.fill(new RoundRectangle2D.Float(1, 3, w - 2, h - 3, arc, arc));
            }
            g2.setPaint(new GradientPaint(0, 0, lighter(base, 0.14f), 0, h, darker(base, 0.10f)));
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - (solid ? 3 : 1), arc, arc));
            g2.dispose();
            super.paint(g, c);
        }

        @Override
        protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setFont(b.getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(b.isEnabled() ? b.getForeground() : new Color(255, 255, 255, 215));
            BasicGraphicsUtils.drawStringUnderlineCharAt(g2, text, b.getDisplayedMnemonicIndex(),
                    textRect.x + getTextShiftOffset(), textRect.y + fm.getAscent() + getTextShiftOffset() - 1);
            g2.dispose();
        }
    }

    // ---------- custom look: tabs ----------

    /** Each tab is a coloured pill; the selected one is solid with a coloured line under the tab row. */
    public static class TabsUI extends BasicTabbedPaneUI {

        public static ComponentUI createUI(JComponent c) {
            return new TabsUI();
        }

        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabInsets = new Insets(8, 20, 8, 20);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            tabAreaInsets = new Insets(8, 12, 6, 12);
            contentBorderInsets = new Insets(0, 0, 0, 0);
            tabPane.setOpaque(false);
        }

        @Override
        protected void paintTabBackground(Graphics g, int placement, int index, int x, int y, int w, int h,
                boolean selected) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            Color col = accent(index);
            RoundRectangle2D pill = new RoundRectangle2D.Float(x + 3, y + 2, w - 6, h - 4, 18, 18);
            if (selected) {
                g2.setPaint(new GradientPaint(x, y, lighter(col, 0.12f), x, y + h, darker(col, 0.10f)));
            } else {
                g2.setColor(mix(col, Color.WHITE, 0.84f));
            }
            g2.fill(pill);
            g2.dispose();
        }

        @Override
        protected void paintText(Graphics g, int placement, Font font, FontMetrics metrics, int index, String title,
                Rectangle textRect, boolean selected) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setFont(font);
            g2.setColor(selected ? Color.WHITE : darker(accent(index), 0.15f));
            g2.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(Graphics g, int placement, int index, int x, int y, int w, int h,
                boolean selected) { }

        @Override
        protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] rects, int index,
                Rectangle iconRect, Rectangle textRect, boolean selected) { }

        @Override
        protected void paintContentBorderTopEdge(Graphics g, int placement, int selectedIndex, int x, int y, int w,
                int h) {
            g.setColor(accent(selectedIndex));
            g.fillRect(x, y, w, 3);
        }

        @Override
        protected void paintContentBorderLeftEdge(Graphics g, int placement, int selectedIndex, int x, int y, int w,
                int h) { }

        @Override
        protected void paintContentBorderBottomEdge(Graphics g, int placement, int selectedIndex, int x, int y,
                int w, int h) { }

        @Override
        protected void paintContentBorderRightEdge(Graphics g, int placement, int selectedIndex, int x, int y, int w,
                int h) { }
    }

    // ---------- custom look: combo boxes ----------

    /** Flat white combo box with a violet arrow button. */
    public static class FlatComboUI extends BasicComboBoxUI {

        public static ComponentUI createUI(JComponent c) {
            return new FlatComboUI();
        }

        @Override
        protected void installDefaults() {
            super.installDefaults();
            comboBox.setBorder(new LineBorder(LINE, 1));
            comboBox.setBackground(Color.WHITE);
        }

        @Override
        protected javax.swing.JButton createArrowButton() {
            BasicArrowButton b = new BasicArrowButton(SwingConstants.SOUTH, VIOLET, VIOLET, Color.WHITE, VIOLET);
            b.setBorder(BorderFactory.createEmptyBorder());
            return b;
        }

        @Override
        public Dimension getMinimumSize(JComponent c) {
            Dimension d = super.getMinimumSize(c);
            return new Dimension(d.width, Math.max(d.height, 32));
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            Dimension d = super.getPreferredSize(c);
            return new Dimension(d.width + 6, Math.max(d.height, 32));
        }
    }
}
