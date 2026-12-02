# Hotel Room Booking Desktop App — Authentication & Personal Profile Upgrade

## Goal

Extend the existing **Java Hotel Room Booking Desktop Application** with professional authentication, real Google sign-in, personal profiles, and a personal reservation dashboard.

This is an enhancement to the existing project, not a replacement. Keep it a desktop application. Do not turn it into a website or web application.

## Existing technology and project rules

- Java 17+
- JavaFX desktop UI
- Maven
- SQLite
- JUnit 5
- Preserve existing room, guest, reservation, cancellation, and double-booking protection features.
- Inspect the repository and existing documentation before editing anything.
- Use the project's existing architecture where possible. Do not overwrite working code unnecessarily.
- Do not add a website, browser frontend, Spring Boot web server, or public REST API.

## 1. Design direction

Use the uploaded sign-up design as the layout reference, but change the palette to **black and emerald green**.

- Main background: matte black / charcoal.
- Accent: emerald green.
- Secondary accent: deep forest green.
- Text: white, with muted grey secondary text.
- Inputs: dark charcoal with subtle borders and green focus states.
- Primary buttons: emerald green.
- Secondary buttons: black/dark with subtle green or grey borders.
- Left panel: subtle emerald-to-forest-green gradient glow.
- No purple, violet, or blue.

Keep the reference's two-column composition: onboarding/branding panel on the left and the authentication form on the right. Use a polished, minimal, premium desktop-app style. Include hover, focus, loading, disabled, and validation states. Ensure keyboard navigation and readable contrast.

## 2. Sign-up screen

Left panel:
- Hotel brand name and simple logo/mark.
- Heading: **Your stay, made personal**
- Short explanation that an account saves guest details and keeps reservations together.
- Three steps:
  1. Create your account
  2. Complete your profile
  3. Manage your reservations
- Highlight the active step in emerald green.

Right panel:
- Heading: **Create your account**
- Subtitle: Enter your details to get started.
- `Continue with Google` button using Google's official G mark and brand guidance.
- Divider: `or sign up with email`.
- First name and last name fields.
- Email field.
- Password and confirm-password fields.
- Show/hide password controls.
- Password guidance and field-level validation.
- Emerald `Create account` button.
- `Already have an account? Sign in` link.

## 3. Sign-in and password recovery

Sign-in screen:
- Email and password.
- Real `Continue with Google` action.
- Optional secure `Remember me` behavior.
- `Forgot password?` action.
- Sign-in button and create-account link.
- Clear, human-readable errors that do not expose sensitive details.

Forgot-password screen:
- Allow a user to request a reset.
- If SMTP is configured, send a single-use, time-limited reset link or code.
- Never reveal whether an email address is registered.
- Never show a fake success message if email delivery is unavailable or fails.

## 4. Real Google authentication — mandatory

Implement actual Google sign-in, not a mock button or simulated login.

Use Google's currently supported OAuth 2.0 flow for a **native desktop application**:

1. Open the system browser for Google authorization.
2. Use a Google OAuth client configured for a desktop/native application.
3. Use the supported Authorization Code flow with PKCE where applicable.
4. Use a loopback localhost redirect/callback listener according to Google's current installed-app guidance.
5. Generate and validate `state` and `nonce` where applicable.
6. Exchange the authorization code securely.
7. Validate the Google ID token, including:
   - Cryptographic signature using Google's published keys.
   - Issuer.
   - Audience / configured client ID.
   - Expiration.
   - Nonce, when used.
   - `email_verified == true`.
8. Use Google's stable subject identifier (`sub`) to identify the provider account.
9. Create or sign in to the matching local account.
10. Stop the temporary callback listener after completion, cancellation, or timeout.
11. Handle network errors, cancellation, invalid/expired codes, and invalid tokens.

Security requirements:
- Never ask users to enter their Google password inside this app.
- Never treat an email address by itself as proof of Google authentication.
- Never trust unverified token claims.
- Do not hardcode client secrets, private keys, access tokens, or refresh tokens in source code or Git.
- Do not log passwords, OAuth codes, ID tokens, access tokens, or secrets.
- Do not use deprecated out-of-band OAuth flows.
- Follow Google's official current native-app OAuth guidance.
- If the Google client ID or consent-screen configuration is missing, implement the integration with configuration placeholders and document setup. Do not claim real Google sign-in is working until it has been configured and end-to-end tested.

Read configuration from environment variables or an untracked local configuration file. Provide an example template with placeholders only.

## 5. Email/password registration

Implement local email/password registration and login.

