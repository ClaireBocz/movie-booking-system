package moviebooking;

import moviebooking.data.DataStore;
import moviebooking.model.Customer;
import moviebooking.model.Admin;
import moviebooking.ui.AdminMenu;
import moviebooking.model.User;
import moviebooking.service.BookingService;
import moviebooking.service.ScheduleService;
import moviebooking.ui.CustomerMenu;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Starts the app: loads the data, creates the services, opens the window.
 */
public class Main {

    public static void main(String[] args) {
        // Swing windows must be created on Swing's own thread
        SwingUtilities.invokeLater(() -> {
            DataStore ds = new DataStore("data");   // the one shared DataStore
            try {
                ds.load();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Could not load data:\n" + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            ScheduleService scheduleService = new ScheduleService(ds);
            BookingService bookingService = new BookingService(ds);

            User user = selectUser(ds);
            if (user == null) {
                return;   // closed the dialog, so just quit
            }
            if (user instanceof Customer) {
                new CustomerMenu((Customer) user, scheduleService, bookingService).start();
            } else {
                // Open the admin dashboard
                new AdminMenu((Admin) user, scheduleService).start();
            }
        });
    }

    // No passwords: the mock users from users.csv are listed and you pick one
    private static User selectUser(DataStore ds) {
        Object[] users = ds.getUsers().toArray();
        if (users.length == 0) {
            JOptionPane.showMessageDialog(null, "There are no users in users.csv.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return null;
        }
        return (User) JOptionPane.showInputDialog(null, "Who is using the system?", "Movie Booking",
                JOptionPane.QUESTION_MESSAGE, null, users, users[0]);
    }
}
