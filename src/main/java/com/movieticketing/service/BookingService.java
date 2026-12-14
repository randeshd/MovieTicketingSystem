package com.movieticketing.service;

import com.movieticketing.dao.BookingDAO;
import com.movieticketing.dao.SettingDAO;
import com.movieticketing.exception.PaymentException;
import com.movieticketing.exception.SeatUnavailableException;
import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Booking;
import com.movieticketing.model.CardPayment;
import com.movieticketing.model.Cashier;
import com.movieticketing.model.Customer;
import com.movieticketing.model.Movie;
import com.movieticketing.model.Payment;
import com.movieticketing.model.Seat;
import com.movieticketing.model.Showtime;
import com.movieticketing.model.Ticket;
import com.movieticketing.model.TicketType;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.List;

public class BookingService {

    private static final String REF_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingDAO bookingDAO = new BookingDAO();
    private final SettingDAO settingDAO = new SettingDAO();

    public Booking holdOnline(Customer customer, Showtime showtime, List<Seat> seats, List<TicketType> types)
            throws ValidationException, SeatUnavailableException, SQLException {
        if (!showtime.isOnlineBookingOpen()) {
            throw new ValidationException("Online booking closes 15 minutes before the show. Please buy at the counter.");
        }
        checkAge(customer, showtime.getMovie());

        Booking booking = buildBooking(showtime, seats, types);
        booking.setCustomer(customer);
        return saveWithRetry(booking);
    }

    public void payOnline(Booking booking, String cardNumber, String nameOnCard, String cvn)
            throws PaymentException, SeatUnavailableException, SQLException {
        Payment payment = new CardPayment(booking.getTotalAmount(), cardNumber, nameOnCard, cvn);
        payment.process();
        booking.confirm(payment);
        bookingDAO.confirm(booking);
    }

    public void cancelOnline(Booking booking) throws SQLException {
        bookingDAO.cancelHold(booking.getBookingId());
    }

    public Booking sellAtCounter(Cashier cashier, Showtime showtime, List<Seat> seats,
                                 List<TicketType> types, Payment payment)
            throws ValidationException, SeatUnavailableException, PaymentException, SQLException {
        Booking booking = buildBooking(showtime, seats, types);
        booking.setCashier(cashier);
        booking = saveWithRetry(booking);

        payment.setAmount(booking.getTotalAmount());
        try {
            payment.process();
        } catch (PaymentException e) {
            // seats were reserved but payment failed, so free them again
            bookingDAO.cancelHold(booking.getBookingId());
            throw e;
        }
        booking.confirm(payment);
        bookingDAO.confirm(booking);
        return booking;
    }

    private Booking buildBooking(Showtime showtime, List<Seat> seats, List<TicketType> types)
            throws ValidationException, SQLException {
        Movie movie = showtime.getMovie();
        if (!movie.isBookable()) {
            throw new ValidationException(movie.getTitle() + " is not open for booking.");
        }
        String dateProblem = showtime.bookingDateMessage();
        if (dateProblem != null) {
            throw new ValidationException(dateProblem);
        }
        if (seats == null || seats.isEmpty() || seats.size() > Booking.MAX_SEATS) {
            throw new ValidationException("Choose between 1 and " + Booking.MAX_SEATS + " seats.");
        }
        if (types == null || types.size() != seats.size()) {
            throw new ValidationException("Choose Full or Half for every seat.");
        }

        double halfPercent = settingDAO.getHalfTicketPercent();
        Booking booking = new Booking(generateReference(), showtime);

        for (int i = 0; i < seats.size(); i++) {
            TicketType type = types.get(i);
            if (type == TicketType.HALF && movie.is18Plus()) {
                throw new ValidationException("Half tickets are not available for 18+ movies.");
            }
            BigDecimal ticketPrice = movie.priceFor(type, halfPercent);
            booking.addTicket(new Ticket(seats.get(i), showtime, type, ticketPrice));
        }
        return booking;
    }

    private Booking saveWithRetry(Booking booking) throws SeatUnavailableException, SQLException {
        bookingDAO.releaseExpiredHolds();

        // retry up to 3 times if a random booking reference collides
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                bookingDAO.holdSeats(booking);
                return booking;
            } catch (SQLException e) {
                if (e.getErrorCode() != 1062 || attempt == 3) {
                    throw e;
                }
                booking = rebuildWithNewReference(booking);
            }
        }
        return booking;
    }

    private Booking rebuildWithNewReference(Booking oldBooking) {
        Booking next = new Booking(generateReference(), oldBooking.getShowtime());
        next.setCustomer(oldBooking.getCustomer());
        next.setCashier(oldBooking.getCashier());
        List<Ticket> oldTickets = oldBooking.getTickets();
        for (int i = 0; i < oldTickets.size(); i++) {
            next.addTicket(oldTickets.get(i));
        }
        return next;
    }

    private void checkAge(Customer customer, Movie movie) throws ValidationException {
        if (!customer.canBook(movie)) {
            throw new ValidationException(movie.getTitle() + " is 18+. You must be 18 or older to book it.");
        }
    }

    private String generateReference() {
        StringBuilder sb = new StringBuilder("BK-");
        for (int i = 0; i < 6; i++) {
            int idx = RANDOM.nextInt(REF_CHARS.length());
            sb.append(REF_CHARS.charAt(idx));
        }
        return sb.toString();
    }
}
