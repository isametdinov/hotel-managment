package com.example.hotelbooking.ui.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Account access screen for LaQue. Guests sign in or create an account; hotel staff
 * switch to the administrator mode, which asks for the console username instead of
 * an email address.
 */
public final class AuthView extends HBox {

    public enum Mode { SIGN_IN, REGISTER, ADMIN }

    private final VBox brandPanel = new VBox(22);
    private final VBox formPanel = new VBox(16);
    private final VBox formCard = new VBox(14);
    private final Label formEyebrow = new Label();
    private final Label formTitle = new Label();
    private final Label formSubtitle = new Label();
    private final TextField firstName = new TextField();
    private final TextField lastName = new TextField();
    private final TextField email = new TextField();
    private final TextField adminUsername = new TextField();
    private final PasswordField password = new PasswordField();
    private final TextField visiblePassword = new TextField();
    private final PasswordField confirmation = new PasswordField();
    private final TextField visibleConfirmation = new TextField();
    private final VBox namesField = new VBox(6);
    private final VBox emailField = new VBox(6);
    private final VBox usernameField = new VBox(6);
    private final VBox passwordField = new VBox(6);
    private final VBox confirmationField = new VBox(6);
    private final Button passwordToggle = new Button("Show");
    private final Button confirmationToggle = new Button("Show");
    private final Button submitButton = new Button();
    private final Button googleButton = new Button("Continue with Google");
    private final Label googleDivider = new Label("OR CONTINUE WITH EMAIL");
    private final Button forgotButton = new Button("Forgot password?");
    private final Button modeButton = new Button();
    private final Button adminLinkButton = new Button("Administrator sign-in");
    private final Label message = new Label();
    private Mode mode = Mode.SIGN_IN;

    public AuthView() {
        getStyleClass().add("auth-screen");
        buildBrandPanel();
        buildFormPanel();
        setHgrow(brandPanel, Priority.ALWAYS);
        setHgrow(formPanel, Priority.ALWAYS);
        getChildren().addAll(brandPanel, formPanel);
        setMode(Mode.SIGN_IN);
    }

    private void buildBrandPanel() {
        brandPanel.getStyleClass().add("auth-brand-panel");
        brandPanel.setAlignment(Pos.CENTER_LEFT);
        brandPanel.setPadding(new Insets(54, 56, 54, 56));

        HBox brand = new HBox(12);
        brand.setAlignment(Pos.CENTER_LEFT);
        Label mark = new Label("LQ");
        mark.getStyleClass().add("brand-mark");
        Label name = new Label("LaQue");
        name.getStyleClass().add("brand-name");
        brand.getChildren().addAll(mark, name);

        Label eyebrow = new Label("A MORE PERSONAL STAY");
        eyebrow.getStyleClass().add("eyebrow");
        Label heading = new Label("Rooms with\ncharacter");
        heading.getStyleClass().add("auth-brand-heading");
        Label description = new Label("Browse the house, pick a room from its\nphotograph and keep every stay in one place.");
        description.getStyleClass().add("auth-brand-copy");
        description.setWrapText(true);

        VBox steps = new VBox(17,
                step("01", "Choose a room by its photo"),
                step("02", "Confirm your stay in seconds"),
                step("03", "Return whenever you travel"));
        steps.getStyleClass().add("auth-steps");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label location = new Label("36 rooms  \u00b7  3 floors  \u00b7  LaQue guest services");
        location.getStyleClass().add("auth-brand-footnote");
        brandPanel.getChildren().addAll(brand, spacer, eyebrow, heading, description, steps,
                spacer(), location);
    }

    private HBox step(String number, String text) {
        Label numberLabel = new Label(number);
        numberLabel.getStyleClass().add("step-number");
        Label textLabel = new Label(text);
        textLabel.getStyleClass().add("step-copy");
        HBox step = new HBox(12, numberLabel, textLabel);
        step.setAlignment(Pos.CENTER_LEFT);
        return step;
    }

