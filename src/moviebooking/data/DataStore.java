package moviebooking.data;

import moviebooking.model.Movie;
import moviebooking.model.Showtime;
import moviebooking.model.Theater;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the app's data from CSV files in the data folder.
 * Matches the DataStore box in our class diagram.
 *
 * Each CSV file has a header line, then one row per item:
 *   movies.csv     id,title,genre,durationMinutes
 *   theaters.csv   id,name
 *   showtimes.csv  id,movieId,theaterId,start,price   (start looks like 2026-12-09T19:30)
 *
 * Users and bookings will be added for the booking history feature.
 */
public class DataStore {

    private final Path dataFolder;

    private final List<Movie> movies = new ArrayList<>();
    private final List<Theater> theaters = new ArrayList<>();
    private final List<Showtime> showtimes = new ArrayList<>();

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

    // Reads all the CSV files. Throws an error naming the file and line if a row is bad.
    public void load() throws IOException {
        movies.clear();
        theaters.clear();
        showtimes.clear();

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
    }

    // Placeholder: writing the files back is needed once bookings can change
    public void save() {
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
}
