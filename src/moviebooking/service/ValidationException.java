package moviebooking.service;

/**
 * Thrown by the services when the user tries to do something that isn't allowed,
 * like booking a seat that is already taken. The message is shown to the user.
 */
public class ValidationException extends Exception {

    public ValidationException(String message) {
        super(message);
    }
}
