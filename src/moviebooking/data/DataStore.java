package moviebooking.data;

import moviebooking.model.Admin;
import moviebooking.model.Booking;
import moviebooking.model.BookingStatus;
import moviebooking.model.Customer;
import moviebooking.model.Movie;
import moviebooking.model.Seat;
import moviebooking.model.Showtime;
import moviebooking.model.Theater;
import moviebooking.model.User;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads the app's data from CSV files in the data folder.
 * Matches the DataStore box in our class diagram.
 *
 * Each CSV file has a header line, then one row per item:
 *   movies.csv     id,title,genre,durationMinutes
 *   theaters.csv   id,name
 *   showtimes.csv  id,movieId,theaterId,start,price   (start looks like 2026-12-09T19:30)
 *   users.csv      id,name,email,role                  (role is Customer or Admin)
 *   bookings.csv   id,customerId,showtimeId,seatIds,totalPrice,status
 *                  (seatIds are separated by ; like A5;A6, status is CONFIRMED or CANCELLED)
 */
public class DataStore {

    private final Path dataFolder;

    private final List<Movie> movies = new ArrayList<>();
    private final List<Theater> theaters = new ArrayList<>();
    private final List<Showtime> showtimes = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();

    public DataStore(String dataFolder) {
        this.dataFolder = Path.of(dataFolder);
    }

    // Read-only lists, so only DataStore can add or remove items
    public List<Movie> getMovies() {
        return Collections.unmodifiableList(movies);
    }

    public List<Theater> getTheaters() {
        return Collections.unmodifiableList(theaters);
    }

    public List<Showtime> getShowtimes() {
        return Collections.unmodifiableList(showtimes);
    }

    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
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

    // Only used to undo a booking that couldn't be saved. Cancelling should change the status instead.
    public void removeBooking(Booking b) {
        bookings.remove(b);
    }

