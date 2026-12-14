package com.movieticketing.ui;

import com.movieticketing.exception.AuthenticationException;
import java.awt.Component;
import java.awt.Window;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

// runs slow database work away from the ui thread so the window does not freeze
public abstract class DbTask extends SwingWorker<Void, Void> {

    private final Component parent;
    private final JButton busyButton;
    private final String warnTitle;

    public DbTask(Component parent) {
        this(parent, null, "Check details");
    }

    public DbTask(Component parent, JButton busyButton) {
        this(parent, busyButton, "Check details");
    }

    public DbTask(Component parent, JButton busyButton, String warnTitle) {
        this.parent = parent;
        this.busyButton = busyButton;
        this.warnTitle = warnTitle;
        if (busyButton != null) {
            busyButton.setEnabled(false);
        }
    }

    protected abstract void work() throws Exception;

    protected abstract void finished();

    protected void failed(Throwable cause) {
        if (cause instanceof AuthenticationException) {
            JOptionPane.showMessageDialog(parent, cause.getMessage(), "Signed out", JOptionPane.WARNING_MESSAGE);
            signOut();
        } else if (cause instanceof SQLException) {
            System.err.println("Database error: " + cause.getMessage());
            JOptionPane.showMessageDialog(parent, "A database error occurred. Please try again.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        } else {
            String msg = cause.getMessage();
            if (msg == null || msg.isEmpty()) {
                msg = "Something went wrong. Please try again.";
            }
            JOptionPane.showMessageDialog(parent, msg, warnTitle, JOptionPane.WARNING_MESSAGE);
        }
    }

    // a deactivated account must not keep working in the window it already opened
    private void signOut() {
        Window win;
        if (parent instanceof Window) {
            win = (Window) parent;
        } else {
            win = SwingUtilities.getWindowAncestor(parent);
        }
        Window frame = win;
        while (frame != null && !(frame instanceof JFrame)) {
            frame = frame.getOwner();
        }
        new LoginFrame().setVisible(true);
        if (frame != null) {
            frame.dispose();
        } else if (win != null) {
            win.dispose();
        }
    }

    @Override
    protected Void doInBackground() throws Exception {
        work();
        return null;
    }

    @Override
    protected final void done() {
        if (busyButton != null) {
            busyButton.setEnabled(true);
        }
        try {
            get();
            finished();
        } catch (Exception ex) {
            Throwable cause = ex.getCause();
            if (cause == null) {
                cause = ex;
            }
            failed(cause);
        }
    }
}