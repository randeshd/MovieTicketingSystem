package com.movieticketing.ui;

import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Customer;
import com.movieticketing.model.User;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class RegisterFrame extends JFrame {

    private final JTextField txtName = new JTextField(22);
    private final JTextField txtEmail = new JTextField(22);
    private final JTextField txtPhone = new JTextField(22);
    private final JTextField txtNic = new JTextField(22);
    private final JTextField txtDob = new JTextField(22);
    private final JPasswordField txtPassword = new JPasswordField(22);
    private final JPasswordField txtConfirm = new JPasswordField(22);
    private final JButton btnRegister = Theme.button("Register", Theme.PINK);

    public RegisterFrame() {
        super("ABC Cinema - Register");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(Theme.header("Create your account", "Join ABC Cinema to book tickets online",
                new Color(0x4C1D95), Theme.PINK), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 30, 6, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.anchor = GridBagConstraints.WEST;

        addRow(form, gbc, 0, "Full name", txtName);
        addRow(form, gbc, 1, "Email", txtEmail);
        addRow(form, gbc, 2, "Phone", txtPhone);
        addRow(form, gbc, 3, "NIC", txtNic);
        addRow(form, gbc, 4, "Date of birth (YYYY-MM-DD)", txtDob);
        addRow(form, gbc, 5, "Password (8+ characters)", txtPassword);
        addRow(form, gbc, 6, "Confirm password", txtConfirm);

        add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 20, 12, 20));
        JButton btnBack = Theme.button("Back to login", Theme.SLATE);
        buttons.add(btnBack);
        buttons.add(btnRegister);
        add(buttons, BorderLayout.SOUTH);

        btnRegister.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                register();
            }
        });

        btnBack.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new LoginFrame().setVisible(true);
                dispose();
            }
        });

        getRootPane().setDefaultButton(btnRegister);
        pack();
        setLocationRelativeTo(null);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent field) {
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        gbc.gridy = row;
        gbc.gridx = 0;
        panel.add(lbl, gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void register() {
        final String name = txtName.getText().trim();
        final String email = txtEmail.getText().trim();
        String phone = txtPhone.getText().trim();
        String nic = txtNic.getText().trim().toUpperCase();
        final String password = new String(txtPassword.getPassword());
        String confirm = new String(txtConfirm.getPassword());
        LocalDate dob;

        try {
            if (name.isEmpty() || phone.isEmpty() || nic.isEmpty()) {
                throw new ValidationException("Please fill in all fields.");
            }
            if (!email.matches(User.EMAIL_REGEX)) {
                throw new ValidationException("Please enter a valid email address.");
            }
            if (!phone.matches("\\+?\\d{9,14}")) {
                throw new ValidationException("Phone must contain digits only, e.g. 0771234567.");
            }
            // sri lankan nic: 9 digits + V/X or 12 digits
            if (!nic.matches("\\d{9}[VX]|\\d{12}")) {
                throw new ValidationException("NIC must be 9 digits + V/X, or 12 digits.");
            }

            try {
                dob = LocalDate.parse(txtDob.getText().trim());
            } catch (DateTimeParseException ex) {
                throw new ValidationException("Enter date of birth as YYYY-MM-DD, e.g. 2004-08-15.");
            }
            if (!dob.isBefore(LocalDate.now())) {
                throw new ValidationException("Date of birth must be in the past.");
            }
            if (Period.between(dob, LocalDate.now()).getYears() > Customer.MAX_AGE) {
                throw new ValidationException("Please check the date of birth. A customer cannot be older than "
                        + Customer.MAX_AGE + " years.");
            }
            if (!password.equals(confirm)) {
                throw new ValidationException("Passwords do not match.");
            }
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Check details", JOptionPane.WARNING_MESSAGE);
            return;
        }

        final Customer customer = new Customer(0, name, email, null, true, 0, phone, nic, dob);
        new DbTask(this, btnRegister) {
            @Override
            protected void work() throws Exception {
                new UserDAO().registerCustomer(customer, password);
            }

            @Override
            protected void finished() {
                JOptionPane.showMessageDialog(RegisterFrame.this, "Account created. You can log in now.");
                new LoginFrame(email).setVisible(true);
                dispose();
            }
        }.execute();
    }
}