    // Reads all the CSV files. Throws an error naming the file and line if a row is bad.
    public void load() throws IOException {
        movies.clear();
        theaters.clear();
        showtimes.clear();
        users.clear();
        bookings.clear();

        // Maps let us find a movie/theater by its id when reading showtimes.csv
        Map<String, Movie> moviesById = new HashMap<>();
        Map<String, Theater> theatersById = new HashMap<>();

        for (String[] row : readCsv("movies.csv", 4)) {
            Movie movie = new Movie(row[0], row[1], row[2], Integer.parseInt(row[3]));
            movies.add(movie);
            moviesById.put(movie.getId(), movie);
        }

        for (String[] row : readCsv("theaters.csv", 2)) {
            Theater theater = new Theater(row[0], row[1]);
            theaters.add(theater);
            theatersById.put(theater.getId(), theater);
        }

        for (String[] row : readCsv("showtimes.csv", 5)) {
            Movie movie = moviesById.get(row[1]);
            Theater theater = theatersById.get(row[2]);
            if (movie == null) {
                throw new IllegalStateException("showtimes.csv: no movie with id " + row[1]);
            }
            if (theater == null) {
                throw new IllegalStateException("showtimes.csv: no theater with id " + row[2]);
            }
            showtimes.add(new Showtime(row[0], movie, theater,
                    LocalDateTime.parse(row[3]), Double.parseDouble(row[4])));
        }

        Map<String, Customer> customersById = new HashMap<>();
        for (String[] row : readCsv("users.csv", 4)) {
            if (row[3].equals("Admin")) {
                users.add(new Admin(row[0], row[1], row[2]));
            } else if (row[3].equals("Customer")) {
                Customer customer = new Customer(row[0], row[1], row[2]);
                users.add(customer);
                customersById.put(customer.getId(), customer);
            } else {
                throw new IllegalStateException("users.csv: unknown role " + row[3]);
            }
        }

        // No bookings file yet just means nobody has booked anything
        if (!Files.exists(dataFolder.resolve("bookings.csv"))) {
            return;
        }
        Map<String, Showtime> showtimesById = new HashMap<>();
        for (Showtime showtime : showtimes) {
            showtimesById.put(showtime.getId(), showtime);
        }
        for (String[] row : readCsv("bookings.csv", 6)) {
            Customer customer = customersById.get(row[1]);
            Showtime showtime = showtimesById.get(row[2]);
            if (customer == null) {
                throw new IllegalStateException("bookings.csv: no customer with id " + row[1]);
            }
            if (showtime == null) {
                throw new IllegalStateException("bookings.csv: no showtime with id " + row[2]);
            }

            // Turn "A5;A6" back into the theater's Seat objects
            List<Seat> seats = new ArrayList<>();
            for (String seatId : row[3].split(";")) {
                Seat seat = null;
                for (Seat s : showtime.getTheater().getSeats()) {
                    if (s.getSeatId().equals(seatId)) {
                        seat = s;
                    }
                }
                if (seat == null) {
                    throw new IllegalStateException("bookings.csv: no seat " + seatId + " in "
                            + showtime.getTheater().getName());
                }
                seats.add(seat);
            }

            Booking booking = new Booking(row[0], customer, showtime, seats, Double.parseDouble(row[4]));
            booking.setStatus(BookingStatus.valueOf(row[5]));
            bookings.add(booking);
            customer.addBooking(booking);

            // Only confirmed bookings keep their seats taken
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                showtime.bookSeats(seats);
            }
        }
    }

    // Writes everything back to the CSV files, in the same format load() reads
    public void save() throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("id,title,genre,durationMinutes");
        for (Movie m : movies) {
            lines.add(m.getId() + "," + m.getTitle() + "," + m.getGenre() + "," + m.getDurationMinutes());
        }
        Files.write(dataFolder.resolve("movies.csv"), lines);

        lines = new ArrayList<>();
        lines.add("id,name");
        for (Theater t : theaters) {
            lines.add(t.getId() + "," + t.getName());
        }
        Files.write(dataFolder.resolve("theaters.csv"), lines);

        lines = new ArrayList<>();
        lines.add("id,movieId,theaterId,start,price");
        for (Showtime s : showtimes) {
            lines.add(s.getId() + "," + s.getMovie().getId() + "," + s.getTheater().getId() + ","
                    + s.getStart() + "," + String.format(Locale.US, "%.2f", s.getPrice()));
        }
        Files.write(dataFolder.resolve("showtimes.csv"), lines);

        lines = new ArrayList<>();
        lines.add("id,name,email,role");
        for (User u : users) {
            lines.add(u.getId() + "," + u.getName() + "," + u.getEmail() + "," + u.getRole());
        }
        Files.write(dataFolder.resolve("users.csv"), lines);

        lines = new ArrayList<>();
        lines.add("id,customerId,showtimeId,seatIds,totalPrice,status");
        for (Booking b : bookings) {
            String seatIds = "";
            for (Seat seat : b.getSeats()) {
                if (!seatIds.isEmpty()) {
                    seatIds += ";";
                }
                seatIds += seat.getSeatId();
            }
            lines.add(b.getId() + "," + b.getCustomer().getId() + "," + b.getShowtime().getId() + "," + seatIds + ","
                    + String.format(Locale.US, "%.2f", b.getTotalPrice()) + "," + b.getStatus());
        }
        Files.write(dataFolder.resolve("bookings.csv"), lines);
    }

    /**
     * Reads one CSV file and returns each row (after the header) split into columns.
     * Note: values can't contain commas, since we split on every comma.
     */
    private List<String[]> readCsv(String fileName, int expectedColumns) throws IOException {
        List<String> lines = Files.readAllLines(dataFolder.resolve(fileName));
        List<String[]> rows = new ArrayList<>();

        for (int i = 1; i < lines.size(); i++) {          // start at 1 to skip the header
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;                                  // ignore blank lines
            }
            String[] columns = line.split(",");
            if (columns.length != expectedColumns) {
                throw new IllegalStateException(fileName + " line " + (i + 1) + ": expected "
                        + expectedColumns + " columns but found " + columns.length);
            }
            for (int c = 0; c < columns.length; c++) {
                columns[c] = columns[c].trim();
            }
            rows.add(columns);
        }
        return rows;
    }
    public void addMovie(Movie item) throws IOException {
        movies.add(item);
        try { save(); } catch (IOException e) { movies.remove(item); throw e; }
    }

    public void removeMovie(String id) throws IOException {
        for (int i = 0; i < movies.size(); i++) {
            if (movies.get(i).getId().equals(id)) {
                Movie item = movies.remove(i);
                try { save(); } catch (IOException e) { movies.add(i, item); throw e; }
                return;
            }
        }
    }

    public void addShowtime(Showtime item) throws IOException {
        showtimes.add(item);
        try { save(); } catch (IOException e) { showtimes.remove(item); throw e; }
    }

    public void removeShowtime(String id) throws IOException {
        for (int i = 0; i < showtimes.size(); i++) {
            if (showtimes.get(i).getId().equals(id)) {
                Showtime item = showtimes.remove(i);
                try { save(); } catch (IOException e) { showtimes.add(i, item); throw e; }
                return;
            }
        }
    }

    public void addTheater(Theater item) throws IOException {
        theaters.add(item);
        try { save(); } catch (IOException e) { theaters.remove(item); throw e; }
    }

    public void removeTheater(String id) throws IOException {
        for (int i = 0; i < theaters.size(); i++) {
            if (theaters.get(i).getId().equals(id)) {
                Theater item = theaters.remove(i);
                try { save(); } catch (IOException e) { theaters.add(i, item); throw e; }
                return;
            }
        }
    }

}
