package com.movieticketing.ui;

import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.model.User;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

public class LoginFrame extends JFrame {

    private static final Color FIELD_BG = new Color(0xFCFBFE);
    private static final Color FIELD_LINE = new Color(0xD9D2E4);
    private static final Color HINT = new Color(0x9CA3AF);
    private static final Color ICON_GRAY = new Color(0x6B7280);
    private static final String REMEMBER_FILE = "remember.txt";

    private static ImageIcon background;

    private final JTextField txtEmail = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();
    private final JCheckBox chkRemember = new JCheckBox("Remember me");
    private final JButton btnLogin = new GradientButton("Login");
    private final JButton btnRegister = new OutlineButton("New customer? Register");
    private final char echoChar = txtPassword.getEchoChar();
    private boolean showingPassword = false;

    public LoginFrame(String email) {
        this();
        txtEmail.setText(email);
        txtPassword.requestFocusInWindow();
    }

    public LoginFrame() {
        super("ABC Cinema - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        PicturePanel banner = new PicturePanel();
        banner.setPreferredSize(new Dimension(470, 700));
        add(banner, BorderLayout.WEST);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(new Color(0xF7F4FC));
        add(right, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblWelcome = new JLabel("Welcome back");
        lblWelcome.setFont(new Font("SansSerif", Font.BOLD, 32));
        lblWelcome.setForeground(Theme.VIOLET);

        JLabel lblSub = new JLabel("Log in to book or manage tickets");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 16));
        lblSub.setForeground(Theme.SLATE);

        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        form.add(lblWelcome, gbc);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 28, 0);
        form.add(lblSub, gbc);

