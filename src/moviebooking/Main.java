package moviebooking;

import moviebooking.data.DataStore;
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
            new CustomerMenu(scheduleService).start();
        });
    }
}
