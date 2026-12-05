package ui;

import model.Ride;
import model.RideRequest;
import service.RideService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Two views switched by buttons:
 *  - "Rides I Offer": my rides, plus the requests for the selected ride (accept / reject)
 *  - "Rides I Joined": requests I made to other drivers (cancel)
 */
public class MyRidesPanel extends JPanel {

    private static final String OFFERED = "offered";
    private static final String JOINED = "joined";

    private final RideService service;
    private final Consumer<Ride> editHandler;

    private final CardLayout tabCards = new CardLayout();
    private final JPanel tabContent = new JPanel(tabCards);
    private final UIHelper.RoundedButton offeredTabButton = UIHelper.primaryButton("Rides I Offer");
    private final UIHelper.RoundedButton joinedTabButton = UIHelper.secondaryButton("Rides I Joined");

    private final DefaultTableModel offeredModel = UIHelper.readOnlyModel(
            "#", "Date", "Time", "From", "To", "Seats", "Fare", "Pending", "Status");
    private final JTable offeredTable = UIHelper.createTable(offeredModel);
    private final DefaultTableModel requestModel = UIHelper.readOnlyModel(
            "Student", "Student ID", "Phone", "Requested", "Status");
    private final JTable requestTable = UIHelper.createTable(requestModel);

    private final JLabel requestsHeading = UIHelper.label(" ", UIHelper.HEADING_FONT, UIHelper.TEXT);

    private final DefaultTableModel joinedModel = UIHelper.readOnlyModel(
            "Date", "Time", "From", "To", "Driver", "Contact", "Fare", "Status");
    private final JTable joinedTable = UIHelper.createTable(joinedModel);
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All", "Pending", "Accepted", "Completed", "Cancelled", "Rejected"});

    // Lists kept in the same order as the table rows, so a selected row maps to its object.
    private List<Ride> offeredRides = new ArrayList<>();
    private List<RideRequest> shownRequests = new ArrayList<>();
    private List<RideRequest> joinedRequests = new ArrayList<>();

    public MyRidesPanel(RideService service, Consumer<Ride> editHandler) {
        this.service = service;
        this.editHandler = editHandler;
        UIHelper.stylePage(this);

        add(UIHelper.pageHeader("My Rides", "Manage the rides you offer and the rides you asked to join."),
                BorderLayout.NORTH);

        tabContent.setOpaque(false);
        tabContent.add(buildOfferedTab(), OFFERED);
        tabContent.add(buildJoinedTab(), JOINED);

        offeredTabButton.addActionListener(e -> showTab(true));
        joinedTabButton.addActionListener(e -> showTab(false));

        JPanel tabBar = UIHelper.buttonRow(offeredTabButton, joinedTabButton);
        tabBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(tabBar, BorderLayout.NORTH);
        center.add(tabContent, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    // ------------------------------------------------------------------ layout

    private JPanel buildOfferedTab() {
        UIHelper.RoundedButton editButton = UIHelper.secondaryButton("Edit Ride");
        UIHelper.RoundedButton completeButton = UIHelper.primaryButton("Mark Completed");
        UIHelper.RoundedButton cancelButton = UIHelper.dangerButton("Cancel Ride");
        editButton.addActionListener(e -> editSelectedRide());
        completeButton.addActionListener(e -> completeSelectedRide());
        cancelButton.addActionListener(e -> cancelSelectedRide());

        UIHelper.setColumnWidths(offeredTable, 35, 90, 60, 150, 150, 70, 70, 70, 80);
        UIHelper.setColumnWidths(requestTable, 150, 100, 110, 100, 80);
        UIHelper.RoundedPanel ridesCard = UIHelper.card(new BorderLayout(0, 12));
        ridesCard.add(UIHelper.label("Rides you offer", UIHelper.HEADING_FONT, UIHelper.TEXT), BorderLayout.NORTH);
        ridesCard.add(UIHelper.scroll(offeredTable), BorderLayout.CENTER);
        ridesCard.add(UIHelper.buttonRow(editButton, completeButton, cancelButton), BorderLayout.SOUTH);

        UIHelper.RoundedButton acceptButton = UIHelper.primaryButton("Accept");
        UIHelper.RoundedButton rejectButton = UIHelper.dangerButton("Reject");
        acceptButton.addActionListener(e -> answerSelectedRequest(true));
        rejectButton.addActionListener(e -> answerSelectedRequest(false));

        UIHelper.RoundedPanel requestsCard = UIHelper.card(new BorderLayout(0, 12));
        requestsCard.add(requestsHeading, BorderLayout.NORTH);
        requestsCard.add(UIHelper.scroll(requestTable), BorderLayout.CENTER);
        requestsCard.add(UIHelper.buttonRow(acceptButton, rejectButton), BorderLayout.SOUTH);

        offeredTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadRequestsOfSelectedRide();
        });

        JPanel tab = new JPanel(new GridLayout(2, 1, 0, 16));
        tab.setOpaque(false);
        tab.add(ridesCard);
        tab.add(requestsCard);
        return tab;
    }

