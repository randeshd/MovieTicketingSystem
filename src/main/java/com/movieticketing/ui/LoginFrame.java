package com.movieticketing.ui;

import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.model.User;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** INHERITANCE: LoginFrame IS-A JFrame, so it gets all window behaviour for free. */
public class LoginFrame extends JFrame {

    private final JTextField txtEmail = new JTextField(22);
    private final JPasswordField txtPassword = new JPasswordField(22);
    private final JButton btnLogin = Theme.button("Login", Theme.VIOLET);
    private final JButton btnRegister = Theme.button("New customer? Register", Theme.PINK);

    /** Used after registering: opens the login screen with the new email already typed in. */
    public LoginFrame(String email) {
        this();
        txtEmail.setText(email);
        txtPassword.requestFocusInWindow();
    }

    public LoginFrame() {
        super("ABC Cinema - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // LEFT: big colourful welcome banner
        Theme.GradientPanel banner = new Theme.GradientPanel(new GridBagLayout(), new Color(0x4C1D95), Theme.PINK);
        banner.setPreferredSize(new Dimension(320, 440));
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel(Theme.logo(96));
        logo.setAlignmentX(CENTER_ALIGNMENT);
        JLabel name = new JLabel("ABC Cinema");
        name.setFont(name.getFont().deriveFont(Font.BOLD, 34f));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(CENTER_ALIGNMENT);
        JLabel tag = new JLabel("Pick a film. Pick a seat. Enjoy the show.");
        tag.setForeground(new Color(255, 255, 255, 225));
        tag.setAlignmentX(CENTER_ALIGNMENT);
        stack.add(logo);
        stack.add(javax.swing.Box.createVerticalStrut(18));
        stack.add(name);
        stack.add(javax.swing.Box.createVerticalStrut(6));
        stack.add(tag);
        banner.add(stack);
        add(banner, BorderLayout.WEST);

        // RIGHT: the form on a white card
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Color.WHITE);
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(10, 40, 10, 40));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 0, 5, 0);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.weightx = 1;

        JLabel welcome = new JLabel("Welcome back");
        welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 26f));
        welcome.setForeground(Theme.VIOLET);
        JLabel sub = new JLabel("Log in to book or manage tickets");
        sub.setForeground(Theme.SLATE);

        c.gridy = 0; form.add(welcome, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 18, 0); form.add(sub, c);
        c.insets = new Insets(5, 0, 2, 0);
        c.gridy = 2; form.add(label("Email"), c);
        c.insets = new Insets(0, 0, 8, 0);
        c.gridy = 3; form.add(txtEmail, c);
        c.insets = new Insets(5, 0, 2, 0);
        c.gridy = 4; form.add(label("Password"), c);
        c.insets = new Insets(0, 0, 8, 0);
        c.gridy = 5; form.add(txtPassword, c);
        c.insets = new Insets(14, 0, 6, 0);
        c.gridy = 6; form.add(btnLogin, c);
        c.insets = new Insets(2, 0, 0, 0);
        c.gridy = 7; form.add(btnRegister, c);
        right.add(form);
        add(right, BorderLayout.CENTER);

        // EVENT HANDLING: a lambda runs when the button is clicked (Enter works too).
        btnLogin.addActionListener(e -> login());
        getRootPane().setDefaultButton(btnLogin);
        btnRegister.addActionListener(e -> { new RegisterFrame().setVisible(true); dispose(); });

        pack();                       // size the window to fit its contents
        setResizable(false);
        setLocationRelativeTo(null);  // centre of the screen
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text, SwingConstants.LEFT);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
        l.setForeground(Theme.DEEP);
        return l;
    }

    private void login() {
        String email = txtEmail.getText().trim();
        String password = new String(txtPassword.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your email and password.");
            return;
        }
        try {
            User user = new UserDAO().login(email, password);
            // POLYMORPHISM: we don't know (or care) if it's a Customer, Cashier or Manager.
            JFrame dashboard = user.createDashboard();
            if (dashboard == null) { // dashboards not built yet
                JOptionPane.showMessageDialog(this, "Welcome " + user.getName() + " (" + user.getRole() + ")");
            } else {
                dashboard.setVisible(true);
                dispose();
            }
        } catch (AuthenticationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Login failed", JOptionPane.WARNING_MESSAGE);
            txtPassword.setText("");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Cannot reach the database: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
