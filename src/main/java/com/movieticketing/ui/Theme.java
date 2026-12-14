package com.movieticketing.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LayoutManager;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

public class Theme {

    public static final Color BG     = new Color(0xF4F1FF);
    public static final Color SOFT   = new Color(0xEDE9FE);
    public static final Color LINE   = new Color(0xD8CFF7);
    public static final Color DEEP   = new Color(0x1E1B4B);
    public static final Color VIOLET = new Color(0x7C3AED);
    public static final Color PINK   = new Color(0xDB2777);
    public static final Color ORANGE = new Color(0xEA580C);
    public static final Color TEAL   = new Color(0x0D9488);
    public static final Color BLUE   = new Color(0x2563EB);
    public static final Color GREEN  = new Color(0x16A34A);
    public static final Color RED    = new Color(0xE11D48);
    public static final Color SLATE  = new Color(0x64748B);
    public static final Color GLASS  = new Color(30, 27, 75);

    public static final Color[] ACCENTS = {VIOLET, PINK, TEAL, ORANGE, BLUE};

    public static Color accent(int index) {
        int i = index % ACCENTS.length;
        if (i < 0) {
            i += ACCENTS.length;
        }
        return ACCENTS[i];
    }

    public static void install() {
        Font mainFont = new Font("SansSerif", Font.PLAIN, 14);
        Font boldFont = new Font("SansSerif", Font.BOLD, 14);

        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", BG);
        UIManager.put("CheckBox.background", BG);
        UIManager.put("RadioButton.background", BG);
        UIManager.put("Label.font", mainFont);
        UIManager.put("Label.foreground", DEEP);
        UIManager.put("TextField.font", mainFont);
        UIManager.put("PasswordField.font", mainFont);
        UIManager.put("ComboBox.font", mainFont);
        UIManager.put("Button.font", boldFont);
        UIManager.put("TabbedPane.font", boldFont);
        UIManager.put("Table.font", mainFont);
        UIManager.put("TableHeader.font", boldFont);
        UIManager.put("TitledBorder.titleColor", VIOLET);
        UIManager.put("TitledBorder.font", boldFont);
    }

    public static JButton button(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton glassButton(String text) {
        return button(text, GLASS);
    }

    // escapes text and wraps it so a JLabel can show it over several lines
    public static String htmlWrap(String text, int width) {
        String safe = text == null ? "" : text;
        safe = safe.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        safe = safe.replace("\n", "<br>");
        return "<html><div style='width:" + width + "px'>" + safe + "</div></html>";
    }

    private static final Map<String, ImageIcon> POSTER_CACHE = new HashMap<>();

    // loads a poster file and scales it to fit inside width x height, keeping its shape
    public static ImageIcon posterIcon(String path, int width, int height) {
        if (path == null || path.trim().isEmpty()) {
            return null;
        }
        String key = path.trim() + "|" + width + "x" + height;
        ImageIcon cached = POSTER_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        File file = new File(path.trim());
        BufferedImage img = null;
        try {
            if (file.isFile()) {
                img = ImageIO.read(file);
            } else {
                String cp = path.trim().replace('\\', '/');
                if (cp.startsWith("resources/")) {
                    cp = cp.substring("resources/".length());
                }
                if (!cp.startsWith("/")) {
                    cp = "/" + cp;
                }
                java.net.URL url = Theme.class.getResource(cp);
                if (url != null) {
                    img = ImageIO.read(url);
                }
            }
            if (img == null) {
                return null;
            }
            double scale = Math.min((double) width / img.getWidth(), (double) height / img.getHeight());
            int w = Math.max(1, (int) Math.round(img.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(img.getHeight() * scale));
            Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
            ImageIcon icon = new ImageIcon(scaled);
            POSTER_CACHE.put(key, icon);
            return icon;
        } catch (IOException e) {
            return null;
        }
    }

    public static JPanel header(String title, String subtitle, Color startColor, Color endColor, JComponent... rightItems) {
        GradientPanel panel = new GradientPanel(new BorderLayout(), startColor, endColor);
        panel.setBorder(new EmptyBorder(14, 20, 14, 20));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblTitle.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setForeground(new Color(240, 240, 255));

        left.add(lblTitle);
        left.add(lblSub);
        panel.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        right.setOpaque(false);
        for (int i = 0; i < rightItems.length; i++) {
            right.add(rightItems[i]);
        }
        panel.add(right, BorderLayout.EAST);

        return panel;
    }

    public static void setHeaderTitle(JPanel header, String title) {
        if (header == null || !(header.getLayout() instanceof BorderLayout)) {
            return;
        }
        Component west = ((BorderLayout) header.getLayout()).getLayoutComponent(BorderLayout.WEST);
        if (west instanceof JPanel && ((JPanel) west).getComponentCount() > 0) {
            Component first = ((JPanel) west).getComponent(0);
            if (first instanceof JLabel) {
                ((JLabel) first).setText(title);
            }
        }
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(0xC4B5FD));
        table.setSelectionForeground(DEEP);
        table.setGridColor(LINE);

        JTableHeader header = table.getTableHeader();
        header.setBackground(VIOLET);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 34));
        header.setReorderingAllowed(false);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean selected, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, selected, false, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setFont(t.getFont());
                if (!selected) {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF5F3FF));
                    setForeground(DEEP);
                    String text = (val == null) ? "" : val.toString();
                    if (text.equals("Active") || text.equals("NOW_SHOWING")) {
                        setForeground(GREEN);
                        setFont(getFont().deriveFont(Font.BOLD));
                    } else if (text.equals("Inactive") || text.equals("ARCHIVED")) {
                        setForeground(RED);
                        setFont(getFont().deriveFont(Font.BOLD));
                    } else if (text.equals("COMING_SOON")) {
                        setForeground(ORANGE);
                        setFont(getFont().deriveFont(Font.BOLD));
                    } else if (text.equals("Yes")) {
                        setForeground(PINK);
                        setFont(getFont().deriveFont(Font.BOLD));
                    }
                }
                return this;
            }
        });
    }

    public static class GradientPanel extends JPanel {
        private final Color from;
        private final Color to;

        public GradientPanel(LayoutManager layout, Color from, Color to) {
            super(layout);
            this.from = from;
            this.to = to;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            GradientPaint gp = new GradientPaint(0, 0, from, getWidth(), getHeight(), to);
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
