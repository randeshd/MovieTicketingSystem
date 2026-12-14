package com.movieticketing.ui;

import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.model.User;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

public class ChangePasswordDialog extends JDialog {

    private final User user;
    private final JPasswordField txtCurrent = new JPasswordField(16);
    private final JPasswordField txtNew = new JPasswordField(16);
    private final JPasswordField txtConfirm = new JPasswordField(16);
    private final JButton btnSave = Theme.button("Save", Theme.GREEN);

    public ChangePasswordDialog(JFrame parent, User user) {
        super(parent, "Change password", true);
        this.user = user;

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        form.add(new JLabel("Current password"));
        form.add(txtCurrent);
        form.add(new JLabel("New password (8+)"));
        form.add(txtNew);
        form.add(new JLabel("Confirm new password"));
        form.add(txtConfirm);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnCancel = Theme.button("Cancel", Theme.SLATE);
        buttons.add(btnCancel);
        buttons.add(btnSave);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        btnSave.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                save();
            }
        });

        btnCancel.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        getRootPane().setDefaultButton(btnSave);
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void save() {
        final String current = new String(txtCurrent.getPassword());
        final String next = new String(txtNew.getPassword());
        String confirm = new String(txtConfirm.getPassword());

        if (!next.equals(confirm)) {
            JOptionPane.showMessageDialog(this, "New passwords do not match.",
                    "Check details", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new DbTask(this, btnSave) {
            @Override
            protected void work() throws Exception {
                new UserDAO().changePassword(user.getUserId(), current, next);
            }

            @Override
            protected void finished() {
                JOptionPane.showMessageDialog(ChangePasswordDialog.this,
                        "Password changed. Use it next time you log in.",
                        "Password changed", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            }

            @Override
            protected void failed(Throwable cause) {
                if (cause instanceof AuthenticationException) {
                    JOptionPane.showMessageDialog(ChangePasswordDialog.this, cause.getMessage(),
                            "Wrong password", JOptionPane.WARNING_MESSAGE);
                } else {
                    super.failed(cause);
                }
            }
        }.execute();
    }
}