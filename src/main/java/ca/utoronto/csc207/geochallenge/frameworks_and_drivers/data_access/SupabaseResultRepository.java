package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.api.HttpTransport;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.ResultRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Concrete implementation of {@link ResultRepository} communicating with Supabase PostgREST API.
 */
public final class SupabaseResultRepository implements ResultRepository {
    private final SupabaseRestClient restClient;

    public SupabaseResultRepository(SupabaseConfiguration configuration,
                                    HttpTransport httpTransport,
                                    SupabaseSessionStore sessionStore) {
        this(new SupabaseRestClient(configuration, httpTransport, sessionStore));
    }

    public SupabaseResultRepository(SupabaseRestClient restClient) {
        this.restClient = Objects.requireNonNull(restClient, "REST client is required.");
    }

    @Override
    public Optional<DailyResult> resultFor(UUID userId, LocalDate date) {
        Objects.requireNonNull(userId, "User ID is required.");
        Objects.requireNonNull(date, "Date is required.");

        String select = SupabaseRestClient.encode(
                "id,user_id,challenge_date,total_score,completed_at,"
                        + "geochallenge_round_results(round_number,location_id,guess_lat,guess_lon,distance_km,score)");
        String path = "rest/v1/geochallenge_daily_results?select=" + select
                + "&user_id=eq." + userId
                + "&challenge_date=eq." + date;

        HttpResponseData response = restClient.get(path);
        if (!SupabaseRestClient.isSuccess(response)) {
            throw new DataAccessException("Failed to load daily challenge result.");
        }

        JsonNode rows = restClient.readTree(response.getBody());
        if (!rows.isArray()) {
            throw new DataAccessException("Unexpected response format while loading result.");
        }
        if (rows.isEmpty()) {
            return Optional.empty();
        }

        JsonNode row = rows.get(0);
        try {
            return Optional.of(SupabaseResultMapper.parseDailyResult(
                    row, row.get("geochallenge_round_results")));
        }
        catch (IllegalArgumentException exception) {
            throw new DataAccessException("Stored daily result failed domain validation.", exception);
        }
    }

    @Override
    public void saveCompletedResult(DailyResult result) {
        Objects.requireNonNull(result, "Result is required.");

        ObjectMapper mapper = restClient.objectMapper();
        ObjectNode dailyBody = mapper.createObjectNode();
        dailyBody.put("id", result.getId().toString());
        dailyBody.put("user_id", result.getUserId().toString());
        dailyBody.put("challenge_date", result.getChallengeDate().toString());
        dailyBody.put("total_score", result.getTotalScore());
        dailyBody.put("completed_at", result.getCompletedAt().toString());

        HttpResponseData dailyResponse = restClient.post(
                "rest/v1/geochallenge_daily_results",
                dailyBody.toString(),
                "return=minimal");

        if (dailyResponse.getStatusCode() == 409) {
            throw new IllegalStateException("A completed result already exists for user "
                    + result.getUserId() + " on " + result.getChallengeDate());
        }
        if (!SupabaseRestClient.isSuccess(dailyResponse)) {
            throw new DataAccessException("Could not save daily challenge result.");
        }

        ArrayNode roundsBody = mapper.createArrayNode();
        for (RoundResult round : result.getRoundResults()) {
            ObjectNode roundNode = roundsBody.addObject();
            roundNode.put("daily_result_id", result.getId().toString());
            roundNode.put("round_number", round.getRoundNumber());
            roundNode.put("location_id", round.getLocationId());
            roundNode.put("guess_lat", round.getGuess().getLatitude());
            roundNode.put("guess_lon", round.getGuess().getLongitude());
            roundNode.put("distance_km", round.getDistanceKm());
            roundNode.put("score", round.getScore());
        }

        HttpResponseData roundsResponse = restClient.post(
                "rest/v1/geochallenge_round_results",
                roundsBody.toString(),
                "return=minimal");

        if (!SupabaseRestClient.isSuccess(roundsResponse)) {
            throw new DataAccessException("Could not save round breakdown results.");
        }
    }
}
