package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.AdminAuthService;
import com.example.hotelbooking.application.service.AuthService;
import com.example.hotelbooking.domain.model.AdminAccount;
import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.infrastructure.oauth.GoogleOAuthService;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.view.AuthView;

import java.util.Objects;
import java.util.function.Consumer;

/** Keeps authentication work off the JavaFX thread and maps expected failures to the view. */
public final class AuthController {

    private final AuthService authService;
    private final AdminAuthService adminAuthService;
    private final GoogleOAuthService googleOAuthService;
    private final UiExecutor executor;
    private final Consumer<UserAccount> authenticated;
    private final Consumer<AdminAccount> adminAuthenticated;
    private final AuthView view = new AuthView();

    public AuthController(AuthService authService, AdminAuthService adminAuthService,
                          GoogleOAuthService googleOAuthService, UiExecutor executor,
                          Consumer<UserAccount> authenticated,
                          Consumer<AdminAccount> adminAuthenticated) {
        this.authService = Objects.requireNonNull(authService, "authService must not be null");
        this.adminAuthService = Objects.requireNonNull(adminAuthService, "adminAuthService must not be null");
        this.googleOAuthService = Objects.requireNonNull(googleOAuthService, "googleOAuthService must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
        this.authenticated = Objects.requireNonNull(authenticated, "authenticated must not be null");
        this.adminAuthenticated = Objects.requireNonNull(adminAuthenticated, "adminAuthenticated must not be null");
        view.submitButton().setOnAction(event -> submit());
        view.modeButton().setOnAction(event -> view.setMode(view.mode() == AuthView.Mode.SIGN_IN
                ? AuthView.Mode.REGISTER : AuthView.Mode.SIGN_IN));
        view.adminLinkButton().setOnAction(event -> view.setMode(view.mode() == AuthView.Mode.ADMIN
                ? AuthView.Mode.SIGN_IN : AuthView.Mode.ADMIN));
        view.googleButton().setOnAction(event -> googleSignIn());
        view.forgotButton().setOnAction(event -> view.showMessage(
                "Password reset email is not configured. Ask the administrator to configure SMTP before requesting a reset.",
                true));
    }

    public AuthView view() {
        return view;
    }

    /** Returns the screen to a clean guest sign-in state. */
    public void reset() {
        view.reset();
    }

    private void submit() {
        if (view.mode() == AuthView.Mode.ADMIN) {
            submitAdmin();
            return;
        }
        String email = view.email();
        String password = view.password();
        AuthView.Mode mode = view.mode();
        String firstName = view.firstName();
        String lastName = view.lastName();
        String confirmation = view.confirmation();
        view.setBusy(true);
        executor.submit(() -> {
            if (mode == AuthView.Mode.REGISTER) {
                UserAccount account = authService.register(firstName, lastName, email, password, confirmation);
                authService.signIn(account.email(), password);
                return account;
            }
            return authService.signIn(email, password);
        }, account -> {
            view.setBusy(false);
            authenticated.accept(account);
        }, failure -> {
            view.setBusy(false);
            view.showMessage(messageFor(failure), true);
        });
    }

    private void submitAdmin() {
        String username = view.adminUsername();
        String password = view.password();
        view.setBusy(true);
        executor.submit(() -> adminAuthService.signIn(username, password), admin -> {
            view.setBusy(false);
            adminAuthenticated.accept(admin);
        }, failure -> {
            view.setBusy(false);
            view.showMessage(messageFor(failure), true);
        });
    }

    private void googleSignIn() {
        view.setBusy(true);
        executor.submit(() -> googleOAuthService.signIn(authService), account -> {
            view.setBusy(false);
            authenticated.accept(account);
        }, failure -> {
            view.setBusy(false);
            view.showMessage(messageFor(failure), true);
        });
    }

    private static String messageFor(Throwable failure) {
        Throwable cause = failure;
        while (cause.getCause() != null && cause.getMessage() == null) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null || message.isBlank()
                ? "We couldn't complete sign-in. Please try again." : message;
    }
}
