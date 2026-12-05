package ui;

import model.Ride;
import model.User;
import service.RideService;
import utils.Validation;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Consumer;

/** Form for publishing a new ride. The same form is reused to edit an existing ride. */
public class OfferRidePanel extends JPanel {

    private final RideService service;
    private final Consumer<String> navigate;

    private final JLabel titleLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel();
    private final JTextField driverNameField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField fromField = new JTextField();
    private final JTextField toField = new JTextField();
    private final JTextField dateField = new JTextField();
    private final JTextField timeField = new JTextField();
    private final JTextField seatsField = new JTextField();
    private final JTextField fareField = new JTextField();
    private final JTextArea notesArea = new JTextArea(3, 20);
    private final UIHelper.RoundedButton submitButton = UIHelper.primaryButton("Publish Ride");
    private final UIHelper.RoundedButton resetButton = UIHelper.secondaryButton("Clear Form");

    /** The ride being edited, or null when the form is creating a new ride. */
    private Ride editingRide;
    /** Student the form was last filled for, so switching students resets the form. */
    private String formOwnerId = "";

    public OfferRidePanel(RideService service, Consumer<String> navigate) {
        this.service = service;
        this.navigate = navigate;
        UIHelper.stylePage(this);

        titleLabel.setFont(UIHelper.TITLE_FONT);
        titleLabel.setForeground(UIHelper.TEXT);
        subtitleLabel.setFont(UIHelper.BODY_FONT);
        subtitleLabel.setForeground(UIHelper.MUTED);
        add(UIHelper.pageHeader(titleLabel, subtitleLabel), BorderLayout.NORTH);

        for (JTextField f : new JTextField[]{driverNameField, phoneField, fromField, toField,
                dateField, timeField, seatsField, fareField}) {
            UIHelper.styleField(f);
        }
        UIHelper.styleField(notesArea);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);

        JPanel fields = new JPanel(new GridLayout(4, 2, 18, 14));
        fields.setOpaque(false);
        fields.add(UIHelper.fieldBlock("Driver name", driverNameField));
        fields.add(UIHelper.fieldBlock("Contact number", phoneField));
        fields.add(UIHelper.fieldBlock("Starting location", fromField));
        fields.add(UIHelper.fieldBlock("Destination", toField));
        fields.add(UIHelper.fieldBlock("Travel date (yyyy-MM-dd)", dateField));
        fields.add(UIHelper.fieldBlock("Departure time (HH:mm, 24-hour)", timeField));
        fields.add(UIHelper.fieldBlock("Available seats (1-" + Validation.MAX_SEATS + ")", seatsField));
        fields.add(UIHelper.fieldBlock("Cost per seat", fareField));

        JPanel lower = new JPanel(new BorderLayout(0, 16));
        lower.setOpaque(false);
        lower.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        lower.add(UIHelper.fieldBlock("Additional information (optional)", notesArea), BorderLayout.CENTER);
        lower.add(UIHelper.buttonRow(submitButton, resetButton), BorderLayout.SOUTH);

