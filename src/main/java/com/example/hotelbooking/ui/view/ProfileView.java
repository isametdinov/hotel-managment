package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.domain.model.UserProfile;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Profile editor. Email stays read-only because no email-verification service is configured. */
public final class ProfileView extends VBox {

    private final TextField firstName = new TextField();
    private final TextField lastName = new TextField();
    private final TextField email = new TextField();
    private final TextField phone = new TextField();
    private final TextField country = new TextField();
    private final TextField city = new TextField();
    private final TextField address = new TextField();
    private final PasswordField currentPassword = new PasswordField();
    private final PasswordField newPassword = new PasswordField();
    private final PasswordField confirmation = new PasswordField();
    private final Button saveButton = new Button("Save profile");
    private final Button passwordButton = new Button("Change password");
    private final Label createdAt = new Label();
    private final Label updatedAt = new Label();
    private final Label message = new Label();

    public ProfileView() {
        getStyleClass().add("content");
        setSpacing(14);
        Label title = new Label("My profile");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Your details are used to prepare future reservations.");
        subtitle.getStyleClass().add("page-subtitle");
        email.setEditable(false);
        email.setDisable(true);
        phone.setPromptText("+1 555 010 0100");
        country.setPromptText("Country");
        city.setPromptText("City");
        address.setPromptText("Street address (optional)");

        GridPane fields = new GridPane();
        fields.setHgap(14);
        fields.setVgap(10);
        fields.add(field("First name", firstName), 0, 0);
        fields.add(field("Last name", lastName), 1, 0);
        fields.add(field("Email address", email), 0, 1, 2, 1);
        fields.add(field("Phone", phone), 0, 2);
        fields.add(field("Country", country), 1, 2);
        fields.add(field("City", city), 0, 3);
        fields.add(field("Address", address), 1, 3);
        createdAt.getStyleClass().add("page-subtitle");
        updatedAt.getStyleClass().add("page-subtitle");
        VBox profile = new VBox(12, fields, createdAt, updatedAt, saveButton);
        profile.getStyleClass().add("card");

        Label passwordTitle = new Label("Password");
        passwordTitle.getStyleClass().add("card-title");
        currentPassword.setPromptText("Current password");
        newPassword.setPromptText("New password");
        confirmation.setPromptText("Confirm new password");
        VBox passwordFields = new VBox(9, currentPassword, newPassword, confirmation, passwordButton);
        VBox passwordCard = new VBox(11, passwordTitle, passwordFields);
        passwordCard.getStyleClass().add("card");
        saveButton.getStyleClass().add("primary-button");
        passwordButton.getStyleClass().add("outline-button");
        message.getStyleClass().add("info-label");
        message.setWrapText(true);
        getChildren().addAll(title, subtitle, profile, passwordCard, message);
    }

    private VBox field(String labelText, TextField input) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        return new VBox(5, label, input);
    }

    public void setProfile(UserAccount account, UserProfile profile) {
        firstName.setText(account.firstName());
        lastName.setText(account.lastName());
        email.setText(account.email());
        phone.setText(profile.phone());
        country.setText(profile.country());
        city.setText(profile.city());
        address.setText(profile.address());
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd MMM yyyy")
                .withZone(ZoneId.systemDefault());
        createdAt.setText("Account created  \u00b7  " + format.format(account.createdAt()));
        updatedAt.setText("Profile updated  \u00b7  " + format.format(profile.updatedAt()));
    }

    public String firstName() { return firstName.getText(); }
    public String lastName() { return lastName.getText(); }
    public String phone() { return phone.getText(); }
    public String country() { return country.getText(); }
    public String city() { return city.getText(); }
    public String address() { return address.getText(); }
    public String currentPassword() { return currentPassword.getText(); }
    public String newPassword() { return newPassword.getText(); }
    public String passwordConfirmation() { return confirmation.getText(); }
    public Button saveButton() { return saveButton; }
    public Button passwordButton() { return passwordButton; }

    public void clearPasswordFields() {
        currentPassword.clear();
        newPassword.clear();
        confirmation.clear();
    }

    public void setBusy(boolean busy) {
        saveButton.setDisable(busy);
        passwordButton.setDisable(busy);
    }

    public void showMessage(String text, boolean error) {
        message.setText(text == null ? "" : text);
        message.getStyleClass().removeAll("info-label", "field-error");
        message.getStyleClass().add(error ? "field-error" : "info-label");
    }
}
