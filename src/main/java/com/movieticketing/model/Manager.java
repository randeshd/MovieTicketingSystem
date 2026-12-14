package com.movieticketing.model;

import com.movieticketing.ui.ManagerDashboard;
import javax.swing.JFrame;

public class Manager extends User {

    private int managerId;

    public Manager(int userId, String name, String email, String passwordHash, boolean active, int managerId) {
        super(userId, name, email, passwordHash, Role.MANAGER, active);
        this.managerId = managerId;
    }

    @Override
    public JFrame createDashboard() {
        return new ManagerDashboard(this);
    }

    public int getManagerId() {
        return managerId;
    }

    public void setManagerId(int managerId) {
        if (managerId > 0) {
            this.managerId = managerId;
        }
    }
}