    private Region spacer() {
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void buildFormPanel() {
        formPanel.getStyleClass().add("auth-form-panel");
        formPanel.setAlignment(Pos.CENTER);
        formPanel.setPadding(new Insets(44, 56, 44, 56));
        formPanel.setMaxWidth(660);

        formCard.getStyleClass().add("auth-card");
        formCard.setMaxWidth(430);

        formEyebrow.getStyleClass().add("eyebrow");
        formTitle.getStyleClass().add("auth-title");
        formSubtitle.getStyleClass().add("auth-subtitle");
        formSubtitle.setWrapText(true);

        firstName.setPromptText("First name");
        lastName.setPromptText("Last name");
        email.setPromptText("you@example.com");
        email.setAccessibleText("Email address");
        adminUsername.setPromptText("admin");
        adminUsername.setAccessibleText("Administrator username");
        password.setPromptText("Your password");
        visiblePassword.setPromptText("Your password");
        confirmation.setPromptText("Repeat the password");
        visibleConfirmation.setPromptText("Repeat the password");

        HBox names = new HBox(10, firstName, lastName);
        HBox.setHgrow(firstName, Priority.ALWAYS);
        HBox.setHgrow(lastName, Priority.ALWAYS);
        namesField.getChildren().add(names);
        emailField.getChildren().add(labelled("Email address", email));
        usernameField.getChildren().add(labelled("Administrator username", adminUsername));
        passwordField.getChildren().add(labelled("Password", passwordRow()));
        confirmationField.getChildren().add(
                labelled("Confirm password", passwordRow(confirmation, visibleConfirmation, confirmationToggle)));

        googleButton.getStyleClass().add("google-button");
        googleButton.setMaxWidth(Double.MAX_VALUE);
        googleDivider.getStyleClass().add("auth-divider");
        submitButton.getStyleClass().add("primary-button");
        submitButton.setMaxWidth(Double.MAX_VALUE);
        submitButton.setDefaultButton(true);
        forgotButton.getStyleClass().add("text-button");
        modeButton.getStyleClass().add("text-button");
        adminLinkButton.getStyleClass().add("staff-link");
        adminLinkButton.setMaxWidth(Double.MAX_VALUE);
        message.getStyleClass().add("form-message");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        formCard.getChildren().addAll(formEyebrow, formTitle, formSubtitle, googleButton,
                googleDivider, namesField, emailField, usernameField, passwordField,
                confirmationField, forgotButton, submitButton, message);
        formPanel.getChildren().addAll(formCard, modeButton, adminLinkButton);
    }

    private VBox labelled(String labelText, javafx.scene.Node control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(6, label, control);
        return box;
    }

    private HBox passwordRow() {
        return passwordRow(password, visiblePassword, passwordToggle);
    }

    private HBox passwordRow(PasswordField secured, TextField visible, Button toggle) {
        StackPane stack = new StackPane(secured, visible);
        visible.setManaged(false);
        visible.setVisible(false);
        toggle.getStyleClass().add("password-toggle");
        toggle.setOnAction(event -> {
            boolean show = !visible.isVisible();
            if (show) {
                visible.setText(secured.getText());
            } else {
                secured.setText(visible.getText());
            }
            secured.setVisible(!show);
            secured.setManaged(!show);
            visible.setVisible(show);
            visible.setManaged(show);
            toggle.setText(show ? "Hide" : "Show");
        });
        HBox row = new HBox(8, stack, toggle);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(stack, Priority.ALWAYS);
        return row;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
        boolean registering = mode == Mode.REGISTER;
        boolean admin = mode == Mode.ADMIN;
        formEyebrow.setText(admin ? "STAFF ACCESS" : "LAQUE GUEST SERVICES");
        formTitle.setText(admin ? "Administrator sign-in"
                : registering ? "Create your account" : "Welcome back");
        formSubtitle.setText(admin
                ? "The console controls rooms, their photographs and every reservation."
                : registering
                        ? "A few details are all we need to get started."
                        : "Sign in to find your LaQue reservations.");
        submitButton.setText(admin ? "Open admin console"
                : registering ? "Create account" : "Sign in");
        modeButton.setText(registering
                ? "Already have an account?  Sign in"
                : "New to LaQue?  Create an account");
        adminLinkButton.setText(admin ? "Return to guest sign-in" : "Hotel staff?  Administrator sign-in");
        namesField.setVisible(registering);
        namesField.setManaged(registering);
        confirmationField.setVisible(registering);
        confirmationField.setManaged(registering);
        emailField.setVisible(!admin);
        emailField.setManaged(!admin);
        usernameField.setVisible(admin);
        usernameField.setManaged(admin);
        googleButton.setVisible(!admin);
        googleButton.setManaged(!admin);
        googleDivider.setVisible(!admin);
        googleDivider.setManaged(!admin);
        forgotButton.setVisible(!registering && !admin);
        forgotButton.setManaged(!registering && !admin);
        modeButton.setVisible(!admin);
        modeButton.setManaged(!admin);
        message.setVisible(false);
        message.setManaged(false);
    }

    public Mode mode() { return mode; }
    public String firstName() { return firstName.getText(); }
    public String lastName() { return lastName.getText(); }
    public String email() { return email.getText(); }
    public String adminUsername() { return adminUsername.getText(); }
    public String password() { return visiblePassword.isVisible()
            ? visiblePassword.getText() : password.getText(); }
    public String confirmation() { return visibleConfirmation.isVisible()
            ? visibleConfirmation.getText() : confirmation.getText(); }
    public Button submitButton() { return submitButton; }
    public Button googleButton() { return googleButton; }
    public Button modeButton() { return modeButton; }
    public Button forgotButton() { return forgotButton; }
    public Button adminLinkButton() { return adminLinkButton; }

    public void setBusy(boolean busy) {
        submitButton.setDisable(busy);
        googleButton.setDisable(busy);
        modeButton.setDisable(busy);
        adminLinkButton.setDisable(busy);
        submitButton.setText(busy ? "Please wait\u2026"
                : mode == Mode.ADMIN ? "Open admin console"
                : mode == Mode.REGISTER ? "Create account" : "Sign in");
    }

    /** Restores the guest sign-in form after a session ends. */
    public void reset() {
        firstName.clear();
        lastName.clear();
        email.clear();
        adminUsername.clear();
        password.clear();
        visiblePassword.clear();
        confirmation.clear();
        visibleConfirmation.clear();
        setMode(Mode.SIGN_IN);
    }

    public void showMessage(String text, boolean error) {
        message.setText(text == null ? "" : text);
        message.getStyleClass().removeAll("form-message", "form-message-error");
        message.getStyleClass().add(error ? "form-message-error" : "form-message");
        boolean visible = text != null && !text.isBlank();
        message.setVisible(visible);
        message.setManaged(visible);
    }

    public void clearMessage() {
        showMessage("", false);
    }
}
