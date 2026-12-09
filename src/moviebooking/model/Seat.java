package moviebooking.model;

/**
 * One physical seat in a theater, like "C7" (row C, seat 7).
 * Matches the Seat box in our class diagram.
 *
 * A seat does NOT know if it is booked. The same seat can be free at 2pm
 * and taken at 7pm, so Showtime keeps track of that instead.
 */
public class Seat {

    private final char row;
    private final int number;

    public Seat(char row, int number) {
        if (row < 'A' || row > 'Z') {
            throw new IllegalArgumentException("Seat row must be a letter from A to Z");
        }
        if (number <= 0) {
            throw new IllegalArgumentException("Seat number must be positive");
        }

        this.row = row;
        this.number = number;
    }

    public char getRow() {
        return row;
    }

    public int getNumber() {
        return number;
    }

    // Combines row and number into a label like "C7"
    public String getSeatId() {
        return "" + row + number;
    }

    @Override
    public String toString() {
        return getSeatId();
    }
}
