package com.movieticketing.model;

import com.movieticketing.ui.CustomerDashboard;
import java.time.LocalDate;
import java.time.Period;
import javax.swing.JFrame;

public class Customer extends User {

    public static final int MAX_AGE = 120;

    private int customerId;
    private String phone;
    private String nic;
    private LocalDate dateOfBirth;

    public Customer(int userId, String name, String email, String passwordHash, boolean active,
                    int customerId, String phone, String nic, LocalDate dateOfBirth) {
        super(userId, name, email, passwordHash, Role.CUSTOMER, active);
        this.customerId = customerId;
        this.phone = phone;
        this.nic = nic;
        this.dateOfBirth = dateOfBirth;
    }

    public int getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public boolean canBook(Movie movie) {
        if (!movie.is18Plus()) {
            return true;
        }
        return getAge() >= 18;
    }

    @Override
    public JFrame createDashboard() {
        return new CustomerDashboard(this);
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        if (customerId > 0) {
            this.customerId = customerId;
        }
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        if (phone != null && !phone.trim().isEmpty()) {
            this.phone = phone.trim();
        }
    }

    public String getNic() {
        return nic;
    }

    public void setNic(String nic) {
        if (nic != null && !nic.trim().isEmpty()) {
            this.nic = nic.trim().toUpperCase();
        }
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        if (dateOfBirth == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        int age = Period.between(dateOfBirth, today).getYears();
        if (dateOfBirth.isBefore(today) && age <= MAX_AGE) {
            this.dateOfBirth = dateOfBirth;
        }
    }
}
