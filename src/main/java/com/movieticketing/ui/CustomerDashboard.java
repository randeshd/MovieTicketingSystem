package com.movieticketing.ui;

import com.movieticketing.dao.BookingDAO;
import com.movieticketing.dao.MovieDAO;
import com.movieticketing.dao.SeatDAO;
import com.movieticketing.dao.ShowtimeDAO;
import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.model.Booking;
import com.movieticketing.model.BookingStatus;
import com.movieticketing.model.Customer;
import com.movieticketing.model.Movie;
import com.movieticketing.model.MovieStatus;
import com.movieticketing.model.Seat;
import com.movieticketing.model.Showtime;
import com.movieticketing.model.TicketType;
import com.movieticketing.service.BookingService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.border.TitledBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;

public class CustomerDashboard extends JFrame {

    private final Customer customer;
    private final BookingService bookingService = new BookingService();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final UserDAO userDAO = new UserDAO();

    private final DefaultListModel<Movie> movieModel = new DefaultListModel<>();
    private final JList<Movie> lstMovies = new JList<>(movieModel);
    private final JComboBox<String> cmbFilter = new JComboBox<>(new String[]{"Now showing", "Upcoming"});
    private final TitledBorder movieBorder = BorderFactory.createTitledBorder("Now showing");
    private final JLabel lblDetails = new JLabel("Select a movie to see its details.");
    private final JLabel lblPoster = new JLabel("No poster", JLabel.CENTER);
    private final JLabel lblDescription = new JLabel();
    private final JButton btnMore = Theme.button("More details", Theme.VIOLET);
    private final JLabel lblToday = new JLabel(Showtime.todayLabel());
    private final JComboBox<LocalDate> cmbDates = new JComboBox<>();
    private final JComboBox<Showtime> cmbShowtimes = new JComboBox<>();
    private final JLabel lblShowHint = new JLabel("Pick a date, then a showtime.");
    private List<Showtime> movieShows = new ArrayList<>();
    private boolean fillingShows = false;
    private final SeatMapPanel seatMap = new SeatMapPanel();
    private final JLabel lblSelected = new JLabel("No seats chosen");
    private final JButton btnContinue = Theme.button("Continue to payment", Theme.GREEN);

    private final DefaultTableModel bookingModel = new DefaultTableModel(
            new String[]{"Reference", "Movie", "Show", "Seats", "Total (Rs.)", "Status"}, 0);
    private final JTable tblBookings = new JTable(bookingModel) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private List<Booking> myBookings = new ArrayList<>();

