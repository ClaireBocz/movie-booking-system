package moviebooking.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A user who books tickets. Keeps a list of all of their bookings,
 * including cancelled ones.
 */
public class Customer extends User {

    private final List<Booking> bookings = new ArrayList<>();

    public Customer(String id, String name, String email) {
        super(id, name, email);
    }

    public List<Booking> getBookings() {
        return Collections.unmodifiableList(bookings);
    }

    public void addBooking(Booking b) {
        if (b == null) {
            throw new IllegalArgumentException("Booking cannot be null");
        }
        bookings.add(b);
    }

    @Override
    public String getRole() {
        return "Customer";
    }
}
