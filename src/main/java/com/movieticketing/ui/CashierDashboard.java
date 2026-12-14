package com.movieticketing.ui;

import com.movieticketing.dao.BookingDAO;
import com.movieticketing.dao.SeatDAO;
import com.movieticketing.dao.ShowtimeDAO;
import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.exception.PaymentException;
import com.movieticketing.model.Booking;
import com.movieticketing.model.BookingStatus;
import com.movieticketing.model.CardPayment;
import com.movieticketing.model.CashPayment;
import com.movieticketing.model.Cashier;
import com.movieticketing.model.Movie;
import com.movieticketing.model.Payment;
import com.movieticketing.model.Seat;
import com.movieticketing.model.Showtime;
import com.movieticketing.model.Ticket;
import com.movieticketing.model.TicketType;
import com.movieticketing.service.BookingService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

public class CashierDashboard extends JFrame {

    private final Cashier cashier;
    private final BookingService bookingService = new BookingService();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final UserDAO userDAO = new UserDAO();

    private final JComboBox<Movie> cmbMovies = new JComboBox<>();
    private final JComboBox<Showtime> cmbShows = new JComboBox<>();
    private final JLabel lblToday = new JLabel(Showtime.todayLabel());
    private List<Showtime> allShows = new ArrayList<>();
    private boolean fillingShows = false;
    private final SeatMapPanel seatMap = new SeatMapPanel();
    private final JRadioButton rdoCash = new JRadioButton("Cash", true);
    private final JRadioButton rdoCard = new JRadioButton("Card");
    private final JTextField txtReceived = new JTextField(8);
    private final JButton btnSell = Theme.button("Sell", Theme.GREEN);
    private final JButton btnPrint = Theme.button("Print tickets", Theme.ORANGE);

    private final JTextField txtReference = new JTextField(12);
    private final JTextArea txtBooking = new JTextArea(14, 50);
    private Booking foundBooking;

