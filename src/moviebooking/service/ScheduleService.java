package moviebooking.service;

import moviebooking.data.DataStore;
import moviebooking.model.Movie;
import moviebooking.model.Showtime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Gives the customer screens the movies and showtimes they need.
 * Matches the ScheduleService box in our class diagram.
 *
 * The menus never talk to DataStore directly; they go through this class.
 * (The admin methods like addMovie and seat methods like getAvailableSeats
 * are added by the teammates building those features.)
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
}
