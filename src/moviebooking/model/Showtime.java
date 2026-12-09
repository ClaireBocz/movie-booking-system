package moviebooking.model;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One screening of a movie in a theater at a certain time,
 * like "The Last Horizon in Theater 1 on Dec 12 at 7:30 PM".
 * Matches the Showtime box in our class diagram.
 *
 * Also keeps track of which seats are taken for THIS screening.
 */
public class Showtime {

    private final String id;
    private final Movie movie;
    private final Theater theater;
    private final LocalDateTime start;
    private final double price;

    // Ids of the seats already booked, like "C5" and "C6".
    // A Set never holds duplicates, so the same seat can't be booked twice.
    private final Set<String> bookedSeatIds = new HashSet<>();

    public Showtime(String id, Movie movie, Theater theater, LocalDateTime start, double price) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Showtime id cannot be empty");
        }
        if (movie == null) {
            throw new IllegalArgumentException("Showtime needs a movie");
        }
        if (theater == null) {
            throw new IllegalArgumentException("Showtime needs a theater");
        }
        if (start == null) {
            throw new IllegalArgumentException("Showtime needs a start time");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }

        this.id = id;
        this.movie = movie;
        this.theater = theater;
        this.start = start;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public Movie getMovie() {
        return movie;
    }

    public Theater getTheater() {
        return theater;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public double getPrice() {
        return price;
    }

    // End time = start time + the movie's length
    public LocalDateTime getEndTime() {
        return start.plusMinutes(movie.getDurationMinutes());
    }

    // True once the start time has passed (used to stop booking/cancelling old showtimes)
    public boolean hasStarted() {
        return !LocalDateTime.now().isBefore(start);
    }

    // A seat is available if it is in this theater and nobody has booked it yet
    public boolean isAvailable(Seat seat) {
        return theater.getSeats().contains(seat)
                && !bookedSeatIds.contains(seat.getSeatId());
    }

    // Books all the seats, or none of them if even one is already taken
    public void bookSeats(List<Seat> seats) {
        for (Seat seat : seats) {
            if (!isAvailable(seat)) {
                throw new IllegalStateException("Seat " + seat.getSeatId() + " is not available");
            }
        }
        for (Seat seat : seats) {
            bookedSeatIds.add(seat.getSeatId());
        }
    }

    // Frees the seats again (used when a booking is cancelled)
    public void releaseSeats(List<Seat> seats) {
        for (Seat seat : seats) {
            bookedSeatIds.remove(seat.getSeatId());
        }
    }

    @Override
    public String toString() {
        return movie.getTitle() + " - " + theater.getName() + " - " + start;
    }
}
