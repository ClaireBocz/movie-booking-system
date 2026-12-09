package moviebooking.ui;

import moviebooking.model.Movie;
import moviebooking.model.Showtime;
import moviebooking.service.ScheduleService;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The customer's window. Matches the CustomerMenu box in our class diagram.
 *
 * Tabs across the top are the menu choices:
 *   Browse          - movie list on the left, details + showtimes on the right
 *   Booking History - placeholder for now
 */
public class CustomerMenu {

    // Menu choices = tab positions
    public static final int BROWSE = 0;
    public static final int BOOKING_HISTORY = 1;

    // How dates and times are displayed, e.g. "Wed, Dec 9" and "7:30 PM"
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEE, MMM d");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a");

    private final ScheduleService scheduleService;

    // The window and its tabs
    private final JFrame frame = new JFrame("Movie Booking");
    private final JTabbedPane tabs = new JTabbedPane();

    // Left side of Browse: the list of movies.
    // A JList shows whatever is in its "model", so we change the model to change the list.
    private final DefaultListModel<Movie> movieModel = new DefaultListModel<>();
    private final JList<Movie> movieList = new JList<>(movieModel);

    // Right side of Browse: movie details and its showtimes
    private final JLabel titleLabel = new JLabel("Select a movie");
    private final JLabel infoLabel = new JLabel(" ");
    private final DefaultListModel<Showtime> showtimeModel = new DefaultListModel<>();
    private final JList<Showtime> showtimeList = new JList<>(showtimeModel);
    private final JButton selectSeatsButton = new JButton("Select Seats >");

    // Date dropdown: only lists dates the selected movie is showing
    private final DefaultComboBoxModel<LocalDate> dateModel = new DefaultComboBoxModel<>();
    private final JComboBox<LocalDate> dateBox = new JComboBox<>(dateModel);

    // All upcoming showtimes of the selected movie (the dropdown filters these by date)
    private List<Showtime> movieShowtimes = new ArrayList<>();

    public CustomerMenu(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;

        tabs.addTab("Browse", buildBrowseTab());
        tabs.addTab("Booking History", buildHistoryTab());

        // When the customer clicks a tab, treat it as a menu choice
        tabs.addChangeListener(e -> menuChoice(tabs.getSelectedIndex()));

        frame.add(tabs);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);   // center on screen
    }

    // Shows the window, starting on the Browse tab
    public void start() {
        menuChoice(BROWSE);
        frame.setVisible(true);
    }

    // Called when a tab is picked
    public void menuChoice(int choice) {
        if (choice == BROWSE) {
            showAllMovies(scheduleService.getAllMovies());
        }
        // BOOKING_HISTORY will be handled when booking history is built
    }

    // View Showtimes: called when the customer clicks a movie in the list
    public void selectMovie(Movie movie) {
        if (movie == null) {
            titleLabel.setText("Select a movie");
            infoLabel.setText(" ");
            showShowtimes(new ArrayList<>());
            return;
        }
        titleLabel.setText(movie.getTitle());
        infoLabel.setText(movie.getGenre() + "  |  " + movie.getDurationMinutes() + " min");
        showShowtimes(scheduleService.getShowtimes(movie));
    }

    // Fills the movie list on the left
    private void showAllMovies(List<Movie> movies) {
        movieModel.clear();
        for (Movie movie : movies) {
            movieModel.addElement(movie);
        }
    }

    // Fills the date dropdown with the days this movie is showing, then shows the first day
    private void showShowtimes(List<Showtime> showtimes) {
        movieShowtimes = showtimes;

        dateModel.removeAllElements();
        for (Showtime showtime : showtimes) {
            LocalDate date = showtime.getStart().toLocalDate();
            if (dateModel.getIndexOf(date) == -1) {      // add each date only once
                dateModel.addElement(date);
            }
        }
        dateBox.setEnabled(dateModel.getSize() > 0);

        if (dateModel.getSize() > 0) {
            dateBox.setSelectedIndex(0);                 // triggers showShowtimesOn(...)
        } else {
            showtimeModel.clear();
            if (movieList.getSelectedValue() != null) {  // a movie is picked but has no showtimes
                infoLabel.setText(infoLabel.getText() + "  |  No upcoming showtimes");
            }
        }
    }

    // Shows only the showtimes on the chosen date
    private void showShowtimesOn(LocalDate date) {
        showtimeModel.clear();
        if (date == null) {
            return;
        }
        for (Showtime showtime : movieShowtimes) {
            if (showtime.getStart().toLocalDate().equals(date)) {
                showtimeModel.addElement(showtime);
            }
        }
    }

    // ------------------------------------------------------------ layout

    private JPanel buildBrowseTab() {
        // Left: movie list. Clicking a movie calls selectMovie().
        movieList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        movieList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {          // ignore the "mouse still down" event
                selectMovie(movieList.getSelectedValue());
            }
        });
        JScrollPane movieScroll = new JScrollPane(movieList);
        movieScroll.setBorder(BorderFactory.createTitledBorder("Now Showing"));

        // Right top: title and info
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 22f));
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.add(titleLabel, BorderLayout.NORTH);
        header.add(infoLabel, BorderLayout.CENTER);

        // Right middle: date dropdown, then that day's showtimes ("7:30 PM - Theater 1 - $15.00")
        dateBox.setRenderer(new DateRenderer());
        dateBox.setEnabled(false);
        dateBox.addActionListener(e -> showShowtimesOn((LocalDate) dateBox.getSelectedItem()));
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dateRow.add(new JLabel("Date:  "));
        dateRow.add(dateBox);

        showtimeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        showtimeList.setCellRenderer(new ShowtimeRenderer());
        showtimeList.addListSelectionListener(e ->
                selectSeatsButton.setEnabled(showtimeList.getSelectedValue() != null));
        JScrollPane showtimeScroll = new JScrollPane(showtimeList);

        JPanel showtimePanel = new JPanel(new BorderLayout(0, 8));
        showtimePanel.setBorder(BorderFactory.createTitledBorder("Showtimes"));
        showtimePanel.add(dateRow, BorderLayout.NORTH);
        showtimePanel.add(showtimeScroll, BorderLayout.CENTER);

        // Right bottom: button to continue to seat selection
        selectSeatsButton.setEnabled(false);          // only on once a showtime is picked
        selectSeatsButton.addActionListener(e ->
                // TODO: teammate's Select Seats screen goes here
                JOptionPane.showMessageDialog(frame, "Seat selection is coming soon."));
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonRow.add(selectSeatsButton);

        JPanel details = new JPanel(new BorderLayout(0, 10));
        details.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        details.add(header, BorderLayout.NORTH);
        details.add(showtimePanel, BorderLayout.CENTER);
        details.add(buttonRow, BorderLayout.SOUTH);

        // Put left and right side by side
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, movieScroll, details);
        split.setDividerLocation(250);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("Booking history is coming soon.", SwingConstants.CENTER),
                BorderLayout.CENTER);
        return panel;
    }

    // Controls how each showtime looks in the list
    private static class ShowtimeRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            Showtime s = (Showtime) value;
            setText(s.getStart().format(TIME_FORMAT) + "   -   " + s.getTheater().getName()
                    + "   -   $" + String.format("%.2f", s.getPrice()));
            return this;
        }
    }

    // Controls how each date looks in the dropdown, e.g. "Wed, Dec 9"
    private static class DateRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof LocalDate date) {
                setText(date.format(DATE_FORMAT));
            }
            return this;
        }
    }
}
