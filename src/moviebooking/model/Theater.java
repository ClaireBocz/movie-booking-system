package moviebooking.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A screening room, like "Theater 1".
 *
 * The theater creates its own seats when it is built, and the seats belong
 * to it
 */
public class Theater {

    // Every theater uses the same layout: 10 rows (A-J) with 10 seats each = 100 seats
    public static final int ROWS = 10;
    public static final int SEATS_PER_ROW = 10;

    private final String id;
    private final String name;
    private final List<Seat> seats = new ArrayList<>();

    public Theater(String id, String name) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Theater id cannot be empty");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Theater name cannot be empty");
        }

        this.id = id;
        this.name = name;

        // Build every seat: A1..A10, B1..B10, ... J1..J10
        for (int r = 0; r < ROWS; r++) {
            char rowLetter = (char) ('A' + r);
            for (int n = 1; n <= SEATS_PER_ROW; n++) {
                seats.add(new Seat(rowLetter, n));
            }
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Returns a read-only list so other classes can't add or remove seats
    public List<Seat> getSeats() {
        return Collections.unmodifiableList(seats);
    }

    @Override
    public String toString() {
        return name;
    }
}
