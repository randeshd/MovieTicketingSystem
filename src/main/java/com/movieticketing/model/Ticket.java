package com.movieticketing.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Ticket implements Printable {

    private int ticketId;
    private Seat seat;
    private Showtime showtime;
    private TicketType type;
    private BigDecimal price;
    private LocalDateTime printedAt;
    private Cashier printedBy;

    public Ticket(Seat seat, Showtime showtime, TicketType type, BigDecimal price) {
        this.seat = seat;
        this.showtime = showtime;
        this.type = type;
        this.price = price;
    }

    public boolean needsIdCheck() {
        return showtime.getMovie().is18Plus();
    }

    public boolean isPrinted() {
        return printedAt != null;
    }

    public void markPrinted(Cashier cashier) {
        this.printedAt = LocalDateTime.now();
        this.printedBy = cashier;
    }

    @Override
    public String print() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy  HH:mm");
        String text = "==== ABC CINEMA ====\n"
                + showtime.getMovie().getTitle() + "\n"
                + showtime.getStartDateTime().format(fmt) + "\n"
                + "Seat: " + seat.getLabel() + "   " + type + "\n"
                + String.format("Rs. %.2f", price) + "\n";

        if (needsIdCheck()) {
            text += "ID CHECK REQUIRED\n";
        }
        text += "====================";
        return text;
    }

    public int getTicketId() {
        return ticketId;
    }

    public void setTicketId(int ticketId) {
        if (ticketId > 0) {
            this.ticketId = ticketId;
        }
    }

    public Seat getSeat() {
        return seat;
    }

    public Showtime getShowtime() {
        return showtime;
    }

    public TicketType getType() {
        return type;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public LocalDateTime getPrintedAt() {
        return printedAt;
    }

    public void setPrintedAt(LocalDateTime printedAt) {
        this.printedAt = printedAt;
    }

    public Cashier getPrintedBy() {
        return printedBy;
    }

    public void setPrintedBy(Cashier printedBy) {
        this.printedBy = printedBy;
    }
}
