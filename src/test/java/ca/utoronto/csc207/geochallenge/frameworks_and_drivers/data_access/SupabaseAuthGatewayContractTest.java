package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access;

import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.use_cases.auth.AuthenticationFailure;
import ca.utoronto.csc207.geochallenge.use_cases.auth.AuthenticationResult;
import ca.utoronto.csc207.geochallenge.use_cases.auth.LoginRequest;
import ca.utoronto.csc207.geochallenge.use_cases.auth.RegistrationRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Contract tests at the HTTP adapter boundary; no network connection is opened. */
class SupabaseAuthGatewayContractTest {
    private static final String USER_ID = "2a27783f-2bf7-452c-bd9f-2f2b6fd9909e";
    private static final String AUTH_RESPONSE = "{\"access_token\":\"token-123\",\"user\":{\"id\":\""
            + USER_ID + "\"}}";

    @Test
    void mapsDuplicateEmailWithoutAttemptingToLoadAProfile() {
        RecordingTransport transport = new RecordingTransport(new HttpResponseData(
                400, "{\"message\":\"User already registered\"}"));

        AuthenticationResult result = gateway(transport).register(new RegistrationRequest(
                "traveler_1", "Traveler", "traveler@example.com", "password1".toCharArray()));

        assertFalse(result.isSuccess());
        assertEquals(AuthenticationFailure.EMAIL_UNAVAILABLE, result.getFailure().orElseThrow());
        assertEquals(1, transport.requests.size());
        assertEquals("/auth/v1/signup", transport.requests.get(0).uri().getPath());
    }

    @Test
    void rejectsAnUnauthorizedProfileAfterOtherwiseSuccessfulLogin() {
        RecordingTransport transport = new RecordingTransport(
                new HttpResponseData(200, AUTH_RESPONSE), new HttpResponseData(401, "{}"));

        AuthenticationResult result = gateway(transport).login(
                new LoginRequest("traveler@example.com", "password1".toCharArray()));

        assertFalse(result.isSuccess());
        assertEquals(AuthenticationFailure.INVALID_CREDENTIALS, result.getFailure().orElseThrow());
        assertEquals(2, transport.requests.size());
        assertEquals("Bearer token-123", transport.requests.get(1).headers()
                .firstValue("Authorization").orElseThrow());
    }

    @Test
    void rejectsProfileBelongingToADifferentUserInsteadOfTrustingResponseData() {
        String profile = "[{\"user_id\":\"b9cc1e86-487b-48f4-872e-c34ea7167c2d\","
                + "\"username\":\"other\",\"display_name\":\"Other\"}]";
        RecordingTransport transport = new RecordingTransport(
                new HttpResponseData(200, AUTH_RESPONSE), new HttpResponseData(200, profile));

        AuthenticationResult result = gateway(transport).login(
                new LoginRequest("traveler@example.com", "password1".toCharArray()));

        assertFalse(result.isSuccess());
        assertEquals(AuthenticationFailure.UNEXPECTED_FAILURE, result.getFailure().orElseThrow());
    }

    @Test
    void logoutIsLocalAndNeverIssuesAnHttpRequest() {
        RecordingTransport transport = new RecordingTransport();

        gateway(transport).logout();

        assertTrue(transport.requests.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"400,INVALID_INPUT", "409,INVALID_INPUT", "422,INVALID_INPUT",
            "429,SERVICE_UNAVAILABLE", "503,SERVICE_UNAVAILABLE", "404,UNEXPECTED_FAILURE"})
    void signupMapsProviderStatusWithoutStartingAProfileLookup(int status, AuthenticationFailure expected) {
        RecordingTransport transport = new RecordingTransport(new HttpResponseData(status, "{}"));
        AuthenticationResult result = gateway(transport).register(new RegistrationRequest(
                "traveler_1", "Traveler", "traveler@example.com", "password1".toCharArray()));
        assertEquals(expected, result.getFailure().orElseThrow());
        assertEquals(1, transport.requests.size());
    }

    @ParameterizedTest
    @CsvSource({"400,INVALID_CREDENTIALS", "403,INVALID_CREDENTIALS", "429,SERVICE_UNAVAILABLE",
            "500,SERVICE_UNAVAILABLE", "404,UNEXPECTED_FAILURE"})
    void loginDistinguishesRejectedCredentialsFromUnavailableService(int status, AuthenticationFailure expected) {
        RecordingTransport transport = new RecordingTransport(new HttpResponseData(status, "{}"));
        AuthenticationResult result = gateway(transport).login(
                new LoginRequest("traveler@example.com", "password1".toCharArray()));
        assertEquals(expected, result.getFailure().orElseThrow());
        assertEquals(1, transport.requests.size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "{}", "[{}]"})
    void unusablePublicProfileDoesNotInstallAnAccessToken(String body) {
        SupabaseSessionStore store = new SupabaseSessionStore();
        RecordingTransport transport = new RecordingTransport(
                new HttpResponseData(200, AUTH_RESPONSE), new HttpResponseData(200, body));
        SupabaseAuthGateway gateway = new SupabaseAuthGateway(
                new SupabaseConfiguration("https://project.supabase.co", "fixture"), transport, store);
        AuthenticationResult result = gateway.login(new LoginRequest("traveler@example.com", "password1".toCharArray()));
        assertEquals(AuthenticationFailure.UNEXPECTED_FAILURE, result.getFailure().orElseThrow());
        assertTrue(store.getAccessToken().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void interruptedAccountRequestPreservesTheInterruptAndLeavesTheSessionEmpty(boolean registering) {
        SupabaseSessionStore store = new SupabaseSessionStore();
        SupabaseAuthGateway gateway = new SupabaseAuthGateway(
                new SupabaseConfiguration("https://project.supabase.co", "fixture"),
                request -> { throw new InterruptedException("cancelled"); }, store);
        try {
            AuthenticationResult result = registering
                    ? gateway.register(new RegistrationRequest("traveler_1", "Traveler", "traveler@example.com",
                            "password1".toCharArray()))
                    : gateway.login(new LoginRequest("traveler@example.com", "password1".toCharArray()));
            assertTrue(Thread.currentThread().isInterrupted());
            assertEquals(AuthenticationFailure.SERVICE_UNAVAILABLE, result.getFailure().orElseThrow());
            assertTrue(store.getAccessToken().isEmpty());
        } finally {
            Thread.interrupted();
        }
    }

    private static SupabaseAuthGateway gateway(RecordingTransport transport) {
        return new SupabaseAuthGateway(
                new SupabaseConfiguration("https://project.supabase.co", "publishable-key"), transport);
    }

    private static final class RecordingTransport implements HttpTransport {
        private final Queue<HttpResponseData> responses = new ArrayDeque<>();
        private final List<HttpRequest> requests = new ArrayList<>();

        RecordingTransport(HttpResponseData... responseData) {
            for (HttpResponseData response : responseData) {
                responses.add(response);
            }
        }

        @Override
        public HttpResponseData send(HttpRequest request) throws IOException {
            requests.add(request);
            return responses.remove();
        }
    }
}
