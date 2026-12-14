package com.movieticketing.ui;

import com.movieticketing.dao.MovieDAO;
import com.movieticketing.dao.ReportDAO;
import com.movieticketing.dao.SettingDAO;
import com.movieticketing.dao.ShowtimeDAO;
import com.movieticketing.dao.UserDAO;
import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Cashier;
import com.movieticketing.model.CastMember;
import com.movieticketing.model.Manager;
import com.movieticketing.model.Movie;
import com.movieticketing.model.MovieStatus;
import com.movieticketing.model.Role;
import com.movieticketing.model.SalesReport;
import com.movieticketing.model.Setting;
import com.movieticketing.model.Showtime;
import com.movieticketing.model.User;
import com.movieticketing.util.PdfReport;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

public class ManagerDashboard extends JFrame {

    private final Manager manager;
    private final MovieDAO movieDAO = new MovieDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final UserDAO userDAO = new UserDAO();
    private final SettingDAO settingDAO = new SettingDAO();
    private final ReportDAO reportDAO = new ReportDAO();

    public ManagerDashboard(Manager manager) {
        super("ABC Cinema - Manager: " + manager.getName());
        this.manager = manager;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JButton btnLogout = Theme.glassButton("Logout");
        JButton btnPassword = Theme.glassButton("Change password");
        final JPanel header = Theme.header("Manager: " + manager.getName(), "Manage movies, showtimes, staff, and reports",
                new Color(0xC2410C), Theme.PINK, btnPassword, btnLogout);
        add(header, BorderLayout.NORTH);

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
                new ChangePasswordDialog(ManagerDashboard.this, manager).setVisible(true);
            }
        });

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Movies", new MoviesTab());
        tabs.addTab("Showtimes", new ShowtimesTab());
        tabs.addTab("Staff", new StaffTab());
        tabs.addTab("Reports", buildReportsTab());
        tabs.addTab("Settings", buildSettingsTab());
        tabs.addTab("Profile", new ProfilePanel(manager, new Runnable() {
            @Override
            public void run() {
                setTitle("ABC Cinema - Manager: " + manager.getName());
                Theme.setHeaderTitle(header, "Manager: " + manager.getName());
            }
        }));
        add(tabs, BorderLayout.CENTER);

        setSize(1100, 700);
        setLocationRelativeTo(null);
    }

    private JTable createReadOnlyTable(DefaultTableModel model) {
        JTable table = new JTable(model) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        return table;
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void showError(Exception ex) {
        if (ex instanceof ValidationException) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Check details", JOptionPane.WARNING_MESSAGE);
        } else {
            System.err.println("ManagerDashboard error: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "A database error occurred. Please try again.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private LocalDate parseDate(String text) throws ValidationException {
        String value = text.trim();
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ignored) {
            // try a written date such as 20 Nov 2026 or Fri, 20 Nov 2026
        }
        try {
            if (value.indexOf(',') >= 0) {
                return LocalDate.parse(value, java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy", java.util.Locale.ENGLISH));
            }
            return LocalDate.parse(value, java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH));
        } catch (DateTimeParseException e) {
            throw new ValidationException("Type the date as YYYY-MM-DD, for example 2026-11-20.");
        }
    }

    private void checkRange(LocalDate from, LocalDate to) throws ValidationException {
        if (from.isAfter(to)) {
            throw new ValidationException("From must be before To (or the same day).");
        }
    }

    private void checkActive() throws AuthenticationException, SQLException {
        if (!userDAO.isActive(manager.getUserId())) {
            throw new AuthenticationException("Your account was deactivated. Please log in again.");
        }
    }

    private class MoviesTab extends JPanel {
        private final DefaultTableModel model = new DefaultTableModel(
                new String[]{"ID", "Title", "Genre", "Mins", "18+", "Price", "Status", "Release"}, 0);
        private final JTable table = createReadOnlyTable(model);
        private List<Movie> movies = new ArrayList<>();

        private final JTextField txtTitle = new JTextField(18);
        private final JTextField txtGenre = new JTextField(18);
        private final JTextField txtMinutes = new JTextField(6);
        private final JTextField txtPrice = new JTextField(8);
        private final JCheckBox chk18 = new JCheckBox("18+ only");
        private final JComboBox<MovieStatus> cmbStatus = new JComboBox<>(MovieStatus.values());
        private final JTextField txtRelease = new JTextField(12);
        private final JTextField txtDirector = new JTextField(18);
        private final JTextField txtImdb = new JTextField(6);
        private final JTextField txtTrailer = new JTextField(18);
        private final JTextArea txtDescription = new JTextArea(3, 18);
        private final JTextArea txtCast = new JTextArea(4, 18);
        private final JTextField txtPoster = new JTextField(12);
        private final JLabel lblPoster = new JLabel("No poster", JLabel.CENTER);

        MoviesTab() {
            super(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            add(new JScrollPane(table), BorderLayout.CENTER);

            int[] widths = {36, 150, 90, 50, 45, 75, 130, 90};
            for (int i = 0; i < widths.length; i++) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }

            txtDescription.setLineWrap(true);
            txtCast.setLineWrap(true);
            JPanel castBox = new JPanel(new BorderLayout(0, 2));
            castBox.add(new JScrollPane(txtCast), BorderLayout.CENTER);
            JLabel castHint = new JLabel("One person per line: Name - Role");
            castHint.setForeground(Theme.SLATE);
            castBox.add(castHint, BorderLayout.SOUTH);
            JPanel formPanel = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(4, 4, 4, 4);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.fill = GridBagConstraints.HORIZONTAL;

            addFormRow(formPanel, gbc, 0, "Title", txtTitle);
            addFormRow(formPanel, gbc, 1, "Genre", txtGenre);
            addFormRow(formPanel, gbc, 2, "Minutes", txtMinutes);
            addFormRow(formPanel, gbc, 3, "Full price (Rs.)", txtPrice);
            addFormRow(formPanel, gbc, 4, "", chk18);
            addFormRow(formPanel, gbc, 5, "Status", cmbStatus);
            addFormRow(formPanel, gbc, 6, "Release date", txtRelease);
            addFormRow(formPanel, gbc, 7, "Director", txtDirector);
            addFormRow(formPanel, gbc, 8, "IMDb (0-10)", txtImdb);
            addFormRow(formPanel, gbc, 9, "Trailer URL", txtTrailer);
            addFormRow(formPanel, gbc, 10, "Description", new JScrollPane(txtDescription));
            addFormRow(formPanel, gbc, 11, "Cast", castBox);

            txtPoster.setEditable(false);
            JButton btnBrowse = Theme.button("Browse...", Theme.BLUE);
            JPanel posterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            posterRow.add(txtPoster);
            posterRow.add(btnBrowse);
            addFormRow(formPanel, gbc, 12, "Poster", posterRow);

            lblPoster.setPreferredSize(new Dimension(110, 160));
            lblPoster.setBorder(BorderFactory.createLineBorder(Theme.LINE));
            addFormRow(formPanel, gbc, 13, "", lblPoster);

            JPanel right = new JPanel(new BorderLayout());
            right.setBorder(BorderFactory.createTitledBorder("Movie details"));
            JScrollPane formScroll = new JScrollPane(formPanel);
            formScroll.setBorder(null);
            right.add(formScroll, BorderLayout.CENTER);

            JPanel buttons = new JPanel(new FlowLayout());
            JButton btnAdd = Theme.button("Add new", Theme.GREEN);
            JButton btnUpdate = Theme.button("Update", Theme.ORANGE);
            JButton btnDelete = Theme.button("Delete", Theme.RED);
            JButton btnClear = Theme.button("Clear", Theme.SLATE);
            buttons.add(btnAdd);
            buttons.add(btnUpdate);
            buttons.add(btnDelete);
            buttons.add(btnClear);
            right.add(buttons, BorderLayout.SOUTH);
            add(right, BorderLayout.EAST);

            table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
                @Override
                public void valueChanged(ListSelectionEvent e) {
                    if (!e.getValueIsAdjusting()) {
                        fillForm();
                    }
                }
            });

            btnAdd.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    saveMovie(true);
                }
            });

            btnUpdate.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    saveMovie(false);
                }
            });

            btnDelete.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    deleteMovie();
                }
            });

            btnClear.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    table.clearSelection();
                    clearForm();
                }
            });

            btnBrowse.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    browsePoster();
                }
            });

            load();
        }

        void load() {
            new DbTask(ManagerDashboard.this) {
                private List<Movie> list;

                @Override
                protected void work() throws Exception {
                    checkActive();
                    list = movieDAO.findAll();
                }

                @Override
                protected void finished() {
                    movies = list;
                    model.setRowCount(0);
                    for (int i = 0; i < movies.size(); i++) {
                        Movie m = movies.get(i);
                        model.addRow(new Object[]{
                            m.getMovieId(),
                            m.getTitle(),
                            m.getGenre(),
                            m.getDurationMin(),
                            m.is18Plus() ? "Yes" : "",
                            String.format("%.2f", m.getBasePrice()),
                            m.getStatus(),
                            m.getReleaseDate() == null ? "" : m.getReleaseDate().toString()
                        });
                    }
                }
            }.execute();
        }

        private void fillForm() {
            int row = table.getSelectedRow();
            if (row < 0) {
                return;
            }
            Movie m = movies.get(row);
            txtTitle.setText(m.getTitle());
            txtGenre.setText(m.getGenre());
            txtMinutes.setText(String.valueOf(m.getDurationMin()));
            txtPrice.setText(m.getBasePrice().toPlainString());
            chk18.setSelected(m.is18Plus());
            cmbStatus.setSelectedItem(m.getStatus());
            txtRelease.setText(m.getReleaseDate() == null ? "" : m.getReleaseDate().toString());
            txtDirector.setText(m.getDirector() == null ? "" : m.getDirector());
            txtImdb.setText(m.getImdbRating() == null ? "" : m.getImdbText());
            txtTrailer.setText(m.getTrailerUrl() == null ? "" : m.getTrailerUrl());
            txtDescription.setText(m.getDescription() == null ? "" : m.getDescription());
            txtCast.setText(m.getCastText());
            txtPoster.setText(m.getPosterPath() == null ? "" : m.getPosterPath());
            showPosterPreview();
        }

        private void clearForm() {
            txtTitle.setText("");
            txtGenre.setText("");
            txtMinutes.setText("");
            txtPrice.setText("");
            txtRelease.setText("");
            txtDirector.setText("");
            txtImdb.setText("");
            txtTrailer.setText("");
            txtDescription.setText("");
            txtCast.setText("");
            txtPoster.setText("");
            chk18.setSelected(false);
            cmbStatus.setSelectedItem(MovieStatus.COMING_SOON);
            showPosterPreview();
        }

        private void browsePoster() {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter(
                    "Images (jpg, png, gif, bmp)", "jpg", "jpeg", "png", "gif", "bmp"));
            if (chooser.showOpenDialog(ManagerDashboard.this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File file = chooser.getSelectedFile();
            try {
                BufferedImage img = ImageIO.read(file);
                if (img == null) {
                    JOptionPane.showMessageDialog(ManagerDashboard.this,
                            "That file is not a readable image. Use jpg, png, gif, or bmp.",
                            "Invalid poster", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                // copy into the project posters folder so the path keeps working later
                File dir = new File("resources/posters");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                String name = System.currentTimeMillis() + "_" + file.getName();
                Files.copy(file.toPath(), new File(dir, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
                txtPoster.setText("resources/posters/" + name);
                showPosterPreview();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(ManagerDashboard.this,
                        "Could not copy the poster: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void showPosterPreview() {
            ImageIcon icon = Theme.posterIcon(txtPoster.getText(), 110, 160);
            if (icon != null) {
                lblPoster.setIcon(icon);
                lblPoster.setText(null);
            } else {
                lblPoster.setIcon(null);
                lblPoster.setText("No poster");
            }
        }

        private void saveMovie(boolean isNew) {
            int row = table.getSelectedRow();
            if (!isNew && row < 0) {
                JOptionPane.showMessageDialog(ManagerDashboard.this, "Select a movie in the table first.");
                return;
            }

            try {
                String title = txtTitle.getText().trim();
                String genre = txtGenre.getText().trim();
                if (title.isEmpty()) {
                    throw new ValidationException("Title is required.");
                }
                if (genre.isEmpty()) {
                    throw new ValidationException("Genre is required.");
                }

                int mins;
                java.math.BigDecimal price;
                try {
                    mins = Integer.parseInt(txtMinutes.getText().trim());
                    price = new java.math.BigDecimal(txtPrice.getText().trim());
                } catch (NumberFormatException e) {
                    throw new ValidationException("Minutes and price must be valid numbers.");
                }

                if (mins < 1 || mins > 600) {
                    throw new ValidationException("Duration must be between 1 and 600 minutes.");
                }
                if (price.compareTo(java.math.BigDecimal.ZERO) <= 0) {
                    throw new ValidationException("Price must be greater than 0.");
                }

                Movie m = isNew ? new Movie() : movies.get(row);
                m.setTitle(title);
                m.setGenre(genre);
                m.setDurationMin(mins);
                m.setBasePrice(price);
                m.set18Plus(chk18.isSelected());
                m.setStatus((MovieStatus) cmbStatus.getSelectedItem());
                String release = txtRelease.getText().trim();
                if (release.isEmpty()) {
                    throw new ValidationException("Type a release date, for example 2026-11-20.");
                }
                m.setReleaseDate(parseDate(release));
                String director = txtDirector.getText().trim();
                if (director.isEmpty()) {
                    throw new ValidationException("Director is required.");
                }
                m.setDirector(director);

                String imdbText = txtImdb.getText().trim();
                if (imdbText.isEmpty()) {
                    throw new ValidationException("IMDb rating is required (0 to 10).");
                }
                java.math.BigDecimal imdb;
                try {
                    imdb = new java.math.BigDecimal(imdbText);
                } catch (NumberFormatException e) {
                    throw new ValidationException("IMDb rating must be a number from 0 to 10.");
                }
                if (imdb.compareTo(java.math.BigDecimal.ZERO) < 0 || imdb.compareTo(new java.math.BigDecimal("10")) > 0) {
                    throw new ValidationException("IMDb rating must be between 0 and 10.");
                }
                m.setImdbRating(imdb);
                m.setCast(readCast(txtCast.getText()));

                String trailer = txtTrailer.getText().trim();
                String desc = txtDescription.getText().trim();
                m.setTrailerUrl(trailer.isEmpty() ? null : trailer);
                m.setDescription(desc.isEmpty() ? null : desc);
                m.setPosterPath(txtPoster.getText().trim());

                final Movie movie = m;
                new DbTask(ManagerDashboard.this) {
                    @Override
                    protected void work() throws Exception {
                        checkActive();
                        if (isNew) {
                            movieDAO.add(movie, manager.getManagerId());
                        } else {
                            movieDAO.update(movie);
                        }
                    }

                    @Override
                    protected void finished() {
                        JOptionPane.showMessageDialog(ManagerDashboard.this,
                                isNew ? "Movie added." : "Movie updated.");
                        load();
                        clearForm();
                    }
                }.execute();
            } catch (ValidationException ex) {
                showError(ex);
            }
        }

        private void deleteMovie() {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(ManagerDashboard.this, "Select a movie in the table first.");
                return;
            }
            final Movie m = movies.get(row);
            int choice = JOptionPane.showConfirmDialog(ManagerDashboard.this,
                    "Delete \"" + m.getTitle() + "\"? This cannot be undone.",
                    "Delete movie", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
            new DbTask(ManagerDashboard.this) {
                @Override
                protected void work() throws Exception {
                    checkActive();
                    int shows = movieDAO.countShowtimes(m.getMovieId());
                    if (shows > 0) {
                        throw new ValidationException("This movie still has " + shows
                                + " showtime(s). Delete those shows first, or set its status to ARCHIVED.");
                    }
                    movieDAO.delete(m.getMovieId());
                }

                @Override
                protected void finished() {
                    JOptionPane.showMessageDialog(ManagerDashboard.this, "Movie deleted.");
                    load();
                    clearForm();
                }
            }.execute();
        }

        private List<CastMember> readCast(String text) throws ValidationException {
            List<CastMember> list = new ArrayList<>();
            if (text == null || text.trim().isEmpty()) {
                throw new ValidationException("Add at least one cast member, as: Actor name - Role");
            }
            String[] lines = text.split("\\n");
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.isEmpty()) {
                    continue;
                }
                int dash = line.indexOf(" - ");
                if (dash < 1 || dash > line.length() - 4) {
                    throw new ValidationException("Each cast line must look like: Actor name - Role");
                }
                String actor = line.substring(0, dash).trim();
                String role = line.substring(dash + 3).trim();
                if (actor.isEmpty() || role.isEmpty()) {
                    throw new ValidationException("Each cast line must look like: Actor name - Role");
                }
                list.add(new CastMember(actor, role));
            }
            if (list.isEmpty()) {
                throw new ValidationException("Add at least one cast member, as: Actor name - Role");
            }
            return list;
        }

    }

    private class ShowtimesTab extends JPanel {
        private static final String ALL_MOVIES = "All movies";
        private static final String ANY_DATE = "Any date";

        private final DefaultTableModel model = new DefaultTableModel(
                new String[]{"ID", "Movie", "Starts", "Ends", "Sold / 40 (%)"}, 0);
        private final JTable table = createReadOnlyTable(model);
        private final JComboBox<String> cmbFilterMovie = new JComboBox<>();
        private final JComboBox<String> cmbWhen = new JComboBox<>(
                new String[]{"Any time", "Today", "Upcoming", "Past"});
        private final JComboBox<String> cmbDate = new JComboBox<>();
        private final JLabel lblCount = new JLabel("0 show(s)");
        private final JComboBox<LocalDate> cmbShowDate = new JComboBox<>();
        private final JComboBox<Movie> cmbMovie = new JComboBox<>();
        private final JTextField txtTime = new JTextField("18:00", 6);

        private List<Showtime> allShows = new ArrayList<>();
        private final List<Object[]> allRows = new ArrayList<>();

        ShowtimesTab() {
            super(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

            JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
            north.add(new JLabel("Movie:"));
            north.add(cmbFilterMovie);
            north.add(new JLabel("When:"));
            north.add(cmbWhen);
            north.add(new JLabel("Date:"));
            north.add(cmbDate);
            JButton btnRefresh = Theme.button("Refresh", Theme.BLUE);
            north.add(btnRefresh);
            north.add(lblCount);
            add(north, BorderLayout.NORTH);

            add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
            south.setBorder(BorderFactory.createTitledBorder("Add a show"));
            DateBox.style(cmbShowDate);
            south.add(new JLabel("Date:"));
            south.add(cmbShowDate);
            south.add(new JLabel("Movie:"));
            south.add(cmbMovie);
            south.add(new JLabel("Start (HH:MM):"));
            south.add(txtTime);
            JButton btnAdd = Theme.button("Add show", Theme.GREEN);
            south.add(btnAdd);
            JButton btnDelete = Theme.button("Delete selected show", Theme.RED);
            south.add(btnDelete);
            add(south, BorderLayout.SOUTH);

            ActionListener filterListener = new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    applyFilter();
                }
            };
            cmbMovie.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    fillShowDates();
                }
            });

            cmbFilterMovie.addActionListener(filterListener);
            cmbWhen.addActionListener(filterListener);
            cmbDate.addActionListener(filterListener);

            btnRefresh.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    load();
                }
            });

            btnAdd.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    addShow();
                }
            });

            btnDelete.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    deleteShow();
                }
            });

            loadMovies();
            load();
        }

        private void loadMovies() {
            new DbTask(ManagerDashboard.this) {
                private List<Movie> all;
                private List<Movie> activeMovies;

                @Override
                protected void work() throws Exception {
                    checkActive();
                    all = movieDAO.findAll();
                    activeMovies = new ArrayList<>();
                    for (int i = 0; i < all.size(); i++) {
                        if (all.get(i).getStatus() != MovieStatus.ARCHIVED) {
                            activeMovies.add(all.get(i));
                        }
                    }
                }

                @Override
                protected void finished() {
                    cmbMovie.setModel(new DefaultComboBoxModel<>(activeMovies.toArray(new Movie[0])));
                    fillShowDates();
                    DefaultComboBoxModel<String> names = new DefaultComboBoxModel<>();
                    names.addElement(ALL_MOVIES);
                    for (int i = 0; i < all.size(); i++) {
                        names.addElement(all.get(i).getTitle());
                    }
                    cmbFilterMovie.setModel(names);
                }
            }.execute();
        }

        private void load() {
            new DbTask(ManagerDashboard.this) {
                private List<Showtime> shows;
                private final List<Object[]> rows = new ArrayList<>();

                @Override
                protected void work() throws Exception {
                    checkActive();
                    shows = showtimeDAO.findAll();
                    for (int i = 0; i < shows.size(); i++) {
                        Showtime s = shows.get(i);
                        int sold = reportDAO.occupancy(s.getShowtimeId());
                        String ends = s.getEndTime().toString();
                        if (s.getEndTime().isBefore(s.getShowTime())) {
                            ends = ends + " (+1 day)";
                        }
                        rows.add(new Object[]{
                            s.getShowtimeId(),
                            s.getMovie().getTitle(),
                            s.getShowDate() + " " + s.getShowTime(),
                            ends,
                            sold + " / 40 (" + (sold * 100 / 40) + "%)"
                        });
                    }
                }

                @Override
                protected void finished() {
                    allShows = shows;
                    allRows.clear();
                    allRows.addAll(rows);

                    String keep = (String) cmbDate.getSelectedItem();
                    DefaultComboBoxModel<String> dates = new DefaultComboBoxModel<>();
                    dates.addElement(ANY_DATE);
                    for (int i = 0; i < allShows.size(); i++) {
                        String day = Showtime.formatDay(allShows.get(i).getShowDate());
                        if (dates.getIndexOf(day) < 0) {
                            dates.addElement(day);
                        }
                    }
                    cmbDate.setModel(dates);
                    if (keep != null && dates.getIndexOf(keep) >= 0) {
                        cmbDate.setSelectedItem(keep);
                    }
                    applyFilter();
                }
            }.execute();
        }

        // the table always holds every show; the three boxes only hide rows
        private void applyFilter() {
            String movie = (String) cmbFilterMovie.getSelectedItem();
            String when = (String) cmbWhen.getSelectedItem();
            String day = (String) cmbDate.getSelectedItem();

            model.setRowCount(0);
            for (int i = 0; i < allShows.size(); i++) {
                Showtime s = allShows.get(i);
                if (movie != null && !movie.equals(ALL_MOVIES)
                        && !s.getMovie().getTitle().equals(movie)) {
                    continue;
                }
                if (day != null && !day.equals(ANY_DATE)
                        && !Showtime.formatDay(s.getShowDate()).equals(day)) {
                    continue;
                }
                if ("Today".equals(when) && !s.getShowDate().equals(LocalDate.now())) {
                    continue;
                }
                if ("Upcoming".equals(when) && !s.getStartDateTime().isAfter(LocalDateTime.now())) {
                    continue;
                }
                if ("Past".equals(when) && !s.isInPast()) {
                    continue;
                }
                model.addRow(allRows.get(i));
            }
            lblCount.setText(model.getRowCount() + " show(s)");
        }

        private void deleteShow() {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(ManagerDashboard.this, "Select a show in the table first.");
                return;
            }
            final int id = (Integer) model.getValueAt(row, 0);
            int choice = JOptionPane.showConfirmDialog(ManagerDashboard.this,
                    "Delete the show at " + model.getValueAt(row, 2) + "?",
                    "Delete show", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
            new DbTask(ManagerDashboard.this) {
                @Override
                protected void work() throws Exception {
                    checkActive();
                    showtimeDAO.delete(id);
                }

                @Override
                protected void finished() {
                    load();
                }
            }.execute();
        }

        private void fillShowDates() {
            Movie movie = (Movie) cmbMovie.getSelectedItem();
            List<LocalDate> days = new ArrayList<>();
            LocalDate today = LocalDate.now();
            LocalDate last = today.plusDays(Showtime.BOOKING_WINDOW_DAYS);
            LocalDate start = today;
            if (movie != null && movie.getReleaseDate() != null && movie.getReleaseDate().isAfter(start)) {
                start = movie.getReleaseDate();
            }
            LocalDate day = start;
            while (!day.isAfter(last)) {
                days.add(day);
                day = day.plusDays(1);
            }
            DateBox.fill(cmbShowDate, days, (LocalDate) cmbShowDate.getSelectedItem());
        }

        private void addShow() {
            final Showtime s = new Showtime();
            try {
                s.setMovie((Movie) cmbMovie.getSelectedItem());
                LocalDate showDay = (LocalDate) cmbShowDate.getSelectedItem();
                if (showDay == null) {
                    throw new ValidationException("Choose a show date in the next 2 weeks.");
                }
                s.setShowDate(showDay);
                try {
                    s.setShowTime(LocalTime.parse(txtTime.getText().trim()));
                } catch (DateTimeParseException e) {
                    throw new ValidationException("Type the time as HH:MM, e.g. 18:30.");
                }
            } catch (ValidationException ex) {
                showError(ex);
                return;
            }
            new DbTask(ManagerDashboard.this) {
                @Override
                protected void work() throws Exception {
                    checkActive();
                    showtimeDAO.add(s, manager.getManagerId());
                }

                @Override
                protected void finished() {
                    JOptionPane.showMessageDialog(ManagerDashboard.this,
                            "Show added: " + s.getMovie().getTitle() + " at " + s);
                    load();
                }
            }.execute();
        }
    }

    private class StaffTab extends JPanel {
        private final DefaultTableModel model = new DefaultTableModel(
                new String[]{"User ID", "Name", "Email", "Role", "Status"}, 0);
        private final JTable table = createReadOnlyTable(model);
        private final JTextField txtName = new JTextField(18);
        private final JTextField txtEmail = new JTextField(18);
        private final JPasswordField txtPassword = new JPasswordField(18);
        private final JComboBox<Role> cmbRole = new JComboBox<>(new Role[]{Role.CASHIER, Role.MANAGER});

        StaffTab() {
            super(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel formPanel = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(4, 4, 4, 4);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.fill = GridBagConstraints.HORIZONTAL;

            addFormRow(formPanel, gbc, 0, "Name", txtName);
            addFormRow(formPanel, gbc, 1, "Email", txtEmail);
            addFormRow(formPanel, gbc, 2, "Password (8+)", txtPassword);
            addFormRow(formPanel, gbc, 3, "Role", cmbRole);

            JPanel right = new JPanel(new BorderLayout());
            right.setBorder(BorderFactory.createTitledBorder("Add staff member"));
            right.add(formPanel, BorderLayout.NORTH);

            JButton btnAdd = Theme.button("Add", Theme.GREEN);
            JPanel addRow = new JPanel(new FlowLayout());
            addRow.add(btnAdd);
            right.add(addRow, BorderLayout.CENTER);
            add(right, BorderLayout.EAST);

            JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton btnToggle = Theme.button("Activate / deactivate selected", Theme.PINK);
            south.add(btnToggle);
            add(south, BorderLayout.SOUTH);

            btnAdd.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    addStaff();
                }
            });

            btnToggle.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    toggleActive();
                }
            });

            load();
        }

        private void load() {
            new DbTask(ManagerDashboard.this) {
                private List<String[]> rows;

                @Override
                protected void work() throws Exception {
                    checkActive();
                    rows = userDAO.findStaff();
                }

                @Override
                protected void finished() {
                    model.setRowCount(0);
                    for (int i = 0; i < rows.size(); i++) {
                        model.addRow(rows.get(i));
                    }
                }
            }.execute();
        }

        private void addStaff() {
            final String name = txtName.getText().trim();
            String email = txtEmail.getText().trim();
            final String pass = new String(txtPassword.getPassword());

            if (name.isEmpty() || !email.matches(User.EMAIL_REGEX)) {
                JOptionPane.showMessageDialog(ManagerDashboard.this, "Enter a name and a valid email.");
                return;
            }

            final User user;
            if (cmbRole.getSelectedItem() == Role.CASHIER) {
                user = new Cashier(0, name, email, null, true, 0);
            } else {
                user = new Manager(0, name, email, null, true, 0);
            }

            new DbTask(ManagerDashboard.this) {
                @Override
                protected void work() throws Exception {
                    checkActive();
                    userDAO.addStaff(user, pass);
                }

                @Override
                protected void finished() {
                    JOptionPane.showMessageDialog(ManagerDashboard.this, name + " added as " + user.getRole() + ".");
                    txtName.setText("");
                    txtEmail.setText("");
                    txtPassword.setText("");
                    load();
                }
            }.execute();
        }

        private void toggleActive() {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(ManagerDashboard.this, "Select a staff member first.");
                return;
            }

            final int userId = Integer.parseInt((String) model.getValueAt(row, 0));
            if (userId == manager.getUserId()) {
                JOptionPane.showMessageDialog(ManagerDashboard.this, "You cannot deactivate yourself.");
                return;
            }

            final boolean currentlyActive = "Active".equals(model.getValueAt(row, 4));
            new DbTask(ManagerDashboard.this) {
                @Override
                protected void work() throws Exception {
                    checkActive();
                    userDAO.setActive(userId, !currentlyActive);
                }

                @Override
                protected void finished() {
                    load();
                }
            }.execute();
        }
    }

    private JPanel buildSettingsTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createTitledBorder("Half ticket price"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 8, 4, 8);
        gbc.weightx = 1;

        JLabel explain = new JLabel("A half ticket is charged as a percentage of the full ticket price.");
        gbc.gridy = 0;
        card.add(explain, gbc);

        final JTextField txtHalf = new JTextField(6);
        txtHalf.setFont(new Font("SansSerif", Font.BOLD, 16));
        JLabel percentMark = new JLabel("% of the full price");
        percentMark.setFont(new Font("SansSerif", Font.BOLD, 14));
        JPanel entry = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        entry.add(new JLabel("Percentage"));
        entry.add(txtHalf);
        entry.add(percentMark);
        gbc.gridy = 1;
        gbc.insets = new Insets(12, 4, 4, 8);
        card.add(entry, gbc);

        final JButton btnSave = Theme.button("Save percentage", Theme.GREEN);
        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        saveRow.add(btnSave);
        gbc.gridy = 2;
        gbc.insets = new Insets(8, 4, 8, 8);
        card.add(saveRow, gbc);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.add(card, BorderLayout.NORTH);
        panel.add(wrap, BorderLayout.CENTER);

        new DbTask(ManagerDashboard.this) {
            private double percent;

            @Override
            protected void work() throws Exception {
                checkActive();
                percent = settingDAO.getHalfTicketPercent();
            }

            @Override
            protected void finished() {
                txtHalf.setText(formatPercent(percent));
            }
        }.execute();

        btnSave.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                final String text = txtHalf.getText().trim();
                new DbTask(ManagerDashboard.this, btnSave) {
                    @Override
                    protected void work() throws Exception {
                        checkActive();
                        settingDAO.update(Setting.HALF_TICKET_PERCENT, text, manager.getManagerId());
                    }

                    @Override
                    protected void finished() {
                        txtHalf.setText(text);
                        JOptionPane.showMessageDialog(ManagerDashboard.this,
                                "Saved. Half tickets are now " + text + "% of the full price.");
                    }
                }.execute();
            }
        });

        return panel;
    }

    private String formatPercent(double percent) {
        if (percent == Math.rint(percent)) {
            return String.valueOf((int) percent);
        }
        return String.valueOf(percent);
    }

    private JPanel buildReportsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT));
        final JButton btnPdf = Theme.button("Download PDF", Theme.VIOLET);
        north.add(btnPdf);
        panel.add(north, BorderLayout.NORTH);

        JPanel daily = new JPanel(new BorderLayout(5, 5));
        daily.setBorder(BorderFactory.createTitledBorder("Daily sales"));
        final JComboBox<LocalDate> cmbDay = new JComboBox<>();
        DateBox.style(cmbDay);
        DateBox.fill(cmbDay, DateBox.reportSpan(), LocalDate.now());
        JButton btnDay = Theme.button("Show", Theme.TEAL);

        JPanel dayRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        dayRow.add(new JLabel("Date:"));
        dayRow.add(cmbDay);
        dayRow.add(btnDay);

        final JTextArea txtDaily = new JTextArea(10, 32);
        txtDaily.setEditable(false);
        txtDaily.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        daily.add(dayRow, BorderLayout.NORTH);
        daily.add(new JScrollPane(txtDaily), BorderLayout.CENTER);
        panel.add(daily, BorderLayout.WEST);

        JPanel perMovie = new JPanel(new BorderLayout(5, 5));
        perMovie.setBorder(BorderFactory.createTitledBorder("Sales per movie (by show date)"));
        final JComboBox<LocalDate> cmbFrom = new JComboBox<>();
        final JComboBox<LocalDate> cmbTo = new JComboBox<>();
        DateBox.style(cmbFrom);
        DateBox.style(cmbTo);
        DateBox.fill(cmbFrom, DateBox.reportSpan(), LocalDate.now().minusDays(30));
        DateBox.fill(cmbTo, DateBox.reportSpan(), LocalDate.now());
        JButton btnRange = Theme.button("Show", Theme.BLUE);

        JPanel rangeRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        rangeRow.add(new JLabel("From:"));
        rangeRow.add(cmbFrom);
        rangeRow.add(new JLabel("To:"));
        rangeRow.add(cmbTo);
        rangeRow.add(btnRange);

        final DefaultTableModel reportModel = new DefaultTableModel(
                new String[]{"Movie", "Tickets", "Revenue (Rs.)"}, 0);
        perMovie.add(rangeRow, BorderLayout.NORTH);
        perMovie.add(new JScrollPane(createReadOnlyTable(reportModel)), BorderLayout.CENTER);
        panel.add(perMovie, BorderLayout.CENTER);

        btnDay.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                final LocalDate day = (LocalDate) cmbDay.getSelectedItem();
                if (day == null) {
                    showError(new ValidationException("Choose a date."));
                    return;
                }
                new DbTask(ManagerDashboard.this) {
                    private SalesReport report;

                    @Override
                    protected void work() throws Exception {
                        checkActive();
                        report = reportDAO.dailySales(day);
                    }

                    @Override
                    protected void finished() {
                        txtDaily.setText(report.print());
                    }
                }.execute();
            }
        });

        btnRange.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                final LocalDate from = (LocalDate) cmbFrom.getSelectedItem();
                final LocalDate to = (LocalDate) cmbTo.getSelectedItem();
                try {
                    if (from == null || to == null) {
                        throw new ValidationException("Choose a from date and a to date.");
                    }
                    checkRange(from, to);
                } catch (ValidationException ex) {
                    showError(ex);
                    return;
                }
                new DbTask(ManagerDashboard.this) {
                    private List<String[]> rows;

                    @Override
                    protected void work() throws Exception {
                        checkActive();
                        rows = reportDAO.salesPerMovie(from, to);
                    }

                    @Override
                    protected void finished() {
                        reportModel.setRowCount(0);
                        for (int i = 0; i < rows.size(); i++) {
                            reportModel.addRow(rows.get(i));
                        }
                    }
                }.execute();
            }
        });

        btnPdf.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                final LocalDate day = (LocalDate) cmbDay.getSelectedItem();
                final LocalDate from = (LocalDate) cmbFrom.getSelectedItem();
                final LocalDate to = (LocalDate) cmbTo.getSelectedItem();
                try {
                    if (day == null || from == null || to == null) {
                        throw new ValidationException("Choose the report dates.");
                    }
                    checkRange(from, to);
                } catch (ValidationException ex) {
                    showError(ex);
                    return;
                }

                JFileChooser chooser = new JFileChooser();
                chooser.setFileFilter(new FileNameExtensionFilter("PDF report", "pdf"));
                chooser.setSelectedFile(new File("abc-cinema-report-" + LocalDate.now() + ".pdf"));
                if (chooser.showSaveDialog(ManagerDashboard.this) != JFileChooser.APPROVE_OPTION) {
                    return;
                }
                File chosen = chooser.getSelectedFile();
                if (!chosen.getName().toLowerCase().endsWith(".pdf")) {
                    chosen = new File(chosen.getParentFile(), chosen.getName() + ".pdf");
                }
                final File target = chosen;

                new DbTask(ManagerDashboard.this, btnPdf) {
                    private SalesReport report;
                    private List<String[]> rows;

                    @Override
                    protected void work() throws Exception {
                        checkActive();
                        report = reportDAO.dailySales(day);
                        rows = reportDAO.salesPerMovie(from, to);

                        PdfReport pdf = new PdfReport();
                        pdf.title("ABC Cinema - Sales Report");
                        pdf.line("Generated on " + LocalDate.now());
                        pdf.gap();
                        pdf.heading("Daily sales - " + day);
                        String[] printLines = report.print().replace("\r", "").split("\n");
                        for (int i = 0; i < printLines.length; i++) {
                            pdf.mono(printLines[i]);
                        }
                        pdf.gap();
                        pdf.heading("Sales per movie - " + from + " to " + to);
                        pdf.table(new String[]{"Movie", "Tickets", "Revenue (Rs.)"}, rows);
                        pdf.save(target);
                    }

                    @Override
                    protected void finished() {
                        JOptionPane.showMessageDialog(ManagerDashboard.this,
                                "Report saved to:\n" + target.getAbsolutePath());
                    }
                }.execute();
            }
        });

        return panel;
    }
}
