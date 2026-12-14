package com.movieticketing.ui;

import com.movieticketing.model.MovieStatus;
import com.movieticketing.model.Showtime;
import java.awt.Component;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;

public class DateBox {

    public static void style(JComboBox<LocalDate> box) {
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean selected, boolean focus) {
                String text = "";
                if (value instanceof LocalDate) {
                    text = Showtime.formatDay((LocalDate) value);
                }
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
    }

    public static void fill(JComboBox<LocalDate> box, List<LocalDate> days, LocalDate prefer) {
        box.setModel(new DefaultComboBoxModel<>(days.toArray(new LocalDate[0])));
        if (prefer != null && days.contains(prefer)) {
            box.setSelectedItem(prefer);
            return;
        }
        LocalDate today = LocalDate.now();
        if (days.contains(today)) {
            box.setSelectedItem(today);
        } else if (!days.isEmpty()) {
            box.setSelectedIndex(0);
        }
    }

    public static List<LocalDate> span(int daysBack, int daysForward) {
        List<LocalDate> days = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = daysBack; i >= 1; i--) {
            days.add(today.minusDays(i));
        }
        for (int i = 0; i <= daysForward; i++) {
            days.add(today.plusDays(i));
        }
        return days;
    }

    // today through the next 14 days
    public static List<LocalDate> bookingWindow() {
        return span(0, Showtime.BOOKING_WINDOW_DAYS);
    }

    // past sales, plus shows still inside the booking window
    public static List<LocalDate> reportSpan() {
        return span(60, Showtime.BOOKING_WINDOW_DAYS);
    }

    public static List<LocalDate> releaseChoices(MovieStatus status) {
        if (status == MovieStatus.COMING_SOON) {
            return span(0, 90);
        }
        if (status == MovieStatus.ARCHIVED) {
            return span(365, 0);
        }
        return span(90, 0);
    }
}
