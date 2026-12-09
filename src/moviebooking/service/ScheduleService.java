package moviebooking.service;

import moviebooking.data.DataStore;
import moviebooking.model.Movie;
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
}
