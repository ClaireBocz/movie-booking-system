package moviebooking.model;

/**
 * A user who manages movies, showtimes and theaters.
 */
public class Admin extends User {

    public Admin(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public String getRole() {
        return "Admin";
    }
}
