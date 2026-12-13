package com.movieticketing.ui;

import com.movieticketing.model.Booking;
import com.movieticketing.model.Seat;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JButton;

/**
 * The 40-seat hall as clickable buttons. REUSE: the customer AND the cashier screens
 * both put one of these inside them (COMPOSITION: a screen HAS-A SeatMapPanel).
 */
public class SeatMapPanel extends JPanel {

    private static final Color TAKEN = new Color(0xF87171);
    private static final Color CHOSEN = Theme.GREEN;
    /** One colour per row, A to E, so the hall looks like a rainbow. */
    private static final Color[] ROW_COLOURS = {Theme.TEAL, Theme.BLUE, Theme.VIOLET, Theme.PINK, Theme.ORANGE};

    private final JPanel grid = new JPanel(new GridLayout(5, 8, 6, 6));
    private final Map<JButton, Seat> buttons = new LinkedHashMap<>();
    private final Map<JButton, Color> baseColour = new LinkedHashMap<>();
    private final Set<JButton> chosen = new LinkedHashSet<>();
    private Runnable onChange = () -> { };

    public SeatMapPanel() {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(new ScreenGlow(), BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
        JPanel legend = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 18, 0));
        legend.add(legendItem(Theme.VIOLET, "Available (row colours)"));
        legend.add(legendItem(CHOSEN, "Your choice"));
        legend.add(legendItem(TAKEN, "Taken"));
        add(legend, BorderLayout.SOUTH);
        setOpaque(false);
        grid.setOpaque(false);
        legend.setOpaque(false);
    }

    /** Called whenever a seat is clicked (the screen uses it to update the total). */
    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    /** Rebuild the map for one show. */
    public void load(List<Seat> seats, List<Integer> takenSeatIds) {
        grid.removeAll();
        buttons.clear();
        baseColour.clear();
        chosen.clear();
        for (Seat seat : seats) {
            JButton b = new JButton(seat.getLabel());
            b.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));
            Color own = ROW_COLOURS[Math.floorMod(seat.getRowLetter() - 'A', ROW_COLOURS.length)];
            baseColour.put(b, own);
            b.setBackground(own);
            if (takenSeatIds.contains(seat.getSeatId())) {
                b.setEnabled(false);
                b.setBackground(TAKEN);
            }
            b.addActionListener(e -> {
                if (chosen.remove(b)) {         // clicked again: un-choose it
                    b.setBackground(baseColour.get(b));
                } else if (chosen.size() >= Booking.MAX_SEATS) {   // one booking = 10 seats at most
                    JOptionPane.showMessageDialog(this, "You can choose up to " + Booking.MAX_SEATS + " seats.",
                            "Too many seats", JOptionPane.WARNING_MESSAGE);
                    return;
                } else {
                    chosen.add(b);
                    b.setBackground(CHOSEN);
                }
                onChange.run();
            });
            buttons.put(b, seat);
            grid.add(b);
        }
        grid.revalidate();
        grid.repaint();
    }

    public void clear() {
        load(new ArrayList<>(), new ArrayList<>());
    }

    public List<Seat> getSelectedSeats() {
        List<Seat> list = new ArrayList<>();
        for (JButton b : chosen) list.add(buttons.get(b));
        return list;
    }

    private static JLabel legendItem(Color colour, String text) {
        JLabel l = new JLabel(text);
        l.setIcon(new javax.swing.Icon() {
            @Override
            public void paintIcon(java.awt.Component c, java.awt.Graphics g, int x, int y) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(colour);
                g2.fillRoundRect(x, y, 16, 16, 6, 6);
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return 16; }

            @Override
            public int getIconHeight() { return 16; }
        });
        l.setIconTextGap(6);
        return l;
    }

    /** The cinema screen: a glowing curved bar with the word SCREEN on it. */
    private static final class ScreenGlow extends JPanel {
        ScreenGlow() {
            setOpaque(false);
            setPreferredSize(new java.awt.Dimension(10, 54));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            java.awt.geom.Path2D shape = new java.awt.geom.Path2D.Float();
            shape.moveTo(w * 0.08, 36);
            shape.quadTo(w / 2.0, 4, w * 0.92, 36);
            shape.lineTo(w * 0.90, 46);
            shape.quadTo(w / 2.0, 16, w * 0.10, 46);
            shape.closePath();
            g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.TEAL, w, 0, Theme.PINK));
            g2.fill(shape);
            g2.setColor(new Color(124, 58, 237, 40));
            g2.fillRoundRect((int) (w * 0.12), 46, (int) (w * 0.76), 6, 6, 6);
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(java.awt.Font.BOLD, 12f));
            String t = "S C R E E N";
            g2.drawString(t, (w - g2.getFontMetrics().stringWidth(t)) / 2, 30);
            g2.dispose();
        }
    }
}
