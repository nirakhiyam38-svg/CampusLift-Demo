package ui;

import model.Ride;
import service.RideService;
import utils.Validation;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Search, filter and request available rides. */
public class FindRidesPanel extends JPanel {

    private final RideService service;
    private final JTextField destinationField = new JTextField();
    private final JTextField dateField = new JTextField();
    private final DefaultTableModel model = UIHelper.readOnlyModel(
            "Date", "Time", "Pickup", "Destination", "Seats", "Fare", "Driver", "Contact");
    private final JTable table = UIHelper.createTable(model);
    private final JLabel countLabel = UIHelper.label(" ", UIHelper.HEADING_FONT, UIHelper.TEXT);
    private final JLabel detailsLabel = UIHelper.label(" ", UIHelper.BODY_FONT, UIHelper.MUTED);

    /** The rides currently shown, in the same order as the table rows. */
    private List<Ride> shownRides = new ArrayList<>();

    public FindRidesPanel(RideService service) {
        this.service = service;
        UIHelper.stylePage(this);
        add(UIHelper.pageHeader("Find Rides", "Search available rides and send a request to the driver."),
                BorderLayout.NORTH);

        UIHelper.styleField(destinationField);
        UIHelper.styleField(dateField);
        destinationField.addActionListener(e -> search(false));
        dateField.addActionListener(e -> search(false));

        JPanel inputs = new JPanel(new GridLayout(1, 2, 16, 0));
        inputs.setOpaque(false);
        inputs.add(UIHelper.fieldBlock("Destination", destinationField));
        inputs.add(UIHelper.fieldBlock("Date (yyyy-MM-dd)", dateField));

        UIHelper.RoundedButton searchButton = UIHelper.primaryButton("Search");
        UIHelper.RoundedButton resetButton = UIHelper.secondaryButton("Reset");
        searchButton.addActionListener(e -> search(false));
        resetButton.addActionListener(e -> {
            destinationField.setText("");
            dateField.setText("");
            search(false);
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(searchButton);
        buttons.add(resetButton);
        JPanel buttonHolder = new JPanel(new BorderLayout());
        buttonHolder.setOpaque(false);
        buttonHolder.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));
        buttonHolder.add(buttons, BorderLayout.SOUTH);

        UIHelper.RoundedPanel filterCard = UIHelper.card(new BorderLayout());
        filterCard.add(inputs, BorderLayout.CENTER);
        filterCard.add(buttonHolder, BorderLayout.EAST);

        UIHelper.setColumnWidths(table, 90, 60, 150, 150, 70, 70, 140, 110);
        UIHelper.RoundedButton requestButton = UIHelper.primaryButton("Request to Join");
        requestButton.addActionListener(e -> requestSelectedRide());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showDetails();
        });

        JPanel bottom = new JPanel(new BorderLayout(12, 0));
        bottom.setOpaque(false);
        bottom.add(detailsLabel, BorderLayout.CENTER);
        bottom.add(requestButton, BorderLayout.EAST);

        UIHelper.RoundedPanel resultsCard = UIHelper.card(new BorderLayout(0, 12));
        resultsCard.add(countLabel, BorderLayout.NORTH);
        resultsCard.add(UIHelper.scroll(table), BorderLayout.CENTER);
        resultsCard.add(bottom, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(filterCard, BorderLayout.NORTH);
        center.add(resultsCard, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    public void refresh() {
        search(true);
    }

    /** Loads matching rides into the table. When quiet is true a bad date is ignored without a message. */
    private void search(boolean quiet) {
        LocalDate date = null;
        String dateText = dateField.getText().trim();
        if (!dateText.isEmpty()) {
            date = Validation.parseDate(dateText);
            if (date == null && !quiet) {
                UIHelper.error(this, "Please enter the date as yyyy-MM-dd, for example 2026-12-05.");
                return;
            }
        }

        shownRides = service.searchAvailableRides(destinationField.getText(), date);
        String me = service.getCurrentUser().getStudentId();
        model.setRowCount(0);
        for (Ride ride : shownRides) {
            String seats = ride.isFull() ? "Full" : ride.getSeatsAvailable() + " of " + ride.getTotalSeats();
            String driver = ride.getDriverName() + (ride.getDriverId().equals(me) ? " (you)" : "");
            model.addRow(new Object[]{ride.getDate(), ride.getTime(), ride.getStartLocation(),
                    ride.getDestination(), seats, UIHelper.money(ride.getFare()), driver, ride.getDriverPhone()});
        }
        countLabel.setText(shownRides.size() == 1 ? "1 ride found" : shownRides.size() + " rides found");
        showDetails();
    }

    private void showDetails() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= shownRides.size()) {
            detailsLabel.setText("Select a ride to see its notes.");
            return;
        }
        String notes = shownRides.get(row).getNotes();
        detailsLabel.setText("Notes: " + (notes.isBlank() ? "none" : notes));
    }

    private void requestSelectedRide() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= shownRides.size()) {
            UIHelper.info(this, "Please select a ride first.");
            return;
        }
        String error = service.requestToJoin(shownRides.get(row).getId());
        if (error != null) {
            UIHelper.error(this, error);
        } else {
            UIHelper.info(this, "Request sent! The driver will accept or reject it. "
                    + "You can follow it in My Rides.");
        }
        search(true);
    }
}