        RoundBox emailBox = new RoundBox(new MailIcon(), txtEmail, "Email address");
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 14, 0);
        form.add(emailBox, gbc);

        RoundBox passBox = new RoundBox(new LockIcon(), txtPassword, "Password");
        final JButton btnEye = new JButton(new EyeIcon(false));
        btnEye.setPreferredSize(new Dimension(38, 38));
        btnEye.setContentAreaFilled(false);
        btnEye.setBorderPainted(false);
        btnEye.setFocusPainted(false);
        btnEye.setOpaque(false);
        btnEye.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEye.setToolTipText("Show password");
        passBox.add(btnEye, BorderLayout.EAST);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(passBox, gbc);

        chkRemember.setOpaque(false);
        chkRemember.setFont(new Font("SansSerif", Font.PLAIN, 14));
        chkRemember.setForeground(Theme.DEEP);

        JButton btnForgot = new JButton("Forgot password?");
        btnForgot.setContentAreaFilled(false);
        btnForgot.setBorderPainted(false);
        btnForgot.setFocusPainted(false);
        btnForgot.setOpaque(false);
        btnForgot.setFont(new Font("SansSerif", Font.PLAIN, 14));
        btnForgot.setForeground(Theme.VIOLET);
        btnForgot.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(chkRemember, BorderLayout.WEST);
        row.add(btnForgot, BorderLayout.EAST);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 20, 0);
        form.add(row, gbc);

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 14, 0);
        form.add(btnLogin, gbc);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 0, 0);
        form.add(btnRegister, gbc);

        right.add(form);

        String saved = readRemembered();
        if (!saved.isEmpty()) {
            txtEmail.setText(saved);
            chkRemember.setSelected(true);
        }

        btnLogin.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                login();
            }
        });

        btnRegister.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new RegisterFrame().setVisible(true);
                dispose();
            }
        });

        btnForgot.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(LoginFrame.this,
                        "Please ask the cinema manager to reset your password.",
                        "Forgot password", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        btnEye.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showingPassword = !showingPassword;
                txtPassword.setEchoChar(showingPassword ? '\0' : echoChar);
                btnEye.setIcon(new EyeIcon(showingPassword));
                btnEye.setToolTipText(showingPassword ? "Hide password" : "Show password");
            }
        });

        getRootPane().setDefaultButton(btnLogin);
        setSize(940, 700);
        setResizable(false);
        setLocationRelativeTo(null);
        // keep both placeholders visible until the customer clicks a box
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                btnLogin.requestFocusInWindow();
            }
        });
    }

    private void login() {
        final String email = txtEmail.getText().trim();
        final String password = new String(txtPassword.getPassword());

        if (email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your email and password.");
            return;
        }

        new DbTask(this, btnLogin) {
            private User user;

            @Override
            protected void work() throws Exception {
                user = new UserDAO().login(email, password);
            }

            @Override
            protected void finished() {
                saveRemembered(chkRemember.isSelected() ? email : "");
                JFrame dashboard = user.createDashboard();
                if (dashboard != null) {
                    dashboard.setVisible(true);
                    dispose();
                }
            }

            @Override
            protected void failed(Throwable cause) {
                if (cause instanceof AuthenticationException) {
                    JOptionPane.showMessageDialog(LoginFrame.this, cause.getMessage(),
                            "Login failed", JOptionPane.WARNING_MESSAGE);
                    txtPassword.setText("");
                } else {
                    super.failed(cause);
                }
            }
        }.execute();
    }

    private String readRemembered() {
        File file = new File(REMEMBER_FILE);
        if (!file.isFile()) {
            return "";
        }
        try (BufferedReader in = new BufferedReader(new FileReader(file))) {
            String line = in.readLine();
            return line == null ? "" : line.trim();
        } catch (IOException e) {
            return "";
        }
    }

    private void saveRemembered(String email) {
        File file = new File(REMEMBER_FILE);
        if (email.isEmpty()) {
            file.delete();
            return;
        }
        try (BufferedWriter out = new BufferedWriter(new FileWriter(file))) {
            out.write(email);
        } catch (IOException e) {
            // remembering the email is only a convenience, so a failed write must not block login
        }
    }

    // the picture ships inside the jar, so the login looks the same from any folder
    private static ImageIcon background() {
        if (background == null) {
            URL url = LoginFrame.class.getResource("/ui/login-background.jpg");
            if (url != null) {
                background = new ImageIcon(url);
            }
        }
        return background;
    }

    private static class PicturePanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            ImageIcon img = background();
            if (img == null) {
                g2.setColor(Theme.DEEP);
                g2.fillRect(0, 0, getWidth(), getHeight());
                return;
            }
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale = Math.max((double) getWidth() / img.getIconWidth(), (double) getHeight() / img.getIconHeight());
            int w = (int) Math.round(img.getIconWidth() * scale);
            int h = (int) Math.round(img.getIconHeight() * scale);
            g2.drawImage(img.getImage(), (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
        }
    }

    private static class RoundBox extends JPanel {
        private final Icon icon;
        private final JTextComponent field;
        private final String hint;

        RoundBox(Icon icon, JTextComponent field, String hint) {
            super(new BorderLayout());
            this.icon = icon;
            this.field = field;
            this.hint = hint;
            setOpaque(false);
            setPreferredSize(new Dimension(340, 48));
            field.setOpaque(false);
            field.setBorder(BorderFactory.createEmptyBorder(10, 42, 10, 12));
            field.setFont(new Font("SansSerif", Font.PLAIN, 15));
            add(field, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(FIELD_BG);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(FIELD_LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            icon.paintIcon(this, g2, 14, (getHeight() - icon.getIconHeight()) / 2);
            if (field.getText().isEmpty() && !field.isFocusOwner()) {
                g2.setColor(HINT);
                g2.setFont(field.getFont());
                int y = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
                g2.drawString(hint, 42, y);
            }
        }
    }

    private static class GradientButton extends JButton {
        GradientButton(String text) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 16));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(340, 48));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, Theme.VIOLET, getWidth(), 0, new Color(0xC026D3)));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            super.paintComponent(g);
        }
    }

    private static class OutlineButton extends JButton {
        OutlineButton(String text) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 16));
            setForeground(Theme.PINK);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(340, 48));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.setColor(Theme.PINK);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
            super.paintComponent(g);
        }
    }

    private static class MailIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ICON_GRAY);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawRoundRect(x, y, 17, 13, 3, 3);
            g2.drawLine(x + 1, y + 2, x + 9, y + 8);
            g2.drawLine(x + 16, y + 2, x + 9, y + 8);
        }
    }

    private static class LockIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ICON_GRAY);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawArc(x + 3, y, 10, 10, 0, 180);
            g2.drawRoundRect(x, y + 8, 15, 9, 3, 3);
            g2.fillOval(x + 7, y + 11, 2, 3);
        }
    }

    private static class EyeIcon implements Icon {
        private final boolean open;

        EyeIcon(boolean open) {
            this.open = open;
        }

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ICON_GRAY);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawOval(x, y + 2, 19, 10);
            g2.fillOval(x + 8, y + 5, 4, 4);
            if (!open) {
                g2.drawLine(x + 2, y + 13, x + 18, y + 1);
            }
        }
    }
}