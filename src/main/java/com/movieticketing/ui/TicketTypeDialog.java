package com.movieticketing.ui;

import com.movieticketing.model.Seat;
import com.movieticketing.model.TicketType;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

public class TicketTypeDialog {

    public static List<TicketType> ask(Component parent, List<Seat> seats, boolean is18Plus) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 6));
        List<JComboBox<TicketType>> boxes = new ArrayList<>();

        for (int i = 0; i < seats.size(); i++) {
            Seat s = seats.get(i);
            JComboBox<TicketType> box;
            if (is18Plus) {
                box = new JComboBox<>(new TicketType[]{TicketType.FULL});
            } else {
                box = new JComboBox<>(TicketType.values());
            }
            panel.add(new JLabel("Seat " + s.getLabel()));
            panel.add(box);
            boxes.add(box);
        }
        panel.add(new JLabel("Half = under 12"));

        int choice = JOptionPane.showConfirmDialog(parent, panel, "Full or Half?", JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) {
            return null;
        }

        List<TicketType> types = new ArrayList<>();
        for (int i = 0; i < boxes.size(); i++) {
            types.add((TicketType) boxes.get(i).getSelectedItem());
        }
        return types;
    }
}
