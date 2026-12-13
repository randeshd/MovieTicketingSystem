package com.movieticketing.ui;

import com.movieticketing.dao.UserDAO;
import com.movieticketing.model.User;
import java.sql.SQLException;
import javax.swing.JFrame;
import javax.swing.JOptionPane;

/**
 * Checks that a logged-in staff member is still active (#13).
 * Login checks it only once, so a cashier deactivated later could keep working.
 * Both dashboards call stillActive(...) before every button that uses the database.
 */
public final class AccountCheck {

    private AccountCheck() { } // only static methods, so nobody needs an object of this class

    /**
     * POLYMORPHISM: takes any User, so the same method works for a Cashier and a Manager.
     * Returns true if the action may go ahead. If the account was deactivated, it shows a
     * message, opens the login screen, closes the dashboard and returns false.
     */
    public static boolean stillActive(JFrame dashboard, User user) {
        try {
            if (new UserDAO().isActive(user.getUserId())) {
                return true;
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(dashboard, "Database error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return false; // can't confirm the account, so don't run the action
        }
        user.setActive(false);
        JOptionPane.showMessageDialog(dashboard,
                "Your account has been deactivated. Please contact the manager.",
                "Account deactivated", JOptionPane.WARNING_MESSAGE);
        new LoginFrame().setVisible(true);
        dashboard.dispose();
        return false;
    }
}
