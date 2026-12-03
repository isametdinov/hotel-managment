package com.example.hotelbooking.infrastructure.oauth;

import com.example.hotelbooking.application.service.AuthService;
import com.example.hotelbooking.domain.model.UserAccount;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.JWKSet;

import java.awt.Desktop;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Google OAuth 2.0 installed-app authorization-code flow with loopback redirect and PKCE. */
public final class GoogleOAuthService {

    private static final String AUTHORIZATION_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";
    private static final String JWKS_ENDPOINT = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final HttpClient httpClient;
    private final String clientId;

    public GoogleOAuthService() {
        this(System.getenv("LAQUE_GOOGLE_CLIENT_ID"), HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10)).build());
    }

    GoogleOAuthService(String clientId, HttpClient httpClient) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
    }

    public UserAccount signIn(AuthService authService) throws IOException, InterruptedException {
        Objects.requireNonNull(authService, "authService must not be null");
        if (clientId.isBlank()) {
            throw new IllegalStateException("Google sign-in is not configured. Set LAQUE_GOOGLE_CLIENT_ID "
                    + "to a Google OAuth client ID for a desktop application.");
        }
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            throw new IllegalStateException("This computer cannot open the system browser for Google sign-in.");
        }

        String state = randomUrlToken(32);
        String nonce = randomUrlToken(32);
        String verifier = randomUrlToken(48);
        String challenge = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(sha256(verifier.getBytes(StandardCharsets.US_ASCII)));

        try (ServerSocket listener = new ServerSocket()) {
            listener.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0));
            listener.setSoTimeout((int) Duration.ofMinutes(3).toMillis());
            String redirectUri = "http://127.0.0.1:" + listener.getLocalPort();
            URI authorizationUri = URI.create(AUTHORIZATION_ENDPOINT + "?" + form(Map.of(
                    "client_id", clientId,
                    "redirect_uri", redirectUri,
                    "response_type", "code",
                    "scope", "openid email profile",
                    "state", state,
                    "nonce", nonce,
                    "code_challenge", challenge,
                    "code_challenge_method", "S256")));
            Desktop.getDesktop().browse(authorizationUri);

            String code = receiveAuthorizationCode(listener, state);
            String idToken = exchangeCode(code, redirectUri, verifier);
            VerifiedGoogleIdentity identity = validateIdToken(idToken, nonce);
            return authService.completeGoogleSignIn(identity.subject(), identity.email(),
                    identity.firstName(), identity.lastName());
        }
    }

    private String receiveAuthorizationCode(ServerSocket listener, String expectedState)
            throws IOException {
        try (Socket callback = listener.accept()) {
            callback.setSoTimeout((int) Duration.ofSeconds(15).toMillis());
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    callback.getInputStream(), StandardCharsets.US_ASCII));
            String requestLine = reader.readLine();
            String header;
            while ((header = reader.readLine()) != null && !header.isEmpty()) {
                // The callback is a small GET request; headers are intentionally discarded.
            }
            if (requestLine == null || !requestLine.startsWith("GET ")) {
                respond(callback, 400, "Sign-in callback was not a valid request.");
                throw new IOException("Google returned an invalid sign-in callback.");
            }

            String target = requestLine.split(" ", 3)[1];
            Map<String, String> parameters = parseQuery(URI.create("http://127.0.0.1" + target).getRawQuery());
            String returnedState = parameters.get("state");
                if (!validState(expectedState, returnedState)) {
                respond(callback, 400, "Sign-in could not be verified. Return to LaQue and try again.");
                throw new IOException("Google sign-in state validation failed.");
            }
            if (parameters.containsKey("error")) {
                respond(callback, 200, "Google sign-in was cancelled. You may close this window.");
                throw new IOException("Google sign-in was cancelled or denied.");
            }
            String code = parameters.get("code");
            if (code == null || code.isBlank()) {
                respond(callback, 400, "Google did not return an authorization code.");
                throw new IOException("Google did not return an authorization code.");
            }
            respond(callback, 200, "Google sign-in is complete. You may close this window.");
            return code;
        }
    }

    private String exchangeCode(String code, String redirectUri, String verifier)
            throws IOException, InterruptedException {
        String body = form(Map.of(
                "client_id", clientId,
                "code", code,
                "code_verifier", verifier,
                "redirect_uri", redirectUri,
                "grant_type", "authorization_code"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(TOKEN_ENDPOINT))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IOException("Google could not complete sign-in. Check the OAuth desktop client setup.");
        }
        JsonNode tokenResponse = JSON.readTree(response.body());
        JsonNode token = tokenResponse.get("id_token");
        if (token == null || !token.isTextual() || token.asText().isBlank()) {
            throw new IOException("Google did not return an identity token.");
        }
        return token.asText();
    }

    private VerifiedGoogleIdentity validateIdToken(String token, String expectedNonce)
            throws IOException, InterruptedException {
        HttpRequest keysRequest = HttpRequest.newBuilder(URI.create(JWKS_ENDPOINT))
                .timeout(REQUEST_TIMEOUT).GET().build();
        HttpResponse<String> keysResponse = httpClient.send(keysRequest,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (keysResponse.statusCode() != 200) {
            throw new IOException("Google's signing keys are temporarily unavailable.");
        }
        JWKSet keys;
        try {
            keys = JWKSet.parse(keysResponse.body());
        } catch (java.text.ParseException failure) {
            throw new IOException("Google returned an invalid signing-key set.", failure);
        }
        GoogleIdTokenValidator.Identity identity = new GoogleIdTokenValidator()
                .validate(token, clientId, expectedNonce, keys);
        return new VerifiedGoogleIdentity(identity.subject(), identity.email(),
                identity.firstName(), identity.lastName());
    }

    private static void respond(Socket socket, int status, String message) throws IOException {
        byte[] body = ("<!doctype html><html><body><p>" + message + "</p></body></html>")
                .getBytes(StandardCharsets.UTF_8);
        OutputStream output = socket.getOutputStream();
        String response = "HTTP/1.1 " + status + (status == 200 ? " OK" : " Bad Request")
                + "\r\nContent-Type: text/html; charset=utf-8\r\nConnection: close\r\nContent-Length: "
                + body.length + "\r\n\r\n";
        output.write(response.getBytes(StandardCharsets.US_ASCII));
        output.write(body);
        output.flush();
    }

    private static String randomUrlToken(int byteCount) {
        byte[] bytes = new byte[byteCount];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static boolean validState(String expected, String returned) {
        return expected != null && returned != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                returned.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] sha256(byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input);
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by this Java runtime.", impossible);
        }
    }

    private static String form(Map<String, String> values) {
        return values.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(java.util.stream.Collectors.joining("&"));
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> values = new HashMap<>();
        if (query == null || query.isBlank()) {
            return values;
        }
        for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);
            values.put(decode(pair[0]), pair.length == 2 ? decode(pair[1]) : "");
        }
        return values;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private record VerifiedGoogleIdentity(String subject, String email, String firstName, String lastName) {
    }
}
