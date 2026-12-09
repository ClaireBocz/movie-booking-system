package moviebooking.model;

/**
 * A movie that the theater can show.
 * Matches the Movie box in our class diagram.
 */
public class Movie {

    // Fields are private so other classes can't change them directly (encapsulation)
    private final String id;
    private final String title;
    private final String genre;
    private final int durationMinutes;

    public Movie(String id, String title, String genre, int durationMinutes) {
        // Validation: refuse to create a Movie with bad data
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Movie id cannot be empty");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Movie title cannot be empty");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be a positive number of minutes");
        }

        this.id = id;
        this.title = title;
        this.genre = genre;
        this.durationMinutes = durationMinutes;
    }

    // Getters: the only way other classes can read the fields
    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getGenre() {
        return genre;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    // Controls how a Movie is displayed, e.g. in a list on the screen
    @Override
    public String toString() {
        return title;
    }
}
