package com.movieticketing.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Movie {

    private static final DateTimeFormatter RELEASE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy");

    private int movieId;
    private String title;
    private String genre;
    private String description;
    private int durationMin;
    private boolean is18Plus;
    private String trailerUrl;
    private String posterPath;
    private BigDecimal basePrice;
    private MovieStatus status;
    private LocalDate releaseDate;
    private String director;
    private BigDecimal imdbRating;
    private List<CastMember> cast = new ArrayList<>();

    public Movie() {
        this.status = MovieStatus.COMING_SOON;
    }

    public Movie(int movieId, String title, String genre, String description, int durationMin,
                 boolean is18Plus, String trailerUrl, String posterPath, BigDecimal basePrice, MovieStatus status) {
        this(movieId, title, genre, description, durationMin, is18Plus, trailerUrl, posterPath, basePrice, status, null);
    }

    public Movie(int movieId, String title, String genre, String description, int durationMin,
                 boolean is18Plus, String trailerUrl, String posterPath, BigDecimal basePrice, MovieStatus status,
                 LocalDate releaseDate) {
        this.movieId = movieId;
        this.title = title;
        this.genre = genre;
        this.description = description;
        this.durationMin = durationMin;
        this.is18Plus = is18Plus;
        this.trailerUrl = trailerUrl;
        this.posterPath = posterPath;
        this.basePrice = basePrice;
        this.status = status;
        this.releaseDate = releaseDate;
    }

    public String getFormattedDuration() {
        int hours = durationMin / 60;
        int mins = durationMin % 60;
        return hours + "h " + mins + "m";
    }

    public boolean isBookable() {
        return status == MovieStatus.NOW_SHOWING || status == MovieStatus.COMING_SOON;
    }

    public BigDecimal priceFor(TicketType type, double halfPercent) {
        if (type == TicketType.HALF) {
            return basePrice.multiply(BigDecimal.valueOf(halfPercent))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        return basePrice;
    }

    @Override
    public String toString() {
        return title;
    }

    public int getMovieId() {
        return movieId;
    }

    public void setMovieId(int movieId) {
        if (movieId > 0) {
            this.movieId = movieId;
        }
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title != null) {
            this.title = title.trim();
        }
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        if (genre != null) {
            this.genre = genre.trim();
        }
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(int durationMin) {
        if (durationMin >= 1 && durationMin <= 600) {
            this.durationMin = durationMin;
        }
    }

    public boolean is18Plus() {
        return is18Plus;
    }

    public void set18Plus(boolean is18Plus) {
        this.is18Plus = is18Plus;
    }

    public String getTrailerUrl() {
        return trailerUrl;
    }

    public void setTrailerUrl(String trailerUrl) {
        this.trailerUrl = trailerUrl;
    }

    public String getPosterPath() {
        return posterPath;
    }

    public void setPosterPath(String posterPath) {
        if (posterPath != null && !posterPath.trim().isEmpty()) {
            this.posterPath = posterPath.trim();
        } else {
            this.posterPath = null;
        }
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        if (basePrice != null && basePrice.compareTo(BigDecimal.ZERO) > 0) {
            this.basePrice = basePrice;
        }
    }

    public MovieStatus getStatus() {
        return status;
    }

    public void setStatus(MovieStatus status) {
        if (status != null) {
            this.status = status;
        }
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public String getDirector() {
        return director;
    }

    public void setDirector(String director) {
        if (director == null || director.trim().isEmpty()) {
            this.director = null;
        } else {
            this.director = director.trim();
        }
    }

    public BigDecimal getImdbRating() {
        return imdbRating;
    }

    public void setImdbRating(BigDecimal imdbRating) {
        if (imdbRating == null) {
            this.imdbRating = null;
            return;
        }
        if (imdbRating.compareTo(BigDecimal.ZERO) >= 0 && imdbRating.compareTo(new BigDecimal("10")) <= 0) {
            this.imdbRating = imdbRating;
        }
    }

    public String getImdbText() {
        if (imdbRating == null) {
            return "Not rated";
        }
        return String.format("%.1f", imdbRating);
    }

    public List<CastMember> getCast() {
        return cast;
    }

    public void setCast(List<CastMember> cast) {
        this.cast = new ArrayList<>();
        if (cast == null) {
            return;
        }
        for (int i = 0; i < cast.size(); i++) {
            if (cast.get(i) != null) {
                this.cast.add(cast.get(i));
            }
        }
    }

    public String getCastText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cast.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(cast.get(i).getLine());
        }
        return sb.toString();
    }

    public String getReleaseText() {
        if (releaseDate == null) {
            return "Release date to be announced";
        }
        String day = releaseDate.format(RELEASE_FORMAT);
        if (releaseDate.isAfter(LocalDate.now())) {
            return "Releases on " + day;
        }
        return "Released on " + day;
    }
}
