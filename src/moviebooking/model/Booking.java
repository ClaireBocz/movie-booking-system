package moviebooking.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One customer's tickets for one showtime.
 *
 * Bookings are never deleted. Cancelling only changes the status,
 * so the booking still shows up in the customer's history.
 */
public class Booking {

    private final String id;
    private final Customer customer;
    private final Showtime showtime;
    private final List<Seat> seats;
    private final double totalPrice;
    private BookingStatus status;

    public Booking(String id, Customer c, Showtime s, List<Seat> seats, double totalPrice) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Booking id cannot be empty");
        }
        if (c == null) {
            throw new IllegalArgumentException("Booking needs a customer");
        }
        if (s == null) {
            throw new IllegalArgumentException("Booking needs a showtime");
        }
        if (seats == null || seats.isEmpty()) {
            throw new IllegalArgumentException("Booking needs at least one seat");
        }
        if (totalPrice < 0) {
            throw new IllegalArgumentException("Total price cannot be negative");
        }

        this.id = id;
        this.customer = c;
        this.showtime = s;
        this.seats = new ArrayList<>(seats);   // copy, so later changes to the caller's list don't affect us
        this.totalPrice = totalPrice;
        this.status = BookingStatus.CONFIRMED;
    }

    public String getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Showtime getShowtime() {
        return showtime;
    }

    public List<Seat> getSeats() {
        return Collections.unmodifiableList(seats);
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }
        this.status = status;
    }

    @Override
    public String toString() {
        return id + " - " + showtime.getMovie().getTitle() + " - " + seats;
    }
}
