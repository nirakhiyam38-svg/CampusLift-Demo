package ui;

import model.Ride;
import model.User;
import service.RideService;
import utils.Validation;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The main window: a sidebar for navigation and a CardLayout that shows one page at a time. */
public class MainFrame extends JFrame {

    public static final String DASHBOARD = "Dashboard";
    public static final String FIND_RIDES = "Find Rides";
    public static final String OFFER_RIDE = "Offer a Ride";
    public static final String MY_RIDES = "My Rides";
    public static final String PROFILE = "Profile";
    public static final String HISTORY = "History";

    private static final String[] PAGES = {DASHBOARD, FIND_RIDES, OFFER_RIDE, MY_RIDES, PROFILE, HISTORY};

    private final RideService service;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();

    private final DashboardPanel dashboardPanel;
    private final FindRidesPanel findRidesPanel;
    private final OfferRidePanel offerRidePanel;
    private final MyRidesPanel myRidesPanel;
    private final ProfilePanel profilePanel;
    private final HistoryPanel historyPanel;

    private final JLabel userNameLabel = UIHelper.label(" ", UIHelper.BOLD_FONT, Color.WHITE);
    private final JLabel userIdLabel = UIHelper.label(" ", UIHelper.SMALL_FONT, UIHelper.SIDEBAR_TEXT_MUTED);

    public MainFrame(RideService service) {
        super("CampusLift");
        this.service = service;

        dashboardPanel = new DashboardPanel(service, this::showPage);
        findRidesPanel = new FindRidesPanel(service);
        offerRidePanel = new OfferRidePanel(service, this::showPage);
        myRidesPanel = new MyRidesPanel(service, this::editRide);
        profilePanel = new ProfilePanel(service, this::updateUserInfo);
        historyPanel = new HistoryPanel(service);

        content.setBackground(UIHelper.BG);
        content.add(dashboardPanel, DASHBOARD);
        content.add(findRidesPanel, FIND_RIDES);
        content.add(offerRidePanel, OFFER_RIDE);
        content.add(myRidesPanel, MY_RIDES);
        content.add(profilePanel, PROFILE);
        content.add(historyPanel, HISTORY);

        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 640));
        setSize(1180, 740);
        setLocationRelativeTo(null);

        updateUserInfo();
        showPage(DASHBOARD);
    }

    /** Shows one page and reloads its data so it is never out of date. */
    public void showPage(String page) {
        switch (page) {
            case DASHBOARD: dashboardPanel.refresh(); break;
            case FIND_RIDES: findRidesPanel.refresh(); break;
            case OFFER_RIDE: offerRidePanel.refresh(); break;
            case MY_RIDES: myRidesPanel.refresh(); break;
            case PROFILE: profilePanel.refresh(); break;
            case HISTORY: historyPanel.refresh(); break;
            default: return;
        }
        cardLayout.show(content, page);
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(page));
        }
    }

    /** Called from My Rides when the driver presses "Edit Ride". */
    private void editRide(Ride ride) {
        offerRidePanel.startEdit(ride);
        showPage(OFFER_RIDE);
    }

    private void updateUserInfo() {
        User user = service.getCurrentUser();
        userNameLabel.setText(user.getName().isBlank() ? "Unnamed student" : user.getName());
        userIdLabel.setText("ID: " + user.getStudentId());
    }

    // ----------------------------------------------------------------- sidebar

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UIHelper.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.add(new LogoPanel(), BorderLayout.NORTH);

        JPanel nav = new JPanel();
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setOpaque(false);
        nav.setBorder(new EmptyBorder(8, 12, 8, 12));
        for (String page : PAGES) {
            NavButton button = new NavButton(page);
            button.addActionListener(e -> showPage(page));
            navButtons.put(page, button);
            nav.add(button);
            nav.add(Box.createVerticalStrut(6));
        }
        sidebar.add(nav, BorderLayout.CENTER);
        sidebar.add(buildUserBox(), BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildUserBox() {
        UIHelper.RoundedButton switchButton = new UIHelper.RoundedButton(
                "Switch Student", UIHelper.SIDEBAR_HOVER, Color.WHITE);
        switchButton.setFont(UIHelper.SMALL_FONT);
        switchButton.addActionListener(e -> showSwitchStudentDialog());

        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(14, 20, 20, 20));
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(userNameLabel);
        text.add(userIdLabel);
        box.add(text, BorderLayout.NORTH);
        box.add(switchButton, BorderLayout.SOUTH);
        return box;
    }

    // --------------------------------------------------------- switch student

    private void showSwitchStudentDialog() {
        List<User> users = service.getUsers();
        JComboBox<User> combo = new JComboBox<>(users.toArray(new User[0]));
        UIHelper.styleCombo(combo);
        combo.setSelectedItem(service.getCurrentUser());

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("Choose which student is using CampusLift:"), BorderLayout.NORTH);
        panel.add(combo, BorderLayout.CENTER);

        Object[] options = {"Switch", "New Student...", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this, panel, "Switch Student",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (choice == 0 && combo.getSelectedItem() != null) {
            service.switchUser(((User) combo.getSelectedItem()).getStudentId());
            updateUserInfo();
            showPage(DASHBOARD);
        } else if (choice == 1) {
            showNewStudentDialog();
        }
    }

    private void showNewStudentDialog() {
        JTextField idField = new JTextField(16);
        JTextField nameField = new JTextField(16);
        JTextField departmentField = new JTextField(16);
        JTextField phoneField = new JTextField(16);
        JTextField emailField = new JTextField(16);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Student ID"));
        form.add(idField);
        form.add(new JLabel("Name"));
        form.add(nameField);
        form.add(new JLabel("Department"));
        form.add(departmentField);
        form.add(new JLabel("Phone"));
        form.add(phoneField);
        form.add(new JLabel("Email"));
        form.add(emailField);

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, form, "New Student",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) return;

            String error = Validation.validateProfile(idField.getText(), nameField.getText(),
                    departmentField.getText(), phoneField.getText(), emailField.getText());
            if (error == null) {
                error = service.addUser(new User(idField.getText().trim(), nameField.getText().trim(),
                        departmentField.getText().trim(), phoneField.getText().trim(),
                        emailField.getText().trim()));
            }
            if (error == null) {
                service.switchUser(idField.getText().trim());
                updateUserInfo();
                showPage(DASHBOARD);
                return;
            }
            UIHelper.error(this, error); // the dialog opens again with what was typed
        }
    }

    // ------------------------------------------------------ custom components

    /** Sidebar button that highlights when it is the open page or when the mouse is over it. */
    private static class NavButton extends JButton {
        private boolean active;
        private boolean hover;

        NavButton(String text) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 14));
            setForeground(Color.WHITE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new EmptyBorder(0, 20, 0, 10));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(190, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(UIHelper.SIDEBAR_ACTIVE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(UIHelper.ACCENT);
                g2.fillRoundRect(0, 10, 4, getHeight() - 20, 4, 4);
            } else if (hover) {
                g2.setColor(UIHelper.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** The CampusLift logo: an amber badge with two upward arrows ("lift") and the app name. */
    private static class LogoPanel extends JPanel {
        LogoPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(230, 84));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UIHelper.ACCENT);
            g2.fillRoundRect(22, 22, 38, 38, 12, 12);
            g2.setColor(UIHelper.SIDEBAR);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[]{31, 41, 51}, new int[]{37, 28, 37}, 3);
            g2.drawPolyline(new int[]{31, 41, 51}, new int[]{50, 41, 50}, 3);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 21));
            g2.drawString("CampusLift", 70, 48);
            g2.dispose();
        }
    }
}