    private JPanel buildJoinedTab() {
        UIHelper.styleCombo(statusFilter);
        statusFilter.addActionListener(e -> refreshJoined());
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterRow.setOpaque(false);
        filterRow.add(UIHelper.label("Show:", UIHelper.BOLD_FONT, UIHelper.MUTED));
        filterRow.add(statusFilter);

        UIHelper.RoundedButton cancelRequestButton = UIHelper.dangerButton("Cancel My Request");
        cancelRequestButton.addActionListener(e -> cancelSelectedRequest());

        UIHelper.setColumnWidths(joinedTable, 90, 60, 150, 150, 130, 110, 70, 90);
        UIHelper.RoundedPanel card = UIHelper.card(new BorderLayout(0, 12));
        card.add(filterRow, BorderLayout.NORTH);
        card.add(UIHelper.scroll(joinedTable), BorderLayout.CENTER);
        card.add(UIHelper.buttonRow(cancelRequestButton), BorderLayout.SOUTH);

        JPanel tab = new JPanel(new BorderLayout());
        tab.setOpaque(false);
        tab.add(card, BorderLayout.CENTER);
        return tab;
    }

    private void showTab(boolean offered) {
        tabCards.show(tabContent, offered ? OFFERED : JOINED);
        offeredTabButton.setStyle(offered ? UIHelper.PRIMARY : new Color(0xE2ECEF),
                offered ? Color.WHITE : UIHelper.TEXT);
        joinedTabButton.setStyle(offered ? new Color(0xE2ECEF) : UIHelper.PRIMARY,
                offered ? UIHelper.TEXT : Color.WHITE);
    }

    // ----------------------------------------------------------------- refresh

    public void refresh() {
        refreshOffered();
        refreshJoined();
    }

    private void refreshOffered() {
        int selectedId = selectedRideId();
        offeredRides = service.getRidesByDriver(service.getCurrentUser().getStudentId());

        offeredModel.setRowCount(0);
        for (Ride ride : offeredRides) {
            offeredModel.addRow(new Object[]{ride.getId(), ride.getDate(), ride.getTime(),
                    ride.getStartLocation(), ride.getDestination(),
                    ride.getSeatsAvailable() + " / " + ride.getTotalSeats(),
                    UIHelper.money(ride.getFare()), service.countPendingForRide(ride.getId()),
                    rideStatusText(ride)});
        }
        // keep the same ride selected after the table is rebuilt
        for (int i = 0; i < offeredRides.size(); i++) {
            if (offeredRides.get(i).getId() == selectedId) {
                offeredTable.setRowSelectionInterval(i, i);
            }
        }
        loadRequestsOfSelectedRide();
    }

    private String rideStatusText(Ride ride) {
        if (ride.getStatus() == Ride.Status.ACTIVE && ride.isFull()) return "Full";
        return UIHelper.pretty(ride.getStatus());
    }

