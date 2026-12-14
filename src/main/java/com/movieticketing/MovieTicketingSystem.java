package com.movieticketing;

import com.movieticketing.ui.LoginFrame;
import com.movieticketing.ui.Theme;
import java.awt.EventQueue;
import javax.swing.UIManager;

public class MovieTicketingSystem {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            System.err.println("Could not set look and feel: " + e.getMessage());
        }

        Theme.install();

        EventQueue.invokeLater(new Runnable() {
            @Override
            public void run() {
                new LoginFrame().setVisible(true);
            }
        });
    }
}
