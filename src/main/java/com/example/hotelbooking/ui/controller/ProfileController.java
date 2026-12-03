package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.AuthService;
import com.example.hotelbooking.application.service.ProfileService;
import com.example.hotelbooking.application.service.SessionManager;
import com.example.hotelbooking.domain.model.UserProfile;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.view.ProfileView;

import java.util.Objects;

/** Runs profile persistence and password changes on the background UI executor. */
public final class ProfileController {

    private final ProfileService profiles;
    private final AuthService auth;
    private final SessionManager session;
    private final UiExecutor executor;
    private final ProfileView view = new ProfileView();

    public ProfileController(ProfileService profiles, AuthService auth,
                             SessionManager session, UiExecutor executor) {
        this.profiles = Objects.requireNonNull(profiles, "profiles must not be null");
        this.auth = Objects.requireNonNull(auth, "auth must not be null");
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
        view.saveButton().setOnAction(event -> save());
        view.passwordButton().setOnAction(event -> changePassword());
    }

    public ProfileView view() {
        return view;
    }

    public void refresh() {
        view.setBusy(true);
        executor.submit(() -> profiles.currentProfile(), profile -> {
            view.setProfile(session.requireUser(), profile);
            view.setBusy(false);
        }, failure -> {
            view.setBusy(false);
            view.showMessage(messageFor(failure), true);
        });
    }

    private void save() {
        String firstName = view.firstName();
        String lastName = view.lastName();
        String phone = view.phone();
        String country = view.country();
        String city = view.city();
        String address = view.address();
        view.setBusy(true);
        executor.submit(() -> profiles.update(firstName, lastName, phone, country, city, address), profile -> {
            view.setProfile(session.requireUser(), profile);
            view.setBusy(false);
            view.showMessage("Profile saved.", false);
        }, failure -> {
            view.setBusy(false);
            view.showMessage(messageFor(failure), true);
        });
    }

    private void changePassword() {
        String current = view.currentPassword();
        String next = view.newPassword();
        String confirmation = view.passwordConfirmation();
        view.setBusy(true);
        executor.submit(() -> {
            auth.changePassword(current, next, confirmation);
            return Boolean.TRUE;
        }, changed -> {
            view.clearPasswordFields();
            view.setBusy(false);
            view.showMessage("Password changed.", false);
        }, failure -> {
            view.setBusy(false);
            view.showMessage(messageFor(failure), true);
        });
    }

    private static String messageFor(Throwable failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank() ? "The request could not be completed." : message;
    }
}