    public CashierDashboard(Cashier cashier) {
        super("ABC Cinema - Cashier: " + cashier.getName());
        this.cashier = cashier;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JButton btnLogout = Theme.glassButton("Logout");
        JButton btnPassword = Theme.glassButton("Change password");
        final JPanel header = Theme.header("Cashier: " + cashier.getName(), "Sell walk-in tickets and issue online bookings",
                new Color(0x0F766E), Theme.BLUE, btnPassword, btnLogout);
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Sell tickets", buildSellTab());
        tabs.addTab("Issue tickets", buildIssueTab());
        tabs.addTab("Profile", new ProfilePanel(cashier, new Runnable() {
            @Override
            public void run() {
                setTitle("ABC Cinema - Cashier: " + cashier.getName());
                Theme.setHeaderTitle(header, "Cashier: " + cashier.getName());
            }
        }));
        add(tabs, BorderLayout.CENTER);

        btnLogout.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new LoginFrame().setVisible(true);
                dispose();
            }
        });

        btnPassword.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new ChangePasswordDialog(CashierDashboard.this, cashier).setVisible(true);
            }
        });

        loadShows();
        setSize(1100, 640);
        setLocationRelativeTo(null);
    }

    private JPanel buildSellTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        lblToday.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblToday.setForeground(Theme.DEEP);
        lblToday.setOpaque(true);
        lblToday.setBackground(Theme.SOFT);
        lblToday.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        JLabel lblMovie = new JLabel("1. Movie");
        JLabel lblTime = new JLabel("2. Showtime");
        lblMovie.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblTime.setFont(new Font("SansSerif", Font.BOLD, 13));
        cmbMovies.setPreferredSize(new java.awt.Dimension(220, 28));
        cmbShows.setPreferredSize(new java.awt.Dimension(230, 28));

        cmbShows.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean selected, boolean focus) {
                String text = "";
                if (value instanceof Showtime) {
                    Showtime show = (Showtime) value;
                    text = Showtime.formatDay(show.getShowDate()) + "  " + show.getTimeLabel();
                }
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });

        JButton btnRefresh = Theme.button("Refresh", Theme.BLUE);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        filters.add(lblMovie);
        filters.add(cmbMovies);
        filters.add(lblTime);
        filters.add(cmbShows);
        filters.add(btnRefresh);

        JPanel north = new JPanel(new BorderLayout(12, 0));
        north.setBorder(BorderFactory.createEmptyBorder(4, 0, 6, 0));
        north.add(filters, BorderLayout.CENTER);
        north.add(lblToday, BorderLayout.EAST);
        panel.add(north, BorderLayout.NORTH);

        panel.add(seatMap, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        ButtonGroup payGroup = new ButtonGroup();
        payGroup.add(rdoCash);
        payGroup.add(rdoCard);

        south.add(new JLabel("Payment:"));
        south.add(rdoCash);
        south.add(rdoCard);
        south.add(new JLabel("Cash received (Rs.):"));
        south.add(txtReceived);
        south.add(btnSell);
        panel.add(south, BorderLayout.SOUTH);

        cmbMovies.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!fillingShows) {
                    fillShows();
                }
            }
        });

        cmbShows.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!fillingShows) {
                    loadSeats();
                }
            }
        });

        btnRefresh.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadShows();
            }
        });

        rdoCash.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                txtReceived.setEnabled(true);
            }
        });

        rdoCard.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                txtReceived.setEnabled(false);
            }
        });

        btnSell.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sell();
            }
        });

        return panel;
    }

    private void checkActive() throws AuthenticationException, SQLException {
        if (!userDAO.isActive(cashier.getUserId())) {
            throw new AuthenticationException("Your account was deactivated. Please log in again.");
        }
    }

    private void loadShows() {
        lblToday.setText(Showtime.todayLabel());
        new DbTask(this) {
            private List<Showtime> shows;

            @Override
            protected void work() throws Exception {
                checkActive();
                shows = new ShowtimeDAO().findBookable();
            }

            @Override
            protected void finished() {
                allShows = shows;
                List<Movie> movies = new ArrayList<>();
                List<Integer> ids = new ArrayList<>();
                for (int i = 0; i < shows.size(); i++) {
                    Movie movie = shows.get(i).getMovie();
                    if (!ids.contains(movie.getMovieId())) {
                        ids.add(movie.getMovieId());
                        movies.add(movie);
                    }
                }
                fillingShows = true;
                cmbMovies.setModel(new DefaultComboBoxModel<>(movies.toArray(new Movie[0])));
                fillingShows = false;
                if (movies.isEmpty()) {
                    cmbShows.setModel(new DefaultComboBoxModel<>());
                    seatMap.clear();
                } else {
                    fillShows();
                }
            }
        }.execute();
    }

    private void fillShows() {
        Movie movie = (Movie) cmbMovies.getSelectedItem();
        List<Showtime> times = new ArrayList<>();
        if (movie != null) {
            for (int i = 0; i < allShows.size(); i++) {
                Showtime show = allShows.get(i);
                if (show.getMovie().getMovieId() == movie.getMovieId()) {
                    times.add(show);
                }
            }
        }
        fillingShows = true;
        cmbShows.setModel(new DefaultComboBoxModel<>(times.toArray(new Showtime[0])));
        fillingShows = false;
        loadSeats();
    }

    private void loadSeats() {
        final Showtime show = (Showtime) cmbShows.getSelectedItem();
        if (show == null) {
            seatMap.clear();
            return;
        }
        new DbTask(this) {
            private List<Seat> seats;
            private List<Integer> taken;
            private List<Integer> held;

            @Override
            protected void work() throws Exception {
                checkActive();
                // free seats whose 5-minute hold ran out before drawing the map
                bookingDAO.releaseExpiredHolds();
                SeatDAO seatDAO = new SeatDAO();
                seats = seatDAO.findAll();
                taken = seatDAO.findTakenSeatIds(show.getShowtimeId());
                held = seatDAO.findHeldSeatIds(show.getShowtimeId());
            }

            @Override
            protected void finished() {
                seatMap.load(seats, taken, held);
            }
        }.execute();
    }

    private void sell() {
        final Showtime show = (Showtime) cmbShows.getSelectedItem();
        final List<Seat> seats = seatMap.getSelectedSeats();
        if (show == null || seats.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Choose a movie, a showtime, and at least one seat.");
            return;
        }

        // check the money first so the cashier does not fill the ticket box for nothing
        final Payment payment;
        if (rdoCash.isSelected()) {
            java.math.BigDecimal received;
            try {
                received = new java.math.BigDecimal(txtReceived.getText().trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Enter valid cash received, e.g. 2000.");
                return;
            }
            if (received.compareTo(java.math.BigDecimal.ZERO) <= 0) {
                JOptionPane.showMessageDialog(this, "Cash received must be greater than 0.");
                return;
            }
            payment = new CashPayment(java.math.BigDecimal.ZERO, received);
        } else {
            payment = new CardPayment(java.math.BigDecimal.ZERO, null, true);
        }

        final List<TicketType> types = TicketTypeDialog.ask(this, seats, show.getMovie().is18Plus());
        if (types == null) {
            return;
        }

        new DbTask(this, btnSell, "Cannot sell") {
            private Booking booking;
            private Booking fresh;

            @Override
            protected void work() throws Exception {
                checkActive();
                booking = bookingService.sellAtCounter(cashier, show, seats, types, payment);
                fresh = bookingDAO.findByReference(booking.getReference());
            }

            @Override
            protected void finished() {
                String msg = String.format("Sold! Reference %s%nTotal: Rs. %.2f",
                        booking.getReference(), booking.getTotalAmount());
                if (payment instanceof CashPayment) {
                    java.math.BigDecimal change = ((CashPayment) payment).getChangeGiven();
                    msg += String.format("%nChange: Rs. %.2f", change);
                }
                JOptionPane.showMessageDialog(CashierDashboard.this, msg, "Sale complete",
                        JOptionPane.INFORMATION_MESSAGE);
                txtReceived.setText("");
                printAll(fresh);
                loadSeats();
            }

            @Override
            protected void failed(Throwable cause) {
                super.failed(cause);
                // keep the chosen seats when only the payment was wrong
                if (!(cause instanceof PaymentException)) {
                    loadSeats();
                }
            }
        }.execute();
    }

    private JPanel buildIssueTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT));
        north.add(new JLabel("Booking reference:"));
        north.add(txtReference);
        JButton btnFind = Theme.button("Find", Theme.BLUE);
        north.add(btnFind);
        panel.add(north, BorderLayout.NORTH);

        txtBooking.setEditable(false);
        txtBooking.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        panel.add(new JScrollPane(txtBooking), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPrint.setEnabled(false);
        south.add(btnPrint);
        panel.add(south, BorderLayout.SOUTH);

        ActionListener searchAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                findBooking();
            }
        };
        btnFind.addActionListener(searchAction);
        txtReference.addActionListener(searchAction);

        btnPrint.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (foundBooking == null) {
                    JOptionPane.showMessageDialog(CashierDashboard.this, "Find a booking first.");
                } else {
                    printAll(foundBooking);
                    findBooking();
                }
            }
        });

        return panel;
    }

    private void findBooking() {
        final String ref = txtReference.getText().trim();
        if (ref.isEmpty()) {
            foundBooking = null;
            txtBooking.setText("");
            btnPrint.setEnabled(false);
            JOptionPane.showMessageDialog(this, "Type a booking reference first.");
            return;
        }
        new DbTask(this) {
            private Booking found;

            @Override
            protected void work() throws Exception {
                checkActive();
                found = bookingDAO.findByReference(ref);
            }

            @Override
            protected void finished() {
                foundBooking = found;
                if (foundBooking == null) {
                    txtBooking.setText("No booking found for " + ref.toUpperCase());
                    btnPrint.setEnabled(false);
                    return;
                }
                btnPrint.setEnabled(foundBooking.getStatus() == BookingStatus.CONFIRMED);

                StringBuilder sb = new StringBuilder();
                sb.append(foundBooking.getReference()).append("   ").append(foundBooking.getStatus()).append("\n");
                sb.append(foundBooking.getShowtime().getMovie().getTitle()).append("   ")
                  .append(foundBooking.getShowtime()).append("\n\n");

                List<Ticket> tickets = foundBooking.getTickets();
                for (int i = 0; i < tickets.size(); i++) {
                    Ticket t = tickets.get(i);
                    String printedText = t.isPrinted() ? "printed" : "NOT printed";
                    String idCheck = t.needsIdCheck() ? "   [check ID]" : "";
                    sb.append(String.format("%-4s %-5s Rs. %8.2f   %s%s%n",
                            t.getSeat().getLabel(), t.getType(), t.getPrice(), printedText, idCheck));
                }

                if (foundBooking.getStatus() != BookingStatus.CONFIRMED) {
                    sb.append("\nThis booking is not paid, so tickets cannot be printed.");
                }
                txtBooking.setText(sb.toString());
            }
        }.execute();
    }

    private void printAll(final Booking booking) {
        if (booking == null) {
            return;
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            JOptionPane.showMessageDialog(this, "This booking is not paid, so tickets cannot be printed.",
                    "Cannot print", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new DbTask(this, btnPrint, "Cannot print") {
            private final StringBuilder out = new StringBuilder();
            private int printedCount = 0;

            @Override
            protected void work() throws Exception {
                checkActive();
                List<Ticket> tickets = booking.getTickets();
                for (int i = 0; i < tickets.size(); i++) {
                    Ticket t = tickets.get(i);
                    if (t.isPrinted()) {
                        continue;
                    }
                    bookingDAO.markTicketPrinted(t.getTicketId(), cashier.getCashierId());
                    cashier.printTicket(t);
                    out.append(t.print()).append("\n\n");
                    printedCount++;
                }
            }

            @Override
            protected void finished() {
                if (printedCount == 0) {
                    JOptionPane.showMessageDialog(CashierDashboard.this,
                            "All tickets for this booking were already printed.");
                    return;
                }
                JTextArea area = new JTextArea(out.toString(), 18, 30);
                area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
                area.setEditable(false);
                JOptionPane.showMessageDialog(CashierDashboard.this, new JScrollPane(area),
                        printedCount + " ticket(s) printed", JOptionPane.PLAIN_MESSAGE);
            }
        }.execute();
    }
}
