package com.movieticketing.ui;

import com.movieticketing.dao.MovieDAO;
import com.movieticketing.dao.SeatDAO;
import com.movieticketing.dao.ShowtimeDAO;
import com.movieticketing.exception.PaymentException;
import com.movieticketing.exception.SeatUnavailableException;
import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Booking;
import com.movieticketing.model.Customer;
import com.movieticketing.model.Movie;
import com.movieticketing.model.MovieStatus;
import com.movieticketing.model.Seat;
import com.movieticketing.model.Showtime;
import com.movieticketing.model.TicketType;
import com.movieticketing.service.BookingService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

/** The customer picks a movie, a show and seats, then pays by card. COMING_SOON movies show details only. */
public class CustomerDashboard extends JFrame {

    private final Customer customer;
    private final BookingService bookingService = new BookingService();

    private final DefaultListModel<Movie> movieModel = new DefaultListModel<>();
    private final JList<Movie> lstMovies = new JList<>(movieModel);
    private final JLabel lblDetails = new JLabel(" ");
    private final JComboBox<Showtime> cmbShowtimes = new JComboBox<>();
    private final JLabel lblShowInfo = new JLabel(" ");   // "Coming soon" / "No shows scheduled yet"
    private final SeatMapPanel seatMap = new SeatMapPanel();
    private final JLabel lblSelected = new JLabel("No seats chosen");
    private final JButton btnContinue = new JButton("Continue to payment");

