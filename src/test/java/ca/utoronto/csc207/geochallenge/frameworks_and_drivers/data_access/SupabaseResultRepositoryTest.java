package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpTransport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseResultRepositoryTest {
    private static final UUID USER_ID = UUID.fromString("2a27783f-2bf7-452c-bd9f-2f2b6fd9909e");
    private static final UUID RESULT_ID = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
    private static final LocalDate DATE = LocalDate.of(2026, 11, 29);

    @Test
    void loadsDailyResultWithFiveOrderedRounds() {
        String responseJson = "[{"
                + "\"id\":\"" + RESULT_ID + "\","
                + "\"user_id\":\"" + USER_ID + "\","
                + "\"challenge_date\":\"2026-11-29\","
                + "\"total_score\":20000,"
                + "\"completed_at\":\"2026-11-29T18:00:00+00:00\","
                + "\"geochallenge_round_results\":["
                + roundJson(5) + "," + roundJson(1) + "," + roundJson(3) + "," + roundJson(2) + "," + roundJson(4)
                + "]}]";

        FakeTransport transport = new FakeTransport(new HttpResponseData(200, responseJson));
        SupabaseResultRepository repository = repository(transport, "token-abc");

        Optional<DailyResult> loaded = repository.resultFor(USER_ID, DATE);

        assertTrue(loaded.isPresent());
        DailyResult result = loaded.get();
        assertEquals(RESULT_ID, result.getId());
        assertEquals(20000, result.getTotalScore());
        assertEquals(5, result.getRoundResults().size());
        assertEquals(1, result.getRoundResults().get(0).getRoundNumber());
        assertEquals(5, result.getRoundResults().get(4).getRoundNumber());
        assertEquals("Bearer token-abc",
                transport.requests.get(0).headers().firstValue("Authorization").orElseThrow());
    }

    @Test
    void readsAMissedRoundWithoutInventingCoordinatesOrDistance() {
        String missed = "{\"round_number\":5,\"location_id\":\"loc_5\",\"guess_lat\":null,"
                + "\"guess_lon\":null,\"distance_km\":null,\"score\":0}";
        String body = "[{\"id\":\"" + RESULT_ID + "\",\"user_id\":\"" + USER_ID + "\","
                + "\"challenge_date\":\"" + DATE + "\",\"completed_at\":\"2026-11-29T18:00:00Z\","
                + "\"total_score\":16000,\"geochallenge_round_results\":["
                + String.join(",", missed, roundJson(2), roundJson(4), roundJson(1), roundJson(3)) + "]}]";
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, body));
        DailyResult loaded = repository(transport, "fixture").resultFor(USER_ID, DATE).orElseThrow();
        RoundResult timeout = loaded.getRoundResults().get(4);
        assertEquals(5, timeout.getRoundNumber());
        assertNull(timeout.getGuess());
        assertEquals(0, timeout.getScore());
        assertEquals(16000, loaded.getTotalScore());
    }

    @Test
    void returnsEmptyWhenNoResultExists() {
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, "[]"));
        SupabaseResultRepository repository = repository(transport, "token-abc");

        Optional<DailyResult> loaded = repository.resultFor(USER_ID, DATE);

        assertFalse(loaded.isPresent());
    }

    @Test
    void savesDailyResultAndFiveRounds() {
        FakeTransport transport = new FakeTransport(
                new HttpResponseData(201, ""));
        SupabaseResultRepository repository = repository(transport, "token-abc");

        DailyResult result = sampleDailyResult();
        repository.saveCompletedResult(result);

        assertEquals(1, transport.requests.size());
        assertEquals("/rest/v1/rpc/geochallenge_save_result", transport.requests.get(0).uri().getPath());
    }

    @Test
    void mapsDuplicateResultConflictToIllegalStateException() {
        FakeTransport transport = new FakeTransport(new HttpResponseData(409, "{\"code\":\"23505\"}"));
        SupabaseResultRepository repository = repository(transport, "token-abc");

        assertThrows(IllegalStateException.class, () -> repository.saveCompletedResult(sampleDailyResult()));
        assertEquals(1, transport.requests.size());
    }

    @Test
    void mapsNetworkFailureToDataAccessException() {
        FakeTransport transport = new FakeTransport();
        transport.ioException = new IOException("Connection reset");
        SupabaseResultRepository repository = repository(transport, "token-abc");

        assertThrows(DataAccessException.class, () -> repository.resultFor(USER_ID, DATE));
    }

    @Test
    void rejectsRequestsWithoutActiveAccessToken() {
        FakeTransport transport = new FakeTransport();
        SupabaseResultRepository repository = repository(transport, null);

        assertThrows(DataAccessException.class, () -> repository.resultFor(USER_ID, DATE));
        assertTrue(transport.requests.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "not-json", "[{}]"})
    void invalidResponseIsReportedAsAnErrorInsteadOfAnUnplayedDay(String body) {
        FakeTransport transport = new FakeTransport(new HttpResponseData(200, body));
        assertThrows(DataAccessException.class, () -> repository(transport, "fixture").resultFor(USER_ID, DATE));
    }

    @Test
    void permissionFailureIsReportedOnBothReadAndSave() {
        FakeTransport transport = new FakeTransport(new HttpResponseData(403, "{}"), new HttpResponseData(403, "{}"));
        SupabaseResultRepository repository = repository(transport, "fixture");
        assertThrows(DataAccessException.class, () -> repository.resultFor(USER_ID, DATE));
        assertThrows(DataAccessException.class, () -> repository.saveCompletedResult(sampleDailyResult()));
    }

    private static DailyResult sampleDailyResult() {
        List<RoundResult> rounds = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            rounds.add(new RoundResult(i, "loc_" + i, new GeoPoint(43.0 + i, -79.0), 10.0, 4000));
        }
        return new DailyResult(RESULT_ID, USER_ID, DATE, rounds, 20000, Instant.parse("2026-11-29T18:00:00Z"));
    }

    private static String roundJson(int roundNumber) {
        return "{\"round_number\":" + roundNumber
                + ",\"location_id\":\"loc_" + roundNumber + "\""
                + ",\"guess_lat\":43.65,\"guess_lon\":-79.38,\"distance_km\":12.5,\"score\":4000}";
    }

    private static SupabaseResultRepository repository(FakeTransport transport, String accessToken) {
        SupabaseConfiguration config = new SupabaseConfiguration("https://project.supabase.co", "publishable-key");
        SupabaseSessionStore sessionStore = new SupabaseSessionStore();
        sessionStore.setAccessToken(accessToken);
        return new SupabaseResultRepository(config, transport, sessionStore);
    }

    private static final class FakeTransport implements HttpTransport {
        private final Queue<HttpResponseData> responses = new ArrayDeque<>();
        private final List<HttpRequest> requests = new ArrayList<>();
        private IOException ioException;

        FakeTransport(HttpResponseData... responseData) {
            for (HttpResponseData response : responseData) {
                responses.add(response);
            }
        }

        @Override
        public HttpResponseData send(HttpRequest request) throws IOException {
            requests.add(request);
            if (ioException != null) {
                throw ioException;
            }
            return responses.remove();
        }
    }
}
