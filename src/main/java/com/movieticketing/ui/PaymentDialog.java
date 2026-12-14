package com.movieticketing.ui;

import com.movieticketing.exception.PaymentException;
import com.movieticketing.exception.SeatUnavailableException;
import com.movieticketing.model.Booking;
import com.movieticketing.service.BookingService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;

public class PaymentDialog extends JDialog {

    private final Booking booking;
    private final BookingService bookingService;
    private final JTextField txtCard = new JTextField(22);
    private final JTextField txtName = new JTextField(22);
    private final JTextField txtCvn = new JTextField(6);
    private final JLabel lblCountdown = new JLabel();
    private final JButton btnPay = Theme.button("Pay now", Theme.GREEN);
    private final Timer timer;
    private boolean paid = false;

    public PaymentDialog(JFrame parent, Booking booking, BookingService bookingService) {
        super(parent, "Pay by card", true);
        this.booking = booking;
        this.bookingService = bookingService;
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(2, 0, 2, 0);

        JLabel lblTotal = new JLabel(String.format("Total: Rs. %.2f", booking.getTotalAmount()));
        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTotal.setForeground(Theme.VIOLET);
        gbc.gridy = 0;
        form.add(lblTotal, gbc);

        gbc.gridy = 1;
        form.add(new JLabel("Seats: " + booking.getTicketSeatLabels()), gbc);

        String until = booking.getHoldExpiresAt().format(DateTimeFormatter.ofPattern("HH:mm"));
        gbc.gridy = 2;
        gbc.insets = new Insets(2, 0, 10, 0);
        form.add(new JLabel("Seats are held until " + until + ". Pay before time runs out."), gbc);

        lblCountdown.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblCountdown.setForeground(Theme.RED);
        gbc.gridy = 3;
        gbc.insets = new Insets(2, 0, 12, 0);
        form.add(lblCountdown, gbc);

        addField(form, gbc, 4, "Card number", txtCard);
        addField(form, gbc, 6, "Name on card", txtName);

        JLabel lblCvn = new JLabel("CVN");
        lblCvn.setFont(new Font("SansSerif", Font.BOLD, 13));
        gbc.gridy = 8;
        gbc.insets = new Insets(8, 0, 2, 0);
        form.add(lblCvn, gbc);

        JPanel cvnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cvnRow.setOpaque(false);
        cvnRow.add(txtCvn);
        JLabel cvnHint = new JLabel("3 or 4 digits");
        cvnHint.setForeground(Theme.SLATE);
        cvnRow.add(cvnHint);
        gbc.gridy = 9;
        gbc.insets = new Insets(0, 0, 4, 0);
        form.add(cvnRow, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnCancel = Theme.button("Cancel booking", Theme.SLATE);
        buttons.add(btnCancel);
        buttons.add(btnPay);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        btnPay.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                pay();
            }
        });

        btnCancel.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cancel();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancel();
            }
        });

        getRootPane().setDefaultButton(btnPay);

        // tick every second so the customer sees the hold running out
        timer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        tick();
        timer.start();

        pack();
        setMinimumSize(getSize());
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void addField(JPanel form, GridBagConstraints gbc, int row, String caption, JTextField field) {
        JLabel label = new JLabel(caption);
        label.setFont(new Font("SansSerif", Font.BOLD, 13));
        gbc.gridy = row;
        gbc.insets = new Insets(6, 0, 2, 0);
        form.add(label, gbc);
        gbc.gridy = row + 1;
        gbc.insets = new Insets(0, 0, 2, 0);
        form.add(field, gbc);
    }

    public boolean isPaid() {
        return paid;
    }

    private void tick() {
        if (paid) {
            timer.stop();
            return;
        }
        long seconds = Duration.between(LocalDateTime.now(), booking.getHoldExpiresAt()).getSeconds();
        if (seconds <= 0) {
            timer.stop();
            releaseQuietly();
            JOptionPane.showMessageDialog(this, "The 5-minute seat hold expired. Please choose seats again.",
                    "Hold expired", JOptionPane.WARNING_MESSAGE);
            dispose();
            return;
        }
        lblCountdown.setText(String.format("Time left to pay: %d:%02d", seconds / 60, seconds % 60));
    }

    private void pay() {
        final String number = txtCard.getText().trim();
        final String name = txtName.getText().trim();
        final String cvn = txtCvn.getText().trim();
        if (!number.replace(" ", "").matches("\\d{16}")) {
            JOptionPane.showMessageDialog(this, "Enter the 16-digit card number.",
                    "Check card", JOptionPane.WARNING_MESSAGE);
            txtCard.requestFocus();
            return;
        }
        if (!name.matches("[A-Za-z][A-Za-z .'-]{1,48}")) {
            JOptionPane.showMessageDialog(this, "Enter the name printed on the card.",
                    "Check card", JOptionPane.WARNING_MESSAGE);
            txtName.requestFocus();
            return;
        }
        if (!cvn.matches("\\d{3,4}")) {
            JOptionPane.showMessageDialog(this, "Enter the 3 or 4 digit CVN.",
                    "Check card", JOptionPane.WARNING_MESSAGE);
            txtCvn.requestFocus();
            return;
        }
        new DbTask(this, btnPay) {
            @Override
            protected void work() throws Exception {
                bookingService.payOnline(booking, number, name, cvn);
            }

            @Override
            protected void finished() {
                paid = true;
                timer.stop();
                dispose();
            }

            @Override
            protected void failed(Throwable cause) {
                if (cause instanceof SeatUnavailableException) {
                    timer.stop();
                    JOptionPane.showMessageDialog(PaymentDialog.this, cause.getMessage(),
                            "Hold expired", JOptionPane.WARNING_MESSAGE);
                    dispose();
                } else if (cause instanceof PaymentException) {
                    JOptionPane.showMessageDialog(PaymentDialog.this, cause.getMessage(),
                            "Payment failed", JOptionPane.WARNING_MESSAGE);
                } else {
                    super.failed(cause);
                }
            }
        }.execute();
    }

    private void cancel() {
        timer.stop();
        releaseQuietly();
        dispose();
    }

    private void releaseQuietly() {
        new DbTask(this) {
            @Override
            protected void work() throws Exception {
                bookingService.cancelOnline(booking);
            }

            @Override
            protected void finished() {
            }

            @Override
            protected void failed(Throwable cause) {
                System.err.println("PaymentDialog release error: " + cause.getMessage());
            }
        }.execute();
    }
}