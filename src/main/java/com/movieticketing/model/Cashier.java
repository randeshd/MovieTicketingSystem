package com.movieticketing.model;

import com.movieticketing.ui.CashierDashboard;
import javax.swing.JFrame;

public class Cashier extends User {

    private int cashierId;

    public Cashier(int userId, String name, String email, String passwordHash, boolean active, int cashierId) {
        super(userId, name, email, passwordHash, Role.CASHIER, active);
        this.cashierId = cashierId;
    }

    public void printTicket(Ticket ticket) {
        ticket.markPrinted(this);
        System.out.println(ticket.print());
    }

    @Override
    public JFrame createDashboard() {
        return new CashierDashboard(this);
    }

    public int getCashierId() {
        return cashierId;
    }

    public void setCashierId(int cashierId) {
        if (cashierId > 0) {
            this.cashierId = cashierId;
        }
    }
}
