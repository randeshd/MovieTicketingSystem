package com.movieticketing.ui;

import com.movieticketing.model.CastMember;
import com.movieticketing.model.Movie;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public class MovieDetailsDialog extends JDialog {

    public MovieDetailsDialog(JFrame owner, Movie movie) {
        super(owner, "Movie details - " + movie.getTitle(), true);
        setLayout(new BorderLayout(10, 10));

        JPanel content = new JPanel(new BorderLayout(14, 10));
        content.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JLabel lblPoster = new JLabel("No poster", JLabel.CENTER);
        lblPoster.setPreferredSize(new Dimension(200, 300));
        lblPoster.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        ImageIcon icon = Theme.posterIcon(movie.getPosterPath(), 200, 300);
        if (icon != null) {
            lblPoster.setIcon(icon);
            lblPoster.setText(null);
        }
        content.add(lblPoster, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setLayout(new javax.swing.BoxLayout(info, javax.swing.BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel lblTitle = new JLabel(movie.getTitle());
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTitle.setForeground(Theme.VIOLET);
        info.add(lblTitle);
        info.add(gap());

        String age = movie.is18Plus() ? " | <b style='color:#E11D48'>18+</b>" : "";
        info.add(line(movie.getGenre() + " | " + movie.getFormattedDuration() + age));
        info.add(line("IMDb: <b>" + movie.getImdbText() + "</b>"));
        String director = movie.getDirector() == null ? "Not listed" : escape(movie.getDirector());
        info.add(line("Director: " + director));
        info.add(line("<b style='color:#EA580C'>" + escape(movie.getReleaseText()) + "</b>"));
        info.add(line("Full ticket: <b>Rs. " + String.format("%.2f", movie.getBasePrice()) + "</b>"));
        String trailer = movie.getTrailerUrl() == null ? "not available" : escape(movie.getTrailerUrl());
        info.add(line("Trailer: " + trailer));

        JLabel lblBody = new JLabel("<html><div style='width:360px'>" + bodyHtml(movie) + "</div></html>");
        lblBody.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblBody.setForeground(Theme.DEEP);
        lblBody.setVerticalAlignment(JLabel.TOP);
        JScrollPane scroll = new JScrollPane(lblBody);
        scroll.setPreferredSize(new Dimension(380, 180));
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));

        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setOpaque(false);
        right.add(info, BorderLayout.NORTH);
        right.add(scroll, BorderLayout.CENTER);
        content.add(right, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnClose = Theme.button("Close", Theme.SLATE);
        south.add(btnClose);
        add(south, BorderLayout.SOUTH);

        btnClose.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        setSize(700, 520);
        setLocationRelativeTo(owner);
    }

    private JLabel gap() {
        JLabel space = new JLabel(" ");
        space.setFont(new Font("SansSerif", Font.PLAIN, 4));
        return space;
    }

    private JLabel line(String html) {
        JLabel label = new JLabel("<html>" + html + "</html>");
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private String bodyHtml(Movie movie) {
        String description = movie.getDescription() == null || movie.getDescription().trim().isEmpty()
                ? "No description yet." : escape(movie.getDescription());
        StringBuilder html = new StringBuilder();
        html.append("<b>Description</b><br>").append(description);
        html.append("<br><br><b>Cast</b><br>");
        List<CastMember> cast = movie.getCast();
        if (cast.isEmpty()) {
            html.append("Cast not added yet.");
        } else {
            for (int i = 0; i < cast.size(); i++) {
                if (i > 0) {
                    html.append("<br>");
                }
                html.append(escape(cast.get(i).getActorName()));
                html.append(" &mdash; ");
                html.append(escape(cast.get(i).getRoleName()));
            }
        }
        return html.toString();
    }

    private String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
