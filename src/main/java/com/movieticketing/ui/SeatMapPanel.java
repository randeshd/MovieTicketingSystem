package com.movieticketing.ui;

import com.movieticketing.model.Booking;
import com.movieticketing.model.Seat;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class SeatMapPanel extends JPanel {

    private static final Color AVAILABLE = Theme.BLUE;
    private static final Color TAKEN = new Color(0xF87171);
    private static final Color HELD = new Color(0xF59E0B);
    private static final Color CHOSEN = Theme.GREEN;

    private final JPanel leftSeats = new JPanel(new GridLayout(5, 4, 8, 8));
    private final JPanel rightSeats = new JPanel(new GridLayout(5, 4, 8, 8));
    private final Map<JButton, Seat> buttons = new LinkedHashMap<>();
    private final Set<JButton> chosen = new LinkedHashSet<>();
    private Runnable onChange;

    public SeatMapPanel() {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setOpaque(false);

        Theme.GradientPanel screenBar = new Theme.GradientPanel(new BorderLayout(), Theme.TEAL, Theme.PINK);
        screenBar.setPreferredSize(new Dimension(10, 34));
        JLabel lblScreen = new JLabel("S C R E E N", SwingConstants.CENTER);
        lblScreen.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblScreen.setForeground(Color.WHITE);
        screenBar.add(lblScreen, BorderLayout.CENTER);
        add(screenBar, BorderLayout.NORTH);

        leftSeats.setOpaque(false);
        rightSeats.setOpaque(false);

        JPanel aisle = new JPanel();
        aisle.setOpaque(false);
        aisle.setPreferredSize(new Dimension(56, 10));
        aisle.setMinimumSize(new Dimension(56, 10));

        JPanel hall = new JPanel(new GridBagLayout());
        hall.setOpaque(false);
        GridBagConstraints leftC = new GridBagConstraints();
        leftC.gridx = 0;
        leftC.gridy = 0;
        leftC.weightx = 1;
        leftC.weighty = 1;
        leftC.fill = GridBagConstraints.BOTH;
        hall.add(leftSeats, leftC);

        GridBagConstraints aisleC = new GridBagConstraints();
        aisleC.gridx = 1;
        aisleC.gridy = 0;
        aisleC.weighty = 1;
        aisleC.fill = GridBagConstraints.VERTICAL;
        aisleC.insets = new Insets(0, 4, 0, 4);
        hall.add(aisle, aisleC);

        GridBagConstraints rightC = new GridBagConstraints();
        rightC.gridx = 2;
        rightC.gridy = 0;
        rightC.weightx = 1;
        rightC.weighty = 1;
        rightC.fill = GridBagConstraints.BOTH;
        hall.add(rightSeats, rightC);
        add(hall, BorderLayout.CENTER);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        legend.setOpaque(false);
        legend.add(makeLegendBox(AVAILABLE, "Available"));
        legend.add(makeLegendBox(CHOSEN, "Selected"));
        legend.add(makeLegendBox(HELD, "Held"));
        legend.add(makeLegendBox(TAKEN, "Booked"));
        add(legend, BorderLayout.SOUTH);
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    public void load(List<Seat> seats, List<Integer> takenSeatIds, List<Integer> heldSeatIds) {
        leftSeats.removeAll();
        rightSeats.removeAll();
        buttons.clear();
        chosen.clear();

        JButton[][] leftBtns = new JButton[5][4];
        JButton[][] rightBtns = new JButton[5][4];

        for (int i = 0; i < seats.size(); i++) {
            Seat seat = seats.get(i);
            JButton btn = makeSeatButton(seat, takenSeatIds, heldSeatIds);
            buttons.put(btn, seat);

            int row = seat.getRowLetter() - 'A';
            int num = seat.getSeatNumber();
            if (row < 0 || row > 4 || num < 1 || num > 8) {
                continue;
            }
            if (num <= 4) {
                leftBtns[row][num - 1] = btn;
            } else {
                rightBtns[row][num - 5] = btn;
            }
        }

        fillBlock(leftSeats, leftBtns);
        fillBlock(rightSeats, rightBtns);
        revalidate();
        repaint();
    }

    private void fillBlock(JPanel block, JButton[][] spots) {
        for (int r = 0; r < spots.length; r++) {
            for (int c = 0; c < spots[r].length; c++) {
                if (spots[r][c] != null) {
                    block.add(spots[r][c]);
                } else {
                    JPanel empty = new JPanel();
                    empty.setOpaque(false);
                    block.add(empty);
                }
            }
        }
    }

    private JButton makeSeatButton(final Seat seat, List<Integer> takenSeatIds, List<Integer> heldSeatIds) {
        final JButton btn = new JButton(seat.getLabel());
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setBackground(AVAILABLE);
        btn.setToolTipText("Available - click to choose");

        if (takenSeatIds.contains(seat.getSeatId())) {
            btn.setEnabled(false);
            btn.setBackground(TAKEN);
            btn.setToolTipText("Already booked");
        } else if (heldSeatIds.contains(seat.getSeatId())) {
            btn.setEnabled(false);
            btn.setBackground(HELD);
            btn.setToolTipText("Held by another customer");
        }

        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (chosen.contains(btn)) {
                    chosen.remove(btn);
                    btn.setBackground(AVAILABLE);
                    btn.setToolTipText("Available - click to choose");
                } else {
                    if (chosen.size() >= Booking.MAX_SEATS) {
                        javax.swing.JOptionPane.showMessageDialog(SeatMapPanel.this,
                                "You can choose up to " + Booking.MAX_SEATS + " seats per booking.");
                        return;
                    }
                    chosen.add(btn);
                    btn.setBackground(CHOSEN);
                    btn.setToolTipText("Selected - click to unchoose");
                }
                if (onChange != null) {
                    onChange.run();
                }
            }
        });
        return btn;
    }

    public void clear() {
        load(new ArrayList<Seat>(), new ArrayList<Integer>(), new ArrayList<Integer>());
    }

    public List<Seat> getSelectedSeats() {
        List<Seat> list = new ArrayList<>();
        for (JButton b : chosen) {
            list.add(buttons.get(b));
        }
        return list;
    }

    private JPanel makeLegendBox(Color color, String text) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        item.setOpaque(false);
        JLabel swatch = new JLabel();
        swatch.setOpaque(true);
        swatch.setBackground(color);
        swatch.setPreferredSize(new Dimension(14, 14));
        item.add(swatch);
        item.add(new JLabel(text));
        return item;
    }
}
