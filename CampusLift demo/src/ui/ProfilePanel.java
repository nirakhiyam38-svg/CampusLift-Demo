package ui;

import model.User;
import service.RideService;
import utils.Validation;

import javax.swing.*;
import java.awt.*;

/** Shows and edits the current student's profile. The student ID cannot be changed. */
public class ProfilePanel extends JPanel {

    private final RideService service;
    private final Runnable onProfileChanged;

    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField departmentField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField emailField = new JTextField();

    public ProfilePanel(RideService service, Runnable onProfileChanged) {
        this.service = service;
        this.onProfileChanged = onProfileChanged;
        UIHelper.stylePage(this);
        add(UIHelper.pageHeader("Profile", "Your details are shown to drivers and passengers you ride with."),
                BorderLayout.NORTH);

        for (JTextField f : new JTextField[]{idField, nameField, departmentField, phoneField, emailField}) {
            UIHelper.styleField(f);
        }
        idField.setEditable(false);
        idField.setBackground(new Color(0xF0F4F6));

        JPanel fields = new JPanel(new GridLayout(3, 2, 18, 14));
        fields.setOpaque(false);
        fields.add(UIHelper.fieldBlock("Student ID", idField));
        fields.add(UIHelper.fieldBlock("Student name", nameField));
        fields.add(UIHelper.fieldBlock("Department", departmentField));
        fields.add(UIHelper.fieldBlock("Phone number", phoneField));
        fields.add(UIHelper.fieldBlock("Email address", emailField));

        UIHelper.RoundedButton saveButton = UIHelper.primaryButton("Save Profile");
        UIHelper.RoundedButton resetButton = UIHelper.secondaryButton("Undo Changes");
        saveButton.addActionListener(e -> save());
        resetButton.addActionListener(e -> refresh());

        JPanel buttons = UIHelper.buttonRow(saveButton, resetButton);
        buttons.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        UIHelper.RoundedPanel card = UIHelper.card(new BorderLayout());
        card.add(fields, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);
    }

    /** Loads the current student's saved details into the form. */
    public void refresh() {
        User user = service.getCurrentUser();
        idField.setText(user.getStudentId());
        nameField.setText(user.getName());
        departmentField.setText(user.getDepartment());
        phoneField.setText(user.getPhone());
        emailField.setText(user.getEmail());
    }

    private void save() {
        String error = Validation.validateProfile(idField.getText(), nameField.getText(),
                departmentField.getText(), phoneField.getText(), emailField.getText());
        if (error == null) {
            error = service.updateCurrentUser(nameField.getText().trim(), departmentField.getText().trim(),
                    phoneField.getText().trim(), emailField.getText().trim());
        }
        if (error != null) {
            UIHelper.error(this, error);
            return;
        }
        UIHelper.info(this, "Your profile was saved.");
        onProfileChanged.run();
    }
}
