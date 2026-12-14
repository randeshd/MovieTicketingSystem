package com.movieticketing.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Booking {

    public static final int HOLD_MINUTES = 5;
    public static final int MAX_SEATS = 10;

    private int bookingId;
    private String reference;
    private Customer customer;
    private Cashier cashier;
    private Showtime showtime;
    private List<Ticket> tickets = new ArrayList<>();
    private Payment payment;
    private BookingStatus status = BookingStatus.HELD;
    private LocalDateTime bookingTime;
    private LocalDateTime holdExpiresAt;
    private BigDecimal totalAmount = BigDecimal.ZERO;

    public Booking(String reference, Showtime showtime) {
        this.reference = reference;
        this.showtime = showtime;
        this.bookingTime = LocalDateTime.now();
        this.holdExpiresAt = bookingTime.plusMinutes(HOLD_MINUTES);
    }

    public void addTicket(Ticket ticket) {
        tickets.add(ticket);
        totalAmount = calculateTotal();
    }

    public BigDecimal calculateTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < tickets.size(); i++) {
            total = total.add(tickets.get(i).getPrice());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isHoldExpired() {
        return status == BookingStatus.HELD && LocalDateTime.now().isAfter(holdExpiresAt);
    }

    public void confirm(Payment payment) {
        this.payment = payment;
        this.status = BookingStatus.CONFIRMED;
    }

    public boolean isOnline() {
        return customer != null;
    }

    public String getTicketSeatLabels() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tickets.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(tickets.get(i).getSeat().getLabel());
        }
        return sb.toString();
    }

    public int getBookingId() {
        return bookingId;
    }

    public void setBookingId(int bookingId) {
        if (bookingId > 0) {
            this.bookingId = bookingId;
        }
    }

    public String getReference() {
        return reference;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Cashier getCashier() {
        return cashier;
    }

    public void setCashier(Cashier cashier) {
        this.cashier = cashier;
    }

    public Showtime getShowtime() {
        return showtime;
    }

    public List<Ticket> getTickets() {
        return tickets;
    }

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        if (status != null) {
            this.status = status;
        }
    }

    public LocalDateTime getBookingTime() {
        return bookingTime;
    }

    public void setBookingTime(LocalDateTime bookingTime) {
        this.bookingTime = bookingTime;
    }

    public LocalDateTime getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public void setHoldExpiresAt(LocalDateTime holdExpiresAt) {
        this.holdExpiresAt = holdExpiresAt;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        if (totalAmount != null && totalAmount.compareTo(BigDecimal.ZERO) >= 0) {
            this.totalAmount = totalAmount;
        }
    }
}
