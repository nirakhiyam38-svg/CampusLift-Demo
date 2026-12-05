package ui;

import service.RideService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Completed and cancelled rides of the current student, newest first. */
public class HistoryPanel extends JPanel {

    private final RideService service;
    private final DefaultTableModel model = UIHelper.readOnlyModel(
            "Ride #", "Role", "From", "To", "Date", "Time", "Fare", "Status");
    private final JLabel countLabel = UIHelper.label(" ", UIHelper.HEADING_FONT, UIHelper.TEXT);

    public HistoryPanel(RideService service) {
        this.service = service;
        UIHelper.stylePage(this);
        add(UIHelper.pageHeader("Ride History", "Rides you completed or cancelled, as a driver or a passenger."),
                BorderLayout.NORTH);

        UIHelper.RoundedPanel card = UIHelper.card(new BorderLayout(0, 12));
        card.add(countLabel, BorderLayout.NORTH);
        JTable table = UIHelper.createTable(model);
        UIHelper.setColumnWidths(table, 60, 90, 150, 150, 90, 60, 70, 90);
        card.add(UIHelper.scroll(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    public void refresh() {
        List<String[]> rows = service.getHistory(service.getCurrentUser().getStudentId());
        model.setRowCount(0);
        for (String[] r : rows) {
            // file columns: userId|rideId|role|outcome|from|to|date|time|fare|recordedAt
            model.addRow(new Object[]{r[1], r[2], r[4], r[5], r[6], r[7], r[8], r[3]});
        }
        countLabel.setText(rows.size() == 1 ? "1 record" : rows.size() + " records");
    }
}