- Validate first name, last name, and email format.
- Normalize email consistently and enforce uniqueness.
- Require password confirmation to match.
- Enforce a sensible password policy.
- Hash passwords with BCrypt or Argon2id using appropriate parameters.
- Never store plaintext passwords.
- Never use plain SHA-256 or another fast general-purpose hash for password storage.
- Store account creation and update timestamps.
- Use parameterized SQL statements.
- Provide clear field-level validation.

Email ownership:
- A syntactically valid email is not proof that the user owns it.
- If SMTP is configured, implement real email verification using an expiring, single-use verification link/code.
- Store a secure hash of verification tokens where practical and prevent reuse.
- Rate-limit verification requests.
- Do not mark an account verified until verification succeeds.
- If SMTP is not configured, clearly explain that verification is not configured; do not falsely claim the email is verified.

Password reset:
- If SMTP is configured, send an expiring, single-use reset link/code.
- Store only a secure token hash.
- Invalidate tokens after use or expiry.
- Rate-limit requests.
- Do not reveal whether the account exists.
- If SMTP is unavailable, explain the missing configuration rather than faking a successful reset.

## 6. Personal profile

Every account should have a profile containing:

- First name.
- Last name.
- Email.
- Phone number.
- Country.
- City.
- Optional address.
- Account creation date.
- Profile last-updated date.
- Date of birth only if genuinely required by the existing booking rules.

Profile features:
- View and edit profile details.
- Validate fields before saving.
- Show save success/failure feedback.
- Allow password change after checking the current password.
- Allow sign-out.
- Do not allow ordinary editing of a verified email address. If email changes are supported, require a separate verification flow.

### Automatic reservation form filling

When a signed-in user starts a reservation:
- Automatically populate first name, last name, email, and phone from their profile.
- Do not make them enter the same details repeatedly.
- Allow reservation-specific edits where appropriate.
- Do not silently overwrite saved profile details when reservation fields change.
- Offer an explicit `Save these details to my profile` option when reusable details have been changed.
- Validate all required booking fields before confirming the reservation.

## 7. Personal dashboard

After successful sign-in, show a personal dashboard.

Overview:
- Welcome message using the user's first name.
- Upcoming reservation summary.
- Quick actions: `Book a room`, `My reservations`, `Edit profile`.

My reservations:
- List only reservations belonging to the signed-in user.
- Show reservation ID, room number/name, check-in, check-out, guest count if supported, status, creation date, and total price if the existing project supports pricing.
- Show cancelled reservations with a clear `Cancelled` status.
- Allow opening reservation details.
- Allow cancellation only when permitted by existing business rules.

### Copy reservation ID

Every reservation must have a `Copy ID` action:
- Copy the exact reservation ID to the system clipboard.
- Show a brief confirmation such as `Reservation ID copied`.
- Do not add extra text or whitespace to the copied value.

### Ownership and privacy

- A normal user may see only their own reservations.
- Enforce ownership in service/repository logic, not merely by hiding UI elements.
- A user must not be able to view or cancel another user's reservation by manually entering an ID.
- Preserve existing staff/admin roles and permission rules, if they exist.
- Do not weaken booking conflict or double-booking protections.

## 8. Database and migration

Inspect the existing SQLite schema first. Add safe, versioned migrations; never delete and recreate the database to add authentication.

Possible tables (adapt to the existing schema):

### `users`
- `id` primary key.
- `first_name`, `last_name`.
- `email` unique normalized value.
- `password_hash` (nullable for Google-only accounts if supported).
- `email_verified`.
- `account_status`.
- `created_at`, `updated_at`.

### `user_profiles`
- `user_id` foreign key to users.
- `phone`, `country`, `city`, optional `address`.
- Other approved profile fields.

### `oauth_accounts`
- `id`.
- `user_id` foreign key.
- `provider` (e.g. `GOOGLE`).
- `provider_subject` (Google `sub`).
- `provider_email`.
- Unique constraint on `(provider, provider_subject)`.

### Reservation ownership
- Add a `user_id` relationship to reservations using a safe migration strategy.
- Preserve all existing rooms, guests, and reservations.
- Document how historical reservations without an account owner are handled.
- Link new signed-in users' reservations to their account.
- Preserve reservation IDs and existing booking constraints.

Add appropriate indexes for normalized email, OAuth identity lookup, and user reservation queries. Use foreign keys and transactions correctly.

## 9. Account linking

Do not accidentally merge accounts.

- If a Google verified email matches an existing password account, do not silently link them based only on matching email.
- Require authentication to the existing account or another secure confirmation flow before linking.
- Prevent one Google identity from being linked to multiple local accounts.
- Explain when an identity is already linked.
- Preserve the existing profile and reservations when accounts are linked.

## 10. Architecture