    private void loadRequestsOfSelectedRide() {
        requestModel.setRowCount(0);
        int row = offeredTable.getSelectedRow();
        if (row < 0 || row >= offeredRides.size()) {
            shownRequests = new ArrayList<>();
            requestsHeading.setText("Select one of your rides above to see its requests");
            return;
        }
        Ride selected = offeredRides.get(row);
        shownRequests = service.getRequestsForRide(selected.getId());
        requestsHeading.setText("Requests for ride #" + selected.getId() + " ("
                + selected.getStartLocation() + " to " + selected.getDestination() + ")");
        for (RideRequest request : shownRequests) {
            requestModel.addRow(new Object[]{request.getRiderName(), request.getRiderId(),
                    request.getRiderPhone(), request.getRequestedOn(), UIHelper.pretty(request.getStatus())});
        }
    }

    private void refreshJoined() {
        String filter = (String) statusFilter.getSelectedItem();
        joinedRequests = new ArrayList<>();
        joinedModel.setRowCount(0);
        for (RideRequest request : service.getRequestsByRider(service.getCurrentUser().getStudentId())) {
            String status = UIHelper.pretty(request.getStatus());
            Ride ride = service.findRide(request.getRideId());
            if (ride == null || (!"All".equals(filter) && !status.equals(filter))) continue;
            joinedRequests.add(request);
            joinedModel.addRow(new Object[]{ride.getDate(), ride.getTime(), ride.getStartLocation(),
                    ride.getDestination(), ride.getDriverName(), ride.getDriverPhone(),
                    UIHelper.money(ride.getFare()), status});
        }
    }

    // ----------------------------------------------------------------- actions

    private int selectedRideId() {
        int row = offeredTable.getSelectedRow();
        return (row >= 0 && row < offeredRides.size()) ? offeredRides.get(row).getId() : -1;
    }

    private Ride selectedRide() {
        int row = offeredTable.getSelectedRow();
        if (row < 0 || row >= offeredRides.size()) {
            UIHelper.info(this, "Please select one of your rides first.");
            return null;
        }
        return offeredRides.get(row);
    }

    private void editSelectedRide() {
        Ride ride = selectedRide();
        if (ride == null) return;
        if (ride.getStatus() != Ride.Status.ACTIVE) {
            UIHelper.error(this, "Only active rides can be edited.");
            return;
        }
        editHandler.accept(ride);
    }

    private void cancelSelectedRide() {
        Ride ride = selectedRide();
        if (ride == null) return;
        if (!UIHelper.confirm(this, "Cancel the ride from " + ride.getStartLocation() + " to "
                + ride.getDestination() + "? All requests for it will be cancelled.")) return;
        finishAction(service.cancelRide(ride.getId()), "The ride was cancelled.");
    }

    private void completeSelectedRide() {
        Ride ride = selectedRide();
        if (ride == null) return;
        if (!UIHelper.confirm(this, "Mark this ride as completed? Pending requests will be cancelled.")) return;
        finishAction(service.completeRide(ride.getId()), "The ride was marked as completed and added to History.");
    }

    private void answerSelectedRequest(boolean accept) {
        int row = requestTable.getSelectedRow();
        if (row < 0 || row >= shownRequests.size()) {
            UIHelper.info(this, "Please select a request first.");
            return;
        }
        RideRequest request = shownRequests.get(row);
        String error = accept ? service.acceptRequest(request.getId()) : service.rejectRequest(request.getId());
        finishAction(error, accept ? "Request accepted. One seat was used." : "Request rejected.");
    }

    private void cancelSelectedRequest() {
        int row = joinedTable.getSelectedRow();
        if (row < 0 || row >= joinedRequests.size()) {
            UIHelper.info(this, "Please select a request first.");
            return;
        }
        if (!UIHelper.confirm(this, "Cancel your request for this ride?")) return;
        finishAction(service.cancelRequest(joinedRequests.get(row).getId()), "Your request was cancelled.");
    }

    /** Shows the result of an action and reloads the tables. */
    private void finishAction(String error, String successMessage) {
        if (error != null) {
            UIHelper.error(this, error);
        } else {
            UIHelper.info(this, successMessage);
        }
        refresh();
    }
}
