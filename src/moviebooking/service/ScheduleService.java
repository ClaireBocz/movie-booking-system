package moviebooking.service;

import moviebooking.data.DataStore;
import moviebooking.model.Movie;
import moviebooking.model.Theater;
import java.io.IOException;
import moviebooking.model.Seat;
import moviebooking.model.Showtime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Gives the customer screens the movies and showtimes they need.
 * Matches the ScheduleService box in our class diagram.
 *
 * The menus never talk to DataStore directly; they go through this class.
 * (The admin methods like addMovie are added by the teammate building that feature.)
 */
public class ScheduleService {

    private final DataStore dataStore;

    public ScheduleService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    // Browse Movies: getAllMovies() -> ds.getMovies()
    public List<Movie> getAllMovies() {
        return dataStore.getMovies();
    }

    // View Showtimes: the upcoming showtimes for one movie, earliest first
    public List<Showtime> getShowtimes(Movie movie) {
        if (movie == null) {
            throw new IllegalArgumentException("Movie cannot be null");
        }

        List<Showtime> result = new ArrayList<>();
        for (Showtime showtime : dataStore.getShowtimes()) {
            // Only this movie, and skip showtimes that already started
            if (showtime.getMovie() == movie && !showtime.hasStarted()) {
                result.add(showtime);
            }
        }

        result.sort(Comparator.comparing(Showtime::getStart));
        return result;
    }

    // Select Seats: every seat in the showtime's theater that nobody has booked yet
    public List<Seat> getAvailableSeats(Showtime showtime) {
        if (showtime == null) {
            throw new IllegalArgumentException("Showtime cannot be null");
        }

        List<Seat> available = new ArrayList<>();
        for (Seat seat : showtime.getTheater().getSeats()) {
            if (showtime.isAvailable(seat)) {
                available.add(seat);
            }
        }
        return available;
    }
    public List<Theater> getAllTheaters() { return dataStore.getTheaters(); }
    public List<Showtime> getAllShowtimes() { return dataStore.getShowtimes(); }

    private void validText(String value) throws ValidationException {
        if (value == null || value.isBlank() || value.contains(",") || value.contains("\n") || value.contains("\r"))
            throw new ValidationException("Text must not be empty or contain commas or line breaks.");
    }

    @FunctionalInterface
    private interface Change { void run() throws IOException; }
    private void persist(Change change) throws ValidationException {
        try { change.run(); } catch (IOException e) {
            throw new ValidationException("Could not save changes: " + e.getMessage());
        }
    }

    public void addMovie(Movie movie) throws ValidationException {
        validText(movie.getId()); validText(movie.getTitle()); validText(movie.getGenre());
        for (Movie m : getAllMovies()) if (m.getId().equals(movie.getId()))
            throw new ValidationException("Movie ID already exists.");
        persist(() -> dataStore.addMovie(movie));
    }
    public void removeMovie(String id) throws ValidationException {
        for (Showtime s : getAllShowtimes()) if (s.getMovie().getId().equals(id))
            throw new ValidationException("Remove associated showtimes first.");
        persist(() -> dataStore.removeMovie(id));
    }
    public void addTheater(Theater theater) throws ValidationException {
        validText(theater.getId()); validText(theater.getName());
        for (Theater t : getAllTheaters()) if (t.getId().equals(theater.getId()))
            throw new ValidationException("Theater ID already exists.");
        persist(() -> dataStore.addTheater(theater));
    }
    public void removeTheater(String id) throws ValidationException {
        for (Showtime s : getAllShowtimes()) if (s.getTheater().getId().equals(id))
            throw new ValidationException("Remove associated showtimes first.");
        persist(() -> dataStore.removeTheater(id));
    }
    public void addShowtime(Showtime showtime) throws ValidationException {
        validText(showtime.getId());
        if (!getAllMovies().contains(showtime.getMovie()) || !getAllTheaters().contains(showtime.getTheater()))
            throw new ValidationException("Choose an existing movie and theater.");
        if (showtime.hasStarted()) throw new ValidationException("Choose a future start time.");
        if (!Double.isFinite(showtime.getPrice()) || showtime.getPrice() < 0)
            throw new ValidationException("Invalid price.");
        for (Showtime s : getAllShowtimes()) {
            if (s.getId().equals(showtime.getId())) throw new ValidationException("Showtime ID already exists.");
            if (s.getTheater() == showtime.getTheater() && s.getStart().isBefore(showtime.getEndTime())
                    && showtime.getStart().isBefore(s.getEndTime()))
                throw new ValidationException("This theater already has an overlapping showtime.");
        }
        persist(() -> dataStore.addShowtime(showtime));
    }
    public void removeShowtime(String id) throws ValidationException {
        for (moviebooking.model.Booking b : dataStore.getBookings()) if (b.getShowtime().getId().equals(id))
            throw new ValidationException("Cannot remove a showtime with booking history.");
        persist(() -> dataStore.removeShowtime(id));
    }
}