Keep business logic out of JavaFX controllers. Adapt names to the existing architecture. Suggested responsibilities:

- `AuthService` — registration, login, logout, password changes.
- `GoogleOAuthService` — native OAuth and token validation.
- `PasswordHasher` — password hashing and verification.
- `EmailVerificationService` — email verification.
- `PasswordResetService` — password reset.
- `UserRepository` — user persistence.
- `UserProfileRepository` — profile persistence.
- `OAuthAccountRepository` — provider identity mapping.
- `SessionManager` — current authenticated user.
- `ProfileService` — profile validation and updates.
- `UserReservationService` — reservations scoped to current user.

Use interfaces where they improve testability and SOLID design. Avoid unnecessary abstractions.

## 11. Session and security

- Maintain a clear authenticated session while the application is running.
- Clear it on sign-out.
- Never keep plaintext passwords in session state.
- Do not store sensitive tokens insecurely.
- Avoid logging sensitive information.
- Use parameterized SQL and transactions.
- Apply sensible throttling to repeated login attempts without permanently locking users out after a few mistakes.
- Do not expose SQL errors or stack traces to users.
- Protect dashboard/profile views from unauthenticated access.
- Keep network operations off the JavaFX Application Thread.
- Use JavaFX background tasks/services and update UI safely on the JavaFX Application Thread.

**Local database limitation:** SQLite accounts and reservations belong to that local installation. They do not automatically synchronize between different computers. Do not claim cloud account synchronization unless a real backend service is implemented.

## 12. Testing

Add JUnit 5 tests for:

Authentication:
- Successful registration.
- Invalid email.
- Duplicate email.
- Password mismatch.
- Password hash verification.
- Wrong password.
- Account status / email verification policy.
- Sign-out clears session.

Google OAuth:
- Invalid state.
- Invalid nonce, when used.
- Invalid issuer or audience.
- Expired ID token.
- Unverified email.
- Existing Google identity lookup.
- Safe account-linking behavior.

Use mocked OAuth/HTTP boundaries for unit tests, but do not claim mocked tests prove real Google authentication works. Document and perform a separate manual end-to-end test using a configured Google OAuth client.

Profiles and reservations:
- Profile update persists.
- Reservation form autofills from the current user's profile.
- User A cannot see User B's reservations.
- User A cannot open or cancel User B's reservation by ID.
- Copy ID copies the exact reservation ID.
- Existing double-booking tests still pass.
- Migration preserves existing data.

## 13. Documentation and setup

Update README and developer documentation with:
1. Google Cloud project setup.
2. OAuth consent screen configuration.
3. Desktop OAuth client creation.
4. Where to configure the Google client ID.
5. SMTP setup for verification and password reset, if implemented.
6. Required environment variables/configuration.
7. How to run the application.
8. How to test local registration/login.
9. How to test real Google sign-in.
10. Database migration and backup notes.
11. Local desktop security and synchronization limitations.
12. Which features require internet access or external credentials.

Provide an example configuration file containing placeholders only. Never commit real credentials.

## 14. Acceptance criteria

The task is complete only when:
- The Java desktop application still launches.
- Existing room and reservation functionality still works.
- Authentication screens use the black-and-emerald-green design.
- Local email/password registration and login work securely.
- Google sign-in uses a real verified Google OAuth flow after configuration.
- Users can view and edit their personal profile.
- Profile details automatically populate reservation forms.
- Users see only their own reservations.
- Reservation IDs can be copied with one click.
- Ownership is enforced outside the UI.
- Database migrations preserve existing data.
- Tests cover authentication, profiles, reservation ownership, and existing booking behavior.
- Documentation explains external setup.
- No fake login, fake verification, fake reset, disconnected buttons, or hardcoded success messages remain.

## 15. Required implementation workflow

Work in stages and report progress:

1. Inspect the repository and report the current architecture.
2. Identify current room, guest, reservation, and database models.
3. Propose a safe schema migration and reservation ownership strategy.
4. Implement authentication services and persistence.
5. Implement real Google OAuth and configuration.
6. Implement profile management and reservation autofill.
7. Implement the personal dashboard and copy-reservation-ID action.
8. Implement the black-and-green JavaFX screens.
9. Add tests and run the full test suite.
10. Update setup documentation.
11. Build and launch the desktop application.
12. Report what works, what requires external credentials, which tests passed, and any remaining limitations.

Do not stop after UI mockups. Do not leave buttons disconnected. Do not replace real behavior with demo data. Do not claim a feature is complete unless implemented and tested.

**Final instruction:** Upgrade the existing Hotel Room Booking Desktop Application into a polished, secure, account-based desktop experience while preserving its original Java desktop architecture and booking requirements.
