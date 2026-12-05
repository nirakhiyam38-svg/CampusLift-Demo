package ui;

import model.Ride;
import model.RideRequest;
import model.User;
import service.RideService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/** Welcome screen with three counters, quick navigation and the user's active requests. */
public class DashboardPanel extends JPanel {

    private final RideService service;
    private final JLabel welcomeLabel = new JLabel();
    private final JLabel availableValue = new JLabel("0");
    private final JLabel requestsValue = new JLabel("0");
    private final JLabel reviewValue = new JLabel("0");
    private final JLabel requestsHeading = UIHelper.label("Your active ride requests", UIHelper.HEADING_FONT, UIHelper.TEXT);
    private final DefaultTableModel requestModel =
            UIHelper.readOnlyModel("Date", "Time", "From", "To", "Driver", "Status");

    public DashboardPanel(RideService service, Consumer<String> navigate) {
        this.service = service;
        UIHelper.stylePage(this);

        welcomeLabel.setFont(UIHelper.TITLE_FONT);
        welcomeLabel.setForeground(UIHelper.TEXT);
        add(UIHelper.pageHeader(welcomeLabel,
                UIHelper.label("Find a ride or offer a seat to another student.", UIHelper.BODY_FONT, UIHelper.MUTED)),
                BorderLayout.NORTH);

        JPanel stats = new JPanel(new GridLayout(1, 3, 16, 0));
        stats.setOpaque(false);
        stats.add(statCard("Available rides", availableValue));
        stats.add(statCard("My active requests", requestsValue));
        stats.add(statCard("Requests to review", reviewValue));

        UIHelper.RoundedButton findButton = UIHelper.primaryButton("Find Rides");
        UIHelper.RoundedButton offerButton = UIHelper.accentButton("Offer a Ride");
        findButton.addActionListener(e -> navigate.accept(MainFrame.FIND_RIDES));
        offerButton.addActionListener(e -> navigate.accept(MainFrame.OFFER_RIDE));
        JPanel actions = UIHelper.buttonRow(findButton, offerButton);

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        top.add(stats, BorderLayout.NORTH);
        top.add(actions, BorderLayout.CENTER);

        UIHelper.RoundedPanel tableCard = UIHelper.card(new BorderLayout(0, 12));
        tableCard.add(requestsHeading, BorderLayout.NORTH);
        JTable requestTable = UIHelper.createTable(requestModel);
        UIHelper.setColumnWidths(requestTable, 90, 60, 150, 150, 130, 80);
        tableCard.add(UIHelper.scroll(requestTable), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    private JPanel statCard(String caption, JLabel valueLabel) {
        valueLabel.setFont(UIHelper.BIG_NUMBER_FONT);
        valueLabel.setForeground(UIHelper.PRIMARY);
        UIHelper.RoundedPanel card = UIHelper.card(new BorderLayout(0, 2));
        card.add(valueLabel, BorderLayout.NORTH);
        card.add(UIHelper.label(caption, UIHelper.BODY_FONT, UIHelper.MUTED), BorderLayout.CENTER);
        return card;
    }

    /** Called every time the dashboard is shown, so the numbers are always up to date. */
    public void refresh() {
        User user = service.getCurrentUser();
        String name = user.getName().isBlank() ? "Student" : user.getName().split(" ")[0];
        welcomeLabel.setText("Welcome, " + name + "!");

        availableValue.setText(String.valueOf(service.countAvailableRides()));
        reviewValue.setText(String.valueOf(service.countPendingForDriver(user.getStudentId())));

        List<RideRequest> active = service.getActiveRequestsByRider(user.getStudentId());
        requestsValue.setText(String.valueOf(active.size()));
        requestsHeading.setText("Your active ride requests (" + active.size() + ")");

        requestModel.setRowCount(0);
        for (RideRequest request : active) {
            Ride ride = service.findRide(request.getRideId());
            if (ride == null) continue;
            requestModel.addRow(new Object[]{ride.getDate(), ride.getTime(), ride.getStartLocation(),
                    ride.getDestination(), ride.getDriverName(), UIHelper.pretty(request.getStatus())});
        }
    }
}