        UIHelper.RoundedPanel card = UIHelper.card(new BorderLayout());
        card.add(fields, BorderLayout.NORTH);
        card.add(lower, BorderLayout.CENTER);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(holder);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        submitButton.addActionListener(e -> submit());
        resetButton.addActionListener(e -> clearForm());
        clearForm();
    }

    public void refresh() {
        if (!formOwnerId.equals(service.getCurrentUser().getStudentId())) {
            clearForm();
        }
    }

    /** Switches the form to "edit" mode and fills it with the ride's current details. */
    public void startEdit(Ride ride) {
        editingRide = ride;
        formOwnerId = service.getCurrentUser().getStudentId();
        driverNameField.setText(ride.getDriverName());
        phoneField.setText(ride.getDriverPhone());
        fromField.setText(ride.getStartLocation());
        toField.setText(ride.getDestination());
        dateField.setText(ride.getDate().toString());
        timeField.setText(ride.getTime().toString());
        seatsField.setText(String.valueOf(ride.getTotalSeats()));
        fareField.setText(UIHelper.money(ride.getFare()));
        notesArea.setText(ride.getNotes());
        updateMode();
    }

    /** Empties the form (driver name and phone come from the profile) and returns to "new ride" mode. */
    private void clearForm() {
        editingRide = null;
        User user = service.getCurrentUser();
        formOwnerId = user.getStudentId();
        driverNameField.setText(user.getName());
        phoneField.setText(user.getPhone());
        fromField.setText("");
        toField.setText("");
        dateField.setText("");
        timeField.setText("");
        seatsField.setText("");
        fareField.setText("");
        notesArea.setText("");
        updateMode();
    }

    private void updateMode() {
        boolean editing = editingRide != null;
        titleLabel.setText(editing ? "Edit Ride #" + editingRide.getId() : "Offer a Ride");
        subtitleLabel.setText(editing
                ? "Change the details below and save."
                : "Share your trip and let other students join you.");
        submitButton.setText(editing ? "Save Changes" : "Publish Ride");
        resetButton.setText(editing ? "Cancel Editing" : "Clear Form");
    }

    private void submit() {
        String name = driverNameField.getText().trim();
        String phone = phoneField.getText().trim();
        String from = fromField.getText().trim();
        String to = toField.getText().trim();
        String dateText = dateField.getText().trim();
        String timeText = timeField.getText().trim();
        String seatsText = seatsField.getText().trim();
        String fareText = fareField.getText().trim();

        if (Validation.isBlank(name) || Validation.isBlank(phone) || Validation.isBlank(from)
                || Validation.isBlank(to) || Validation.isBlank(dateText) || Validation.isBlank(timeText)
                || Validation.isBlank(seatsText) || Validation.isBlank(fareText)) {
            UIHelper.error(this, "Please fill in all fields. Only additional information is optional.");
            return;
        }
        if (!Validation.isValidPhone(phone)) {
            UIHelper.error(this, "Please enter a valid contact number (7-15 digits, for example 01712345678).");
            return;
        }
        if (from.equalsIgnoreCase(to)) {
            UIHelper.error(this, "The starting location and destination must be different.");
            return;
        }
        LocalDate date = Validation.parseDate(dateText);
        if (date == null) {
            UIHelper.error(this, "Please enter a real date as yyyy-MM-dd, for example 2026-12-05.");
            return;
        }
        LocalTime time = Validation.parseTime(timeText);
        if (time == null) {
            UIHelper.error(this, "Please enter the time as HH:mm in 24-hour format, for example 08:30.");
            return;
        }
        int seats = Validation.parseSeats(seatsText);
        if (seats < 0) {
            UIHelper.error(this, "Seats must be a whole number from 1 to " + Validation.MAX_SEATS + ".");
            return;
        }
        double fare = Validation.parseFare(fareText);
        if (fare < 0) {
            UIHelper.error(this, "The cost per seat must be a number that is 0 or more.");
            return;
        }
        boolean timeChanged = editingRide == null
                || !date.equals(editingRide.getDate()) || !time.equals(editingRide.getTime());
        if (timeChanged && LocalDateTime.of(date, time).isBefore(LocalDateTime.now())) {
            UIHelper.error(this, "The departure date and time must be in the future.");
            return;
        }

        User driver = service.getCurrentUser();
        Ride ride = new Ride(editingRide == null ? 0 : editingRide.getId(), driver.getStudentId(),
                name, phone, from, to, date, time, seats, seats, fare,
                notesArea.getText().trim(), Ride.Status.ACTIVE);

        boolean editing = editingRide != null;
        String error = editing ? service.updateRide(ride) : service.createRide(ride);
        if (error != null) {
            UIHelper.error(this, error);
            return;
        }
        UIHelper.info(this, editing ? "Your ride was updated." : "Your ride was published!");
        clearForm();
        navigate.accept(MainFrame.MY_RIDES);
    }
}
