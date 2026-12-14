package com.movieticketing.ui;

import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Customer;
import com.movieticketing.model.Role;
import com.movieticketing.model.User;
import java.awt.BorderLayout;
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
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class ProfilePanel extends JPanel {

    private final User user;
    private final Runnable onSaved;
    private final JTextField txtName = new JTextField(24);
    private final JTextField txtEmail = new JTextField(24);
    private final JTextField txtPhone = new JTextField(24);
    private final JTextField txtNic = new JTextField(24);
    private final JTextField txtDob = new JTextField(24);
    private final JButton btnSave = Theme.button("Save profile", Theme.GREEN);

    public ProfilePanel(User user, Runnable onSaved) {
        super(new BorderLayout());
        this.user = user;
        this.onSaved = onSaved;
        setBorder(BorderFactory.createEmptyBorder(18, 24, 16, 24));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addRow(form, gbc, row, "Full name", txtName);
        row++;
        addRow(form, gbc, row, "Email", txtEmail);
        row++;

        if (user instanceof Customer) {
            addRow(form, gbc, row, "Phone", txtPhone);
            row++;
            addRow(form, gbc, row, "NIC", txtNic);
            row++;
            addRow(form, gbc, row, "Date of birth (YYYY-MM-DD)", txtDob);
            row++;
        }

        JLabel lblRole = new JLabel(roleText(user.getRole()));
        lblRole.setFont(new Font("SansSerif", Font.PLAIN, 14));
        addRow(form, gbc, row, "Role", lblRole);
        row++;

        String status = user.isActive() ? "Active" : "Inactive";
        JLabel lblStatus = new JLabel(status);
        lblStatus.setFont(new Font("SansSerif", Font.PLAIN, 14));
        addRow(form, gbc, row, "Account", lblStatus);

        JLabel hint = new JLabel("Use Change password in the top bar to update your password.");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        hint.setForeground(Theme.SLATE);
        gbc.gridy = row + 1;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        form.add(hint, gbc);

        add(form, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        buttons.add(btnSave);
        add(buttons, BorderLayout.SOUTH);

        fillFields();

        btnSave.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                save();
            }
        });
    }

    private void fillFields() {
        txtName.setText(user.getName());
        txtEmail.setText(user.getEmail());
        if (user instanceof Customer) {
            Customer customer = (Customer) user;
            txtPhone.setText(customer.getPhone());
            txtNic.setText(customer.getNic());
            if (customer.getDateOfBirth() != null) {
                txtDob.setText(customer.getDateOfBirth().toString());
            }
        }
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent field) {
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        panel.add(lbl, gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private String roleText(Role role) {
        if (role == Role.CASHIER) {
            return "Cashier";
        }
        if (role == Role.MANAGER) {
            return "Manager";
        }
        return "Customer";
    }

    private void save() {
        final String name = txtName.getText().trim();
        final String email = txtEmail.getText().trim();
        final String oldName = user.getName();
        final String oldEmail = user.getEmail();

        String oldPhone = null;
        String oldNic = null;
        LocalDate oldDob = null;
        final Customer customer;
        if (user instanceof Customer) {
            customer = (Customer) user;
            oldPhone = customer.getPhone();
            oldNic = customer.getNic();
            oldDob = customer.getDateOfBirth();
        } else {
            customer = null;
        }
        final String keepPhone = oldPhone;
        final String keepNic = oldNic;
        final LocalDate keepDob = oldDob;

        try {
            if (name.isEmpty()) {
                throw new ValidationException("Please enter your name.");
            }
            if (name.length() > 100) {
                throw new ValidationException("Name must be 100 characters or less.");
            }
            if (!email.matches(User.EMAIL_REGEX) || email.length() > 150) {
                throw new ValidationException("Please enter a valid email address.");
            }
            user.setName(name);
            user.setEmail(email);

            if (customer != null) {
                String phone = txtPhone.getText().trim();
                String nic = txtNic.getText().trim().toUpperCase();
                if (!phone.matches("\\+?\\d{9,14}")) {
                    throw new ValidationException("Phone must contain digits only, e.g. 0771234567.");
                }
                if (!nic.matches("\\d{9}[VX]|\\d{12}")) {
                    throw new ValidationException("NIC must be 9 digits + V/X, or 12 digits.");
                }
                LocalDate dob;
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
                customer.setPhone(phone);
                customer.setNic(nic);
                customer.setDateOfBirth(dob);
            }
        } catch (ValidationException ex) {
            restore(oldName, oldEmail, customer, keepPhone, keepNic, keepDob);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Check details", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new DbTask(this, btnSave) {
            @Override
            protected void work() throws Exception {
                UserDAO dao = new UserDAO();
                if (!dao.isActive(user.getUserId())) {
                    throw new AuthenticationException("Your account was deactivated. Please log in again.");
                }
                dao.updateProfile(user);
            }

            @Override
            protected void finished() {
                fillFields();
                if (onSaved != null) {
                    onSaved.run();
                }
                JOptionPane.showMessageDialog(ProfilePanel.this, "Profile saved.");
            }

            @Override
            protected void failed(Throwable cause) {
                restore(oldName, oldEmail, customer, keepPhone, keepNic, keepDob);
                super.failed(cause);
            }
        }.execute();
    }

    private void restore(String oldName, String oldEmail, Customer customer,
                         String oldPhone, String oldNic, LocalDate oldDob) {
        user.setName(oldName);
        user.setEmail(oldEmail);
        if (customer != null) {
            customer.setPhone(oldPhone);
            customer.setNic(oldNic);
            customer.setDateOfBirth(oldDob);
        }
        fillFields();
    }
}
