package moviebooking.model;

/**
 * Someone who uses the app. Every user is either a Customer or an Admin,
 * so this class is abstract and only its subclasses get created.
 */
public abstract class User {

    private final String id;
    private final String name;
    private final String email;

    public User(String id, String name, String email) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("User id cannot be empty");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name cannot be empty");
        }

        this.id = id;
        this.name = name;
        this.email = email;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    // "Customer" or "Admin"
    public abstract String getRole();

    @Override
    public String toString() {
        return name + " (" + getRole() + ")";
    }
}
