package moviebooking.ui;

import moviebooking.model.Booking;
import moviebooking.model.BookingStatus;
import moviebooking.model.Customer;
import moviebooking.model.Movie;
import moviebooking.model.Seat;
import moviebooking.model.Showtime;
import moviebooking.service.BookingService;
import moviebooking.service.ScheduleService;
import moviebooking.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JDialog;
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
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The customer's window. Matches the CustomerMenu box in our class diagram.
 *
 * Tabs across the top are the menu choices:
 *   Browse          - movie list on the left, details + showtimes on the right
 *   Booking History - table of the customer's bookings
 *
 * Picking a showtime and clicking "Select Seats" opens the seat map,
 * where the customer picks seats and books them.
 */
public class CustomerMenu {

    // Menu choices = tab positions
    public static final int BROWSE = 0;
    public static final int BOOKING_HISTORY = 1;

    // How dates and times are displayed, e.g. "Wed, Dec 9" and "7:30 PM"
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEE, MMM d");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a");

    // Seat colors on the seat map
    private static final Color OPEN_COLOR = new Color(230, 230, 230);
    private static final Color TAKEN_COLOR = new Color(150, 150, 150);
    private static final Color SELECTED_COLOR = new Color(76, 175, 80);

    private final Customer customer;
    private final ScheduleService scheduleService;
    private final BookingService bookingService;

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

    // Seat selection: the showtime being booked and the seats picked so far
    private Showtime selectedShowtime;
    private final List<Seat> selectedSeats = new ArrayList<>();
    private JDialog seatDialog;
    private final Map<Seat, JButton> seatButtons = new HashMap<>();
    private final JLabel seatSummaryLabel = new JLabel(" ");

    // Booking History tab: one row per booking, newest first
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new String[] {"Booking", "Movie", "Date", "Time", "Theater", "Seats", "Total", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;   // the table is only for viewing
        }
    };
    private final JTable historyTable = new JTable(historyModel);
    private final JLabel historyInfoLabel = new JLabel(" ");
    private final JButton bookButton = new JButton("Book Seats");

    // Cancel Booking: the bookings in the same order as the table rows,
    // so row number i in the table is shownBookings.get(i)
    private List<Booking> shownBookings = new ArrayList<>();
    private final JButton cancelButton = new JButton("Cancel Booking");

    public CustomerMenu(Customer customer, ScheduleService scheduleService, BookingService bookingService) {
        this.customer = customer;
        this.scheduleService = scheduleService;
        this.bookingService = bookingService;
        frame.setTitle("Movie Booking - " + customer.getName());
        bookButton.addActionListener(e -> bookSeats());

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
        } else if (choice == BOOKING_HISTORY) {
            showBookings(bookingService.getBookingHistory(customer));
        }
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

    // Select Seats: opens the seat map for the chosen showtime
    public void selectShowtime(Showtime showtime) {
        if (showtime == null) {
            return;
        }
        if (showtime.hasStarted()) {
            JOptionPane.showMessageDialog(frame, "This showtime has already started.",
                    "Select Seats", JOptionPane.WARNING_MESSAGE);
            return;
        }

        selectedShowtime = showtime;
        selectedSeats.clear();

        List<Seat> available = scheduleService.getAvailableSeats(showtime);
        if (available.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Sorry, this showtime is sold out.",
                    "Select Seats", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        seatDialog = new JDialog(frame, "Select Seats", true);   // true = blocks the main window until closed
        showSeatMap(available);
        seatDialog.pack();
        seatDialog.setLocationRelativeTo(frame);
        seatDialog.setVisible(true);
    }

    // Clicking an open seat adds it to the selection
    public void selectOpenSeat(Seat seat) {
        if (!selectedSeats.contains(seat)) {
            selectedSeats.add(seat);
        }
        highlightSeat(seat);
    }

    // Book Seats: asks to confirm, then sends the booking to BookingService
    public void bookSeats() {
        if (selectedSeats.isEmpty()) {
            JOptionPane.showMessageDialog(seatDialog, "Please select at least one seat.",
                    "Book Seats", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double total = selectedShowtime.getPrice() * selectedSeats.size();
        String summary = "Movie:   " + selectedShowtime.getMovie().getTitle() + "\n"
                + "Time:    " + selectedShowtime.getStart().format(DATE_FORMAT) + ", "
                + selectedShowtime.getStart().format(TIME_FORMAT) + "\n"
                + "Theater: " + selectedShowtime.getTheater().getName() + "\n"
                + "Seats:   " + seatNames(selectedSeats) + "\n"
                + "Total:   $" + String.format("%.2f", total);
        int answer = JOptionPane.showConfirmDialog(seatDialog, summary + "\n\nConfirm this booking?",
                "Confirm Booking", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Booking booking = bookingService.bookSeats(customer, selectedShowtime, selectedSeats);
            JOptionPane.showMessageDialog(seatDialog, "Booking confirmed!\nYour booking ID is "
                    + booking.getId() + ".\n\n" + summary, "Booked", JOptionPane.INFORMATION_MESSAGE);
            seatDialog.dispose();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(seatDialog, ex.getMessage(), "Booking failed",
                    JOptionPane.ERROR_MESSAGE);
            if (selectedShowtime.hasStarted()) {
                seatDialog.dispose();
                return;
            }
            // the seats may have changed, so start over with a fresh map
            selectedSeats.clear();
            showSeatMap(scheduleService.getAvailableSeats(selectedShowtime));
        }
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

    // Fills the Booking History table, newest booking at the top
    private void showBookings(List<Booking> bookings) {
        List<Booking> newestFirst = new ArrayList<>(bookings);
        Collections.reverse(newestFirst);
        // Group them: upcoming first, then past, then cancelled at the bottom.
        // (Java's sort keeps the newest-first order inside each group.)
        newestFirst.sort(Comparator.comparingInt(CustomerMenu::historyGroup));
        shownBookings = newestFirst;   // remember which booking is in which row

        historyModel.setRowCount(0);
        for (Booking b : newestFirst) {
            Showtime s = b.getShowtime();
            String status;
            if (b.getStatus() == BookingStatus.CANCELLED) {
                status = "Cancelled";
            } else if (s.hasStarted()) {
                status = "Confirmed (past)";
            } else {
                status = "Confirmed";
            }
            historyModel.addRow(new Object[] {
                    b.getId(), s.getMovie().getTitle(), s.getStart().format(DATE_FORMAT),
                    s.getStart().format(TIME_FORMAT), s.getTheater().getName(), seatNames(b.getSeats()),
                    "$" + String.format("%.2f", b.getTotalPrice()), status});
        }

        if (newestFirst.isEmpty()) {
            historyInfoLabel.setText("You have no bookings yet.");
        } else {
            historyInfoLabel.setText(newestFirst.size() + " booking(s)");
        }
        updateCancelButton();   // the table was redrawn, so nothing is selected anymore
    }

    // Cancel Booking: asks "are you sure?", then cancels through BookingService
    public void cancelBooking(Booking booking) {
        if (booking == null) {
            return;
        }
        Showtime s = booking.getShowtime();
        String summary = s.getMovie().getTitle() + "\n"
                + s.getStart().format(DATE_FORMAT) + " at " + s.getStart().format(TIME_FORMAT) + "\n"
                + "Seats: " + seatNames(booking.getSeats()) + "\n"
                + "Total: $" + String.format("%.2f", booking.getTotalPrice());

        int answer = JOptionPane.showConfirmDialog(frame,
                "Cancel booking " + booking.getId() + "?\n\n" + summary,
                "Cancel Booking", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;   // they changed their mind
        }

        try {
            bookingService.cancelBooking(customer, booking);
            showBookingCancelled(booking);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(frame, ex.getMessage(), "Could not cancel",
                    JOptionPane.ERROR_MESSAGE);
        }
        showBookings(bookingService.getBookingHistory(customer));   // refresh the table
    }

    private void showBookingCancelled(Booking booking) {
        JOptionPane.showMessageDialog(frame, "Booking " + booking.getId() + " has been cancelled.\n"
                + "Your seats have been released.", "Booking Cancelled", JOptionPane.INFORMATION_MESSAGE);
    }

    // The booking in the selected table row, or null if no row is selected
    private Booking getSelectedBooking() {
        int row = historyTable.getSelectedRow();
        if (row < 0 || row >= shownBookings.size()) {
            return null;
        }
        return shownBookings.get(row);
    }

    // Which group a booking is in on the history table: 0 = upcoming, 1 = past, 2 = cancelled
    private static int historyGroup(Booking b) {
        if (b.getStatus() == BookingStatus.CANCELLED) {
            return 2;
        }
        if (b.getShowtime().hasStarted()) {
            return 1;
        }
        return 0;
    }

    // The button only works for upcoming, confirmed bookings
    private void updateCancelButton() {
        Booking b = getSelectedBooking();
        cancelButton.setEnabled(b != null
                && b.getStatus() == BookingStatus.CONFIRMED
                && !b.getShowtime().hasStarted());
    }

    // Builds the seat map: open seats can be clicked, taken seats are grayed out
    private void showSeatMap(List<Seat> availableSeats) {
        seatButtons.clear();

        JLabel screen = new JLabel("SCREEN", SwingConstants.CENTER);
        screen.setOpaque(true);
        screen.setBackground(Color.DARK_GRAY);
        screen.setForeground(Color.WHITE);
        screen.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));

        JLabel heading = new JLabel(selectedShowtime.getMovie().getTitle() + "  |  "
                + selectedShowtime.getStart().format(DATE_FORMAT) + ", "
                + selectedShowtime.getStart().format(TIME_FORMAT) + "  |  "
                + selectedShowtime.getTheater().getName() + "  |  $"
                + String.format("%.2f", selectedShowtime.getPrice()) + " per seat", SwingConstants.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(heading, BorderLayout.NORTH);
        top.add(screen, BorderLayout.SOUTH);

        // One button per seat, in the same order the theater creates them (A1..A10, B1..B10, ...)
        List<Seat> allSeats = selectedShowtime.getTheater().getSeats();
        int seatsPerRow = 0;
        for (Seat seat : allSeats) {
            if (seat.getRow() == allSeats.get(0).getRow()) {
                seatsPerRow++;
            }
        }
        JPanel grid = new JPanel(new GridLayout(0, seatsPerRow, 4, 4));
        for (Seat seat : allSeats) {
            JButton button = new JButton(seat.getSeatId());
            button.setFont(button.getFont().deriveFont(11f));
            button.setPreferredSize(new Dimension(52, 32));
            button.setMargin(new Insets(2, 2, 2, 2));
            // draw our own background color, otherwise the look and feel (especially on Mac) ignores it
            button.setContentAreaFilled(false);
            button.setOpaque(true);
            button.setBorder(BorderFactory.createLineBorder(Color.GRAY));
            if (availableSeats.contains(seat)) {
                button.setBackground(OPEN_COLOR);
                // clicking a seat again unselects it
                button.addActionListener(e -> {
                    if (selectedSeats.contains(seat)) {
                        selectedSeats.remove(seat);
                        highlightSeat(seat);
                    } else {
                        selectOpenSeat(seat);
                    }
                });
            } else {
                button.setBackground(TAKEN_COLOR);
                button.setEnabled(false);
                button.setToolTipText("Taken");
            }
            seatButtons.put(seat, button);
            grid.add(button);
        }

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        legend.add(legendItem(OPEN_COLOR, "Open"));
        legend.add(legendItem(SELECTED_COLOR, "Selected"));
        legend.add(legendItem(TAKEN_COLOR, "Taken"));

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> seatDialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(backButton);
        buttons.add(bookButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(legend, BorderLayout.NORTH);
        bottom.add(seatSummaryLabel, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(top, BorderLayout.NORTH);
        content.add(grid, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);

        seatDialog.setContentPane(content);
        updateSeatSummary();
        seatDialog.revalidate();
        seatDialog.repaint();
    }

    // Colors a seat green if it is selected, gray-white if not, and updates the total
    private void highlightSeat(Seat seat) {
        JButton button = seatButtons.get(seat);
        if (button != null) {
            boolean selected = selectedSeats.contains(seat);
            button.setBackground(selected ? SELECTED_COLOR : OPEN_COLOR);
            button.setForeground(selected ? Color.WHITE : Color.BLACK);
        }
        updateSeatSummary();
    }

    // "Selected: A5, A6   Total: $30.00"
    private void updateSeatSummary() {
        if (selectedSeats.isEmpty()) {
            seatSummaryLabel.setText("Click the seats you want.");
            bookButton.setEnabled(false);
        } else {
            double total = selectedShowtime.getPrice() * selectedSeats.size();
            seatSummaryLabel.setText("Selected: " + seatNames(selectedSeats)
                    + "      Total: $" + String.format("%.2f", total));
            bookButton.setEnabled(true);
        }
    }

    private String seatNames(List<Seat> seats) {
        List<String> names = new ArrayList<>();
        for (Seat seat : seats) {
            names.add(seat.getSeatId());
        }
        return String.join(", ", names);
    }

    private JPanel legendItem(Color color, String text) {
        JLabel box = new JLabel("    ");
        box.setOpaque(true);
        box.setBackground(color);
        box.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        item.add(box);
        item.add(new JLabel(text));
        return item;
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
        selectSeatsButton.addActionListener(e -> selectShowtime(showtimeList.getSelectedValue()));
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
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.getTableHeader().setReorderingAllowed(false);
        historyTable.setRowHeight(24);
        historyTable.setDefaultRenderer(Object.class, new HistoryRowRenderer());

        // Clicking a row turns the Cancel button on or off
        historyTable.getSelectionModel().addListSelectionListener(e -> updateCancelButton());
        cancelButton.setEnabled(false);
        cancelButton.addActionListener(e -> cancelBooking(getSelectedBooking()));

        // Bottom row: "3 booking(s)" on the left, Cancel Booking button on the right
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(historyInfoLabel, BorderLayout.WEST);
        bottom.add(cancelButton, BorderLayout.EAST);

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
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

    // Controls how each cell in the history table looks:
    // cancelled rows are gray and italic, and the Status column is colored
    private class HistoryRowRenderer extends DefaultTableCellRenderer {
        private static final Color GREEN = new Color(0, 130, 60);
        private static final Color RED = new Color(190, 30, 30);

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            // Start from the normal look, then change it below
            setFont(table.getFont());
            if (!isSelected) {
                setForeground(table.getForeground());
            }
            if (row >= shownBookings.size()) {
                return this;
            }

            int group = historyGroup(shownBookings.get(row));
            boolean isStatusColumn = table.getColumnName(column).equals("Status");

            if (group == 2) {                                   // cancelled
                setFont(table.getFont().deriveFont(Font.ITALIC));
            }
            if (isStatusColumn) {
                setFont(getFont().deriveFont(getFont().getStyle() | Font.BOLD));
            }
            if (!isSelected) {                                  // keep the normal highlight when selected
                if (isStatusColumn && group == 0) {
                    setForeground(GREEN);
                } else if (isStatusColumn && group == 2) {
                    setForeground(RED);
                } else if (group != 0) {
                    setForeground(Color.GRAY);                  // past and cancelled rows fade out
                }
            }
            return this;
        }
    }
}
