package moviebooking.service;

import moviebooking.data.DataStore;
import moviebooking.model.Booking;
import moviebooking.model.BookingStatus;
import moviebooking.model.Customer;
import moviebooking.model.Seat;
import moviebooking.model.Showtime;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Creates and lists bookings for customers.
 * Matches the BookingService box in our class diagram.
 *
 * All the booking rules are checked here, so the screen can't create
 * a bad booking even if it forgets to check something.
 */
public class BookingService {

    private final DataStore dataStore;

    public BookingService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    // Book Seats: checks everything first, then books the seats and saves
    public Booking bookSeats(Customer c, Showtime s, List<Seat> seats) throws ValidationException {
        if (c == null) {
            throw new ValidationException("No customer is logged in.");
        }
        if (s == null) {
            throw new ValidationException("Please choose a showtime first.");
        }
        if (seats == null || seats.isEmpty()) {
            throw new ValidationException("Please select at least one seat.");
        }
        if (s.hasStarted()) {
            throw new ValidationException("This showtime has already started.");
        }

        Set<String> chosen = new HashSet<>();
        for (Seat seat : seats) {
            if (!s.getTheater().getSeats().contains(seat)) {
                throw new ValidationException("Seat " + seat.getSeatId() + " is not in "
                        + s.getTheater().getName() + ".");
            }
            if (!chosen.add(seat.getSeatId())) {
                throw new ValidationException("Seat " + seat.getSeatId() + " was selected twice.");
            }
            if (!s.isAvailable(seat)) {
                throw new ValidationException("Seat " + seat.getSeatId() + " was just taken. Please pick another seat.");
            }
        }

        double totalPrice = s.getPrice() * seats.size();
        Booking b = new Booking(nextBookingId(), c, s, seats, totalPrice);

        // Save first. If the file can't be written, undo it so nothing is half booked.
        dataStore.addBooking(b);
        try {
            dataStore.save();
        } catch (IOException e) {
            dataStore.removeBooking(b);
            throw new ValidationException("Could not save the booking, please try again. (" + e.getMessage() + ")");
        }

        s.bookSeats(seats);
        c.addBooking(b);
        return b;
    }

    // Booking History: all of this customer's bookings, cancelled ones included
    public List<Booking> getBookingHistory(Customer c) {
        if (c == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(c.getBookings());
    }

    // Cancel Booking: checks the rules, frees the seats, marks the booking cancelled, saves.
    // The booking is not deleted, so it still shows in the history as "Cancelled".
    public void cancelBooking(Customer c, Booking b) throws ValidationException {
        if (c == null) {
            throw new ValidationException("No customer is logged in.");
        }
        if (b == null) {
            throw new ValidationException("Please select a booking to cancel.");
        }
        if (b.getCustomer() != c) {
            throw new ValidationException("You can only cancel your own bookings.");
        }
        if (b.getStatus() == BookingStatus.CANCELLED) {
            throw new ValidationException("This booking is already cancelled.");
        }
        if (b.getShowtime().hasStarted()) {
            throw new ValidationException("This showtime has already started, so it can't be cancelled.");
        }

        Showtime s = b.getShowtime();
        s.releaseSeats(b.getSeats());              // seats become available again
        b.setStatus(BookingStatus.CANCELLED);

        // Save. If the file can't be written, undo both changes so nothing is half cancelled.
        try {
            dataStore.save();
        } catch (IOException e) {
            b.setStatus(BookingStatus.CONFIRMED);
            s.bookSeats(b.getSeats());
            throw new ValidationException("Could not save the cancellation, please try again. (" + e.getMessage() + ")");
        }
    }

    // One more than the biggest id so far: B1, B2, B3...
    private String nextBookingId() {
        int max = 0;
        for (Booking b : dataStore.getBookings()) {
            try {
                max = Math.max(max, Integer.parseInt(b.getId().substring(1)));
            } catch (NumberFormatException e) {
                // an id that isn't B + number can't clash with ours, so skip it
            }
        }
        return "B" + (max + 1);
    }
}
