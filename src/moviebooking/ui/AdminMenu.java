package moviebooking.ui;

import moviebooking.model.*;
import moviebooking.service.ScheduleService;
import moviebooking.service.ValidationException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class AdminMenu {
    private final Admin admin;
    private final ScheduleService scheduleService;
    private final JFrame frame = new JFrame();
    private final JTabbedPane tabs = new JTabbedPane();
    private final DefaultTableModel movies = model("ID", "Title", "Genre", "Duration (min)");
    private final DefaultTableModel showtimes = model("ID", "Movie", "Theater", "Start", "Price");
    private final DefaultTableModel theaters = model("ID", "Name", "Capacity");
    private final JTable movieTable = new JTable(movies);
    private final JTable showtimeTable = new JTable(showtimes);
    private final JTable theaterTable = new JTable(theaters);

    public AdminMenu(Admin admin, ScheduleService scheduleService) {
        this.admin = admin;
        this.scheduleService = scheduleService;
        frame.setTitle("Movie Booking - Admin - " + admin.getName());
        tabs.addTab("Movies", panel(movieTable, "Movie", this::addMovie, this::removeMovie));
        tabs.addTab("Showtimes", panel(showtimeTable, "Showtime", this::addShowtime, this::removeShowtime));
        tabs.addTab("Theaters", panel(theaterTable, "Theater", this::addTheater, this::removeTheater));
        tabs.addChangeListener(e -> menuChoice(tabs.getSelectedIndex()));
        frame.add(tabs);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);
    }

    public void start() { menuChoice(0); frame.setVisible(true); }
    public void menuChoice(int choice) { refresh(); }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }
    private JPanel panel(JTable table, String name, Runnable add, Runnable remove) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton a = new JButton("Add " + name), r = new JButton("Remove Selected");
        a.addActionListener(e -> add.run()); r.addActionListener(e -> remove.run());
        buttons.add(a); buttons.add(r); panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }
    private void refresh() {
        movies.setRowCount(0); showtimes.setRowCount(0); theaters.setRowCount(0);
        for (Movie m : scheduleService.getAllMovies()) movies.addRow(new Object[]{m.getId(), m.getTitle(), m.getGenre(), m.getDurationMinutes()});
        for (Showtime s : scheduleService.getAllShowtimes()) showtimes.addRow(new Object[]{s.getId(), s.getMovie().getTitle(), s.getTheater().getName(), s.getStart(), String.format("$%.2f", s.getPrice())});
        for (Theater t : scheduleService.getAllTheaters()) theaters.addRow(new Object[]{t.getId(), t.getName(), t.getSeats().size()});
    }
    private boolean form(String title, String[] labels, JComponent... fields) {
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 8));
        for (int i = 0; i < labels.length; i++) { p.add(new JLabel(labels[i])); p.add(fields[i]); }
        return JOptionPane.showConfirmDialog(frame, p, title, JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }
    private void error(String message) { JOptionPane.showMessageDialog(frame, message, "Error", JOptionPane.ERROR_MESSAGE); }
    private String text(JTextField f) { return f.getText().trim(); }

    public void addMovie() {
        JTextField id = new JTextField(15), title = new JTextField(), genre = new JTextField(), duration = new JTextField();
        if (!form("Add Movie", new String[]{"ID (e.g. M5)", "Title", "Genre", "Duration (minutes)"}, id, title, genre, duration)) return;
        try {
            scheduleService.addMovie(new Movie(text(id), text(title), text(genre), Integer.parseInt(text(duration))));
            refresh();
        } catch (NumberFormatException e) { error("Duration must be a whole number."); }
          catch (IllegalArgumentException | ValidationException e) { error(e.getMessage()); }
    }
    public void addTheater() {
        JTextField id = new JTextField(15), name = new JTextField();
        if (!form("Add Theater", new String[]{"ID (e.g. T3)", "Name"}, id, name)) return;
        try { scheduleService.addTheater(new Theater(text(id), text(name))); refresh(); }
        catch (IllegalArgumentException | ValidationException e) { error(e.getMessage()); }
    }
    public void addShowtime() {
        JComboBox<Movie> movie = new JComboBox<>(scheduleService.getAllMovies().toArray(new Movie[0]));
        JComboBox<Theater> theater = new JComboBox<>(scheduleService.getAllTheaters().toArray(new Theater[0]));
        if (movie.getItemCount() == 0 || theater.getItemCount() == 0) { error("Add a movie and theater first."); return; }
        JTextField id = new JTextField(18), start = new JTextField(), price = new JTextField();
        if (!form("Add Showtime", new String[]{"ID (e.g. S10)", "Movie", "Theater", "Start (YYYY-MM-DDTHH:MM)", "Price"}, id, movie, theater, start, price)) return;
        try {
            scheduleService.addShowtime(new Showtime(text(id), (Movie) movie.getSelectedItem(), (Theater) theater.getSelectedItem(), LocalDateTime.parse(text(start)), Double.parseDouble(text(price))));
            refresh();
        } catch (DateTimeParseException e) { error("Use a date and time like 2026-12-20T19:30."); }
          catch (NumberFormatException e) { error("Enter a valid numeric price."); }
          catch (IllegalArgumentException | ValidationException e) { error(e.getMessage()); }
    }
    @FunctionalInterface private interface Removal { void run(String id) throws ValidationException; }
    private void remove(JTable table, Removal action) {
        int row = table.getSelectedRow();
        if (row < 0) { error("Select a row first."); return; }
        String id = table.getValueAt(row, 0).toString();
        if (JOptionPane.showConfirmDialog(frame, "Remove " + id + "?", "Confirm removal", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { action.run(id); refresh(); } catch (ValidationException e) { error(e.getMessage()); }
    }
    public void removeMovie() { remove(movieTable, scheduleService::removeMovie); }
    public void removeShowtime() { remove(showtimeTable, scheduleService::removeShowtime); }
    public void removeTheater() { remove(theaterTable, scheduleService::removeTheater); }
}