    public CustomerDashboard(Customer customer) {
        super("ABC Cinema - " + customer.getName());
        this.customer = customer;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // TOP: colourful banner with welcome + logout
        JButton btnLogout = Theme.glassButton("Logout");
        add(Theme.header("Welcome, " + customer.getName(), "Choose a movie, a show and your seats",
                new java.awt.Color(0x4C1D95), Theme.PINK, btnLogout), BorderLayout.NORTH);

        // LEFT: movies, details, showtimes
        lstMovies.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lstMovies.setCellRenderer(new MovieCell());
        lstMovies.setFixedCellHeight(58);
        JPanel left = new JPanel(new BorderLayout(5, 5));
        left.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 0),
                BorderFactory.createTitledBorder("Movies")));
        JButton btnRefresh = Theme.button("Refresh", Theme.BLUE);
        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        leftTop.add(btnRefresh);
        left.add(leftTop, BorderLayout.NORTH);
        left.add(new JScrollPane(lstMovies), BorderLayout.CENTER);
        JPanel leftBottom = new JPanel(new GridLayout(0, 1, 4, 4));
        leftBottom.add(lblDetails);
        leftBottom.add(new JLabel("Show:"));
        leftBottom.add(cmbShowtimes);
        lblShowInfo.setForeground(Theme.RED);
        leftBottom.add(lblShowInfo);
        left.add(leftBottom, BorderLayout.SOUTH);
        add(left, BorderLayout.WEST);

        // CENTRE: the seat map
        add(seatMap, BorderLayout.CENTER);

        // BOTTOM: selection + continue
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));
        lblSelected.setFont(lblSelected.getFont().deriveFont(java.awt.Font.BOLD));
        lblSelected.setForeground(Theme.VIOLET);
        btnContinue.setBackground(Theme.GREEN);
        bottom.add(lblSelected);
        bottom.add(btnContinue);
        add(bottom, BorderLayout.SOUTH);

        // EVENTS
        lstMovies.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) movieChosen(); });
        cmbShowtimes.addActionListener(e -> loadSeats());
        seatMap.setOnChange(this::updateSelection);
        btnContinue.addActionListener(e -> book());
        btnRefresh.addActionListener(e -> loadMovies());
        btnLogout.addActionListener(e -> { new LoginFrame().setVisible(true); dispose(); });

        loadMovies();
        setSize(950, 560);
        setLocationRelativeTo(null);
    }

    /** Reads the movie list again (at login and by Refresh), keeping the movie and show that were picked. */
    private void loadMovies() {
        Movie pickedMovie = lstMovies.getSelectedValue();
        Showtime pickedShow = (Showtime) cmbShowtimes.getSelectedItem();
        try {
            movieModel.clear();   // this also clears the selection
            for (Movie m : new MovieDAO().findForCustomers()) movieModel.addElement(m);
        } catch (SQLException ex) {
            showError(ex);
            return;
        }
        if (pickedMovie == null) {
            showNothing();
            return;
        }
        for (int i = 0; i < movieModel.size(); i++) {
            if (movieModel.get(i).getMovieId() == pickedMovie.getMovieId()) {
                lstMovies.setSelectedIndex(i);   // fires movieChosen(), which reloads its shows
                break;
            }
        }
        if (lstMovies.getSelectedValue() == null) { showNothing(); return; }   // movie was archived
        if (pickedShow != null) {
            for (int i = 0; i < cmbShowtimes.getItemCount(); i++) {
                if (cmbShowtimes.getItemAt(i).getShowtimeId() == pickedShow.getShowtimeId()) {
                    cmbShowtimes.setSelectedIndex(i);   // fires loadSeats()
                    break;
                }
            }
        }
    }

    private void movieChosen() {
        Movie m = lstMovies.getSelectedValue();
        if (m == null) return;
        lblDetails.setText("<html><span style='color:#7C3AED'><b>" + m.getGenre() + "</b></span> | "
                + m.getFormattedDuration()
                + (m.is18Plus() ? " | <b style='color:#E11D48'>18+</b>" : "") + "<br>Full ticket: <b>Rs. "
                + String.format("%.2f", m.getBasePrice()) + "</b></html>");

        // A COMING_SOON movie: details only, nothing to book yet
        if (m.getStatus() == MovieStatus.COMING_SOON) {
            showNoBooking("Coming soon - not open for booking yet");
            return;
        }
        try {
            List<Showtime> shows = new ShowtimeDAO().findUpcomingByMovie(m.getMovieId());
            cmbShowtimes.setModel(new DefaultComboBoxModel<>(shows.toArray(new Showtime[0])));
            if (shows.isEmpty()) {
                showNoBooking("No shows scheduled yet for this movie");
            } else {
                lblShowInfo.setText(" ");
                loadSeats();
            }
        } catch (SQLException ex) {
            showError(ex);
        }
    }

    /** Empties the show box and seat map, and says why there is nothing to book. */
    private void showNoBooking(String reason) {
        cmbShowtimes.setModel(new DefaultComboBoxModel<>());
        seatMap.clear();
        lblShowInfo.setText(reason);
        updateSelection();
    }

    /** Nothing picked (or the picked movie is gone after Refresh). */
    private void showNothing() {
        lblDetails.setText(" ");
        showNoBooking(" ");
    }

    private void loadSeats() {
        Showtime show = (Showtime) cmbShowtimes.getSelectedItem();
        if (show == null) return;
        try {
            SeatDAO seatDAO = new SeatDAO();
            seatMap.load(seatDAO.findAll(), seatDAO.findTakenSeatIds(show.getShowtimeId()));
            updateSelection();
        } catch (SQLException ex) {
            showError(ex);
        }
    }

    private void updateSelection() {
        List<Seat> chosen = seatMap.getSelectedSeats();
        lblSelected.setText(chosen.isEmpty() ? "No seats chosen" : "Seats: " + chosen);
        btnContinue.setEnabled(cmbShowtimes.getSelectedItem() != null);   // nothing to pay for without a show
    }

    private void book() {
        Showtime show = (Showtime) cmbShowtimes.getSelectedItem();
        List<Seat> seats = seatMap.getSelectedSeats();
        if (show == null || seats.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Choose a movie, a show and at least one seat.");
            return;
        }
        List<TicketType> types = TicketTypeDialog.ask(this, seats, show.getMovie().is18Plus());
        if (types == null) return;

        try {
            // Step 1: hold the seats for 5 minutes
            Booking booking = bookingService.holdOnline(customer, show, seats, types);
            String until = booking.getHoldExpiresAt().format(DateTimeFormatter.ofPattern("HH:mm"));

            // Step 2: pay. Wrong digits? Say so and ask again - the seats stay yours.
            while (true) {
                String last4 = JOptionPane.showInputDialog(this,
                        String.format("Total: Rs. %.2f%nYour seats are held until %s.%n%nCard number - last 4 digits:",
                                booking.getTotalAmount(), until),
                        "Pay by card", JOptionPane.PLAIN_MESSAGE);
                if (last4 == null) {
                    bookingService.cancelHold(booking);   // free the seats now, not in 5 minutes
                    JOptionPane.showMessageDialog(this, "Payment cancelled. Your seats have been released.");
                    loadSeats();
                    return;
                }
                try {
                    bookingService.payOnline(booking, last4.trim());
                    break;   // paid
                } catch (PaymentException ex) {
                    if (booking.isHoldExpired()) {
                        throw new SeatUnavailableException("Your 5-minute seat hold ran out. Please choose your seats again.");
                    }
                    JOptionPane.showMessageDialog(this, ex.getMessage() + " Please try again.",
                            "Check the card digits", JOptionPane.WARNING_MESSAGE);
                }
            }
            JOptionPane.showMessageDialog(this,
                    "Booked! Your reference is " + booking.getReference()
                    + "\nShow it at the counter to collect your tickets.",
                    "Booking confirmed", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException | SeatUnavailableException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot book", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showError(ex);
        }
        loadSeats();
    }

    private void showError(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    /** One row of the movie list: coloured stripe, bold title, genre and duration underneath. */
    private static final class MovieCell extends JPanel implements javax.swing.ListCellRenderer<Object> {
        private final JLabel title = new JLabel();
        private final JLabel sub = new JLabel();

        MovieCell() {
            super(new java.awt.GridLayout(2, 1));
            title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 15f));
            sub.setForeground(Theme.SLATE);
            add(title);
            add(sub);
        }

        @Override
        public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean selected, boolean focus) {
            Movie m = (Movie) value;
            java.awt.Color stripe = Theme.accent(index);
            title.setText(m.getTitle());
            title.setForeground(selected ? stripe : Theme.DEEP);
            sub.setText("<html>" + m.getGenre() + " \u2022 " + m.getFormattedDuration()
                    + (m.is18Plus() ? " \u2022 <b style='color:#E11D48'>18+</b>" : "")
                    + (m.getStatus() == MovieStatus.COMING_SOON ? " \u2022 <b style='color:#EA580C'>Coming soon</b>" : "")
                    + "</html>");
            setBackground(selected ? Theme.mix(stripe, java.awt.Color.WHITE, 0.85f) : java.awt.Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.SOFT),
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 6, 0, 0, stripe),
                            BorderFactory.createEmptyBorder(6, 10, 6, 6))));
            return this;
        }
    }
}