    public CustomerDashboard(Customer customer) {
        super("ABC Cinema - " + customer.getName());
        this.customer = customer;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JButton btnLogout = Theme.glassButton("Logout");
        JButton btnPassword = Theme.glassButton("Change password");
        final JPanel header = Theme.header("Welcome, " + customer.getName(), "Choose a movie, a date, then a showtime",
                new Color(0x4C1D95), Theme.PINK, btnPassword, btnLogout);
        add(header, BorderLayout.NORTH);

        lstMovies.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lstMovies.setCellRenderer(new MovieCell());
        lstMovies.setFixedCellHeight(92);

        JPanel left = new JPanel(new BorderLayout(5, 5));
        left.setPreferredSize(new Dimension(380, 0));
        left.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 0), movieBorder));

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filterRow.add(new JLabel("Show:"));
        filterRow.add(cmbFilter);
        left.add(filterRow, BorderLayout.NORTH);
        left.add(new JScrollPane(lstMovies), BorderLayout.CENTER);

        lblDescription.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblDescription.setForeground(Theme.SLATE);
        lblDescription.setVerticalAlignment(JLabel.TOP);
        btnMore.setEnabled(false);

        lblPoster.setPreferredSize(new Dimension(96, 144));
        lblPoster.setBorder(BorderFactory.createLineBorder(Theme.LINE));

        JPanel details = new JPanel(new BorderLayout(8, 0));
        details.add(lblPoster, BorderLayout.WEST);
        JPanel info = new JPanel(new GridLayout(0, 1, 2, 2));
        info.add(lblDetails);
        info.add(lblDescription);
        JPanel moreRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        moreRow.add(btnMore);
        info.add(moreRow);
        details.add(info, BorderLayout.CENTER);

        lblToday.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblToday.setForeground(Theme.DEEP);
        lblShowHint.setForeground(Theme.SLATE);
        DateBox.style(cmbDates);
        cmbShowtimes.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean selected, boolean focus) {
                String text = "";
                if (value instanceof Showtime) {
                    text = ((Showtime) value).getTimeLabel();
                }
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });

        JLabel lblDate = new JLabel("1. Show date");
        lblDate.setFont(new Font("SansSerif", Font.BOLD, 13));
        JLabel lblTime = new JLabel("2. Showtime");
        lblTime.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel showRow = new JPanel(new GridLayout(0, 1, 2, 3));
        showRow.add(lblToday);
        showRow.add(lblDate);
        showRow.add(cmbDates);
        showRow.add(lblTime);
        showRow.add(cmbShowtimes);
        showRow.add(lblShowHint);

        JPanel leftBottom = new JPanel(new BorderLayout(4, 6));
        leftBottom.add(details, BorderLayout.CENTER);
        leftBottom.add(showRow, BorderLayout.SOUTH);
        left.add(leftBottom, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));
        lblSelected.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblSelected.setForeground(Theme.VIOLET);
        bottom.add(lblSelected);
        bottom.add(btnContinue);

        JPanel bookPanel = new JPanel(new BorderLayout(10, 10));
        bookPanel.add(left, BorderLayout.WEST);
        bookPanel.add(seatMap, BorderLayout.CENTER);
        bookPanel.add(bottom, BorderLayout.SOUTH);

        tblBookings.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(tblBookings);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Book seats", bookPanel);
        tabs.addTab("My bookings", buildBookingsTab());
        tabs.addTab("Profile", new ProfilePanel(customer, new Runnable() {
            @Override
            public void run() {
                setTitle("ABC Cinema - " + customer.getName());
                Theme.setHeaderTitle(header, "Welcome, " + customer.getName());
            }
        }));
        add(tabs, BorderLayout.CENTER);

        lstMovies.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    movieChosen();
                }
            }
        });

        cmbDates.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!fillingShows) {
                    fillTimes();
                }
            }
        });

        cmbShowtimes.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!fillingShows) {
                    loadSeats();
                }
            }
        });

        cmbFilter.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadMovies();
            }
        });

        btnMore.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openDetails();
            }
        });

        seatMap.setOnChange(new Runnable() {
            @Override
            public void run() {
                updateSelection();
            }
        });

        btnContinue.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                book();
            }
        });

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
                new ChangePasswordDialog(CustomerDashboard.this, customer).setVisible(true);
            }
        });

        loadMovies();
        setSize(1000, 680);
        setLocationRelativeTo(null);
    }

    private void checkActive() throws AuthenticationException, SQLException {
        if (!userDAO.isActive(customer.getUserId())) {
            throw new AuthenticationException("Your account was deactivated. Please log in again.");
        }
    }

    private void loadMovies() {
        final boolean upcoming = cmbFilter.getSelectedIndex() == 1;
        movieBorder.setTitle(upcoming ? "Upcoming movies" : "Now showing");
        lblToday.setText(Showtime.todayLabel());
        new DbTask(this) {
            private List<Movie> list;

            @Override
            protected void work() throws Exception {
                checkActive();
                if (upcoming) {
                    list = new MovieDAO().findComingSoon();
                } else {
                    list = new MovieDAO().findNowShowing();
                }
            }

            @Override
            protected void finished() {
                movieModel.clear();
                for (int i = 0; i < list.size(); i++) {
                    movieModel.addElement(list.get(i));
                }
                btnMore.setEnabled(false);
                btnContinue.setEnabled(false);
                if (list.isEmpty()) {
                    lblDetails.setText(upcoming ? "No upcoming movies announced yet."
                            : "No movies are showing right now.");
                    lblDescription.setText(Theme.htmlWrap("New shows are added by the manager. Check back soon!", 240));
                    lblPoster.setIcon(null);
                    lblPoster.setText("No poster");
                    movieShows = new ArrayList<>();
                    fillingShows = true;
                    cmbDates.setModel(new DefaultComboBoxModel<>());
                    cmbShowtimes.setModel(new DefaultComboBoxModel<>());
                    fillingShows = false;
                    lblShowHint.setText("No shows to pick.");
                    seatMap.clear();
                    updateSelection();
                } else {
                    lstMovies.setSelectedIndex(0);
                }
            }
        }.execute();
    }

    private void movieChosen() {
        Movie m = lstMovies.getSelectedValue();
        if (m == null) {
            return;
        }
        String ageText = m.is18Plus() ? " | <b style='color:#E11D48'>18+</b>" : "";
        lblDetails.setText("<html><span style='color:#7C3AED'><b>" + m.getGenre() + "</b></span> | "
                + m.getFormattedDuration() + ageText
                + "<br><b style='color:#EA580C'>" + m.getReleaseText() + "</b>"
                + "<br>Full ticket: <b>Rs. " + String.format("%.2f", m.getBasePrice()) + "</b></html>");
        lblDescription.setText(Theme.htmlWrap(m.getDescription(), 240));
        btnMore.setEnabled(true);

        ImageIcon icon = Theme.posterIcon(m.getPosterPath(), 96, 144);
        if (icon != null) {
            lblPoster.setIcon(icon);
            lblPoster.setText(null);
        } else {
            lblPoster.setIcon(null);
            lblPoster.setText("No poster");
        }

        new DbTask(this) {
            private List<Showtime> shows;

            @Override
            protected void work() throws Exception {
                checkActive();
                shows = new ShowtimeDAO().findBookableByMovie(m.getMovieId());
            }

            @Override
            protected void finished() {
                fillDates(shows);
            }
        }.execute();
    }

    private void fillDates(List<Showtime> shows) {
        movieShows = shows;
        List<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i < shows.size(); i++) {
            LocalDate day = shows.get(i).getShowDate();
            if (!dates.contains(day)) {
                dates.add(day);
            }
        }
        fillingShows = true;
        cmbDates.setModel(new DefaultComboBoxModel<>(dates.toArray(new LocalDate[0])));
        fillingShows = false;
        if (dates.isEmpty()) {
            cmbShowtimes.setModel(new DefaultComboBoxModel<>());
            lblShowHint.setText("No shows in the next 2 weeks.");
            btnContinue.setEnabled(false);
            seatMap.clear();
            updateSelection();
        } else {
            fillTimes();
        }
    }

    private void fillTimes() {
        LocalDate day = (LocalDate) cmbDates.getSelectedItem();
        List<Showtime> times = new ArrayList<>();
        if (day != null) {
            for (int i = 0; i < movieShows.size(); i++) {
                if (day.equals(movieShows.get(i).getShowDate())) {
                    times.add(movieShows.get(i));
                }
            }
        }
        fillingShows = true;
        cmbShowtimes.setModel(new DefaultComboBoxModel<>(times.toArray(new Showtime[0])));
        fillingShows = false;

        Movie m = lstMovies.getSelectedValue();
        boolean preorder = m != null && m.getStatus() == MovieStatus.COMING_SOON;
        if (times.isEmpty()) {
            lblShowHint.setText("No showtime on this date.");
            btnContinue.setEnabled(false);
            seatMap.clear();
            updateSelection();
        } else {
            String note = preorder ? "Pre-order. " : "";
            lblShowHint.setText(note + times.size() + " showtime(s) on this date.");
            btnContinue.setEnabled(true);
            loadSeats();
        }
    }

    private void openDetails() {
        Movie m = lstMovies.getSelectedValue();
        if (m == null) {
            return;
        }
        new MovieDetailsDialog(this, m).setVisible(true);
    }

    private void loadSeats() {
        final Showtime show = (Showtime) cmbShowtimes.getSelectedItem();
        if (show == null) {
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
                updateSelection();
            }
        }.execute();
    }

    private void updateSelection() {
        List<Seat> chosen = seatMap.getSelectedSeats();
        if (chosen.isEmpty()) {
            lblSelected.setText("No seats chosen");
        } else {
            lblSelected.setText("Seats: " + chosen);
        }
    }

    private void book() {
        final Showtime show = (Showtime) cmbShowtimes.getSelectedItem();
        final List<Seat> seats = seatMap.getSelectedSeats();
        if (show == null || seats.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Choose a movie, a date, a showtime, and at least one seat.");
            return;
        }

        final List<TicketType> types = TicketTypeDialog.ask(this, seats, show.getMovie().is18Plus());
        if (types == null) {
            return;
        }

        new DbTask(this, btnContinue, "Cannot book") {
            private Booking booking;

            @Override
            protected void work() throws Exception {
                checkActive();
                booking = bookingService.holdOnline(customer, show, seats, types);
            }

            @Override
            protected void finished() {
                PaymentDialog dialog = new PaymentDialog(CustomerDashboard.this, booking, bookingService);
                dialog.setVisible(true);
                if (dialog.isPaid()) {
                    JOptionPane.showMessageDialog(CustomerDashboard.this,
                            "Booked! Your reference is " + booking.getReference()
                            + "\nShow this reference at the counter to collect tickets.",
                            "Booking confirmed", JOptionPane.INFORMATION_MESSAGE);
                    loadBookings();
                }
                loadSeats();
            }

            @Override
            protected void failed(Throwable cause) {
                super.failed(cause);
                loadSeats();
            }
        }.execute();
    }

    private JPanel buildBookingsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRefresh = Theme.button("Refresh", Theme.BLUE);
        north.add(btnRefresh);
        panel.add(north, BorderLayout.NORTH);

        panel.add(new JScrollPane(tblBookings), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnCancel = Theme.button("Cancel selected hold", Theme.RED);
        south.add(btnCancel);
        panel.add(south, BorderLayout.SOUTH);

        btnRefresh.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadBookings();
            }
        });

        btnCancel.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cancelSelectedHold();
            }
        });

        loadBookings();
        return panel;
    }

    private void loadBookings() {
        new DbTask(this) {
            private List<Booking> list;

            @Override
            protected void work() throws Exception {
                checkActive();
                bookingDAO.releaseExpiredHolds();
                list = bookingDAO.findByCustomer(customer.getCustomerId());
            }

            @Override
            protected void finished() {
                myBookings = list;
                bookingModel.setRowCount(0);
                for (int i = 0; i < myBookings.size(); i++) {
                    Booking b = myBookings.get(i);
                    bookingModel.addRow(new Object[]{
                        b.getReference(),
                        b.getShowtime().getMovie().getTitle(),
                        b.getShowtime().toString(),
                        b.getTicketSeatLabels(),
                        String.format("%.2f", b.getTotalAmount()),
                        b.getStatus()
                    });
                }
            }
        }.execute();
    }

    private void cancelSelectedHold() {
        int row = tblBookings.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a booking in the table first.");
            return;
        }
        Booking b = myBookings.get(row);
        if (b.getStatus() != BookingStatus.HELD) {
            JOptionPane.showMessageDialog(this, "Only unpaid holds can be cancelled.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel hold " + b.getReference() + "? The seats will be freed.",
                "Cancel hold", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        final Booking hold = b;
        new DbTask(this) {
            @Override
            protected void work() throws Exception {
                checkActive();
                bookingService.cancelOnline(hold);
            }

            @Override
            protected void finished() {
                loadBookings();
                loadSeats();
            }
        }.execute();
    }

    private static class MovieCell extends JPanel implements ListCellRenderer<Movie> {
        private final JLabel lblPoster = new JLabel();
        private final JLabel lblTitle = new JLabel();
        private final JLabel lblSub = new JLabel();

        MovieCell() {
            super(new BorderLayout(8, 0));
            lblPoster.setPreferredSize(new Dimension(44, 66));
            lblPoster.setHorizontalAlignment(JLabel.CENTER);
            add(lblPoster, BorderLayout.WEST);

            JPanel text = new JPanel(new GridLayout(2, 1));
            text.setOpaque(false);
            lblTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
            lblSub.setForeground(Theme.SLATE);
            text.add(lblTitle);
            text.add(lblSub);
            add(text, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Movie> list, Movie m, int index,
                                                      boolean selected, boolean focus) {
            Color stripe = Theme.accent(index);
            lblTitle.setText(m.getTitle());
            lblTitle.setForeground(selected ? stripe : Theme.DEEP);
            String age = m.is18Plus() ? " | <b style='color:#E11D48'>18+</b>" : "";
            String sub = m.getGenre() + " | " + m.getFormattedDuration() + age;
            sub += "<br><span style='color:#EA580C'>" + m.getReleaseText() + "</span>";
            lblSub.setText("<html>" + sub + "</html>");
            lblPoster.setIcon(Theme.posterIcon(m.getPosterPath(), 44, 66));

            setBackground(selected ? Theme.SOFT : Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 6, 0, 0, stripe),
                            BorderFactory.createEmptyBorder(5, 10, 5, 6))));
            return this;
        }
    }
}
