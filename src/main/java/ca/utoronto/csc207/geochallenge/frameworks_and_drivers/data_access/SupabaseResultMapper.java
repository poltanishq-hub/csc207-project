package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Shared JSON mapping helpers for Supabase daily and round result payloads. */
final class SupabaseResultMapper {

    private SupabaseResultMapper() {
        // Utility class.
    }

    static DailyResult parseDailyResult(JsonNode dailyNode, JsonNode roundsArrayNode) {
        UUID id = parseUuid(textAt(dailyNode, "id"));
        UUID userId = parseUuid(textAt(dailyNode, "user_id"));
        LocalDate date = LocalDate.parse(requireText(dailyNode, "challenge_date"));
        int totalScore = requireInt(dailyNode, "total_score");
        Instant completedAt = parseTimestamp(requireText(dailyNode, "completed_at"));
        List<RoundResult> rounds = parseRounds(roundsArrayNode);
        return new DailyResult(id, userId, date, rounds, totalScore, completedAt);
    }

    static List<RoundResult> parseRounds(JsonNode roundsArrayNode) {
        if (roundsArrayNode == null || !roundsArrayNode.isArray()) {
            throw new DataAccessException("Missing round results in server response.");
        }
        List<RoundResult> rounds = new ArrayList<>(roundsArrayNode.size());
        for (JsonNode node : roundsArrayNode) {
            int roundNumber = requireInt(node, "round_number");
            String locationId = requireText(node, "location_id");
            if (node.path("guess_lat").isNull() && node.path("guess_lon").isNull()
                    && node.path("distance_km").isNull() && requireInt(node, "score") == 0) {
                rounds.add(RoundResult.missed(roundNumber, locationId));
                continue;
            }
            double guessLat = requireDouble(node, "guess_lat");
            double guessLon = requireDouble(node, "guess_lon");
            double distanceKm = requireDouble(node, "distance_km");
            int score = requireInt(node, "score");
            rounds.add(new RoundResult(roundNumber, locationId, new GeoPoint(guessLat, guessLon), distanceKm, score));
        }
        rounds.sort(Comparator.comparingInt(RoundResult::getRoundNumber));
        return rounds;
    }

    static Instant parseTimestamp(String isoTimestamp) {
        return OffsetDateTime.parse(isoTimestamp).toInstant();
    }

    static UUID parseUuid(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new DataAccessException("Missing UUID field in server response.");
        }
        try {
            return UUID.fromString(value.trim());
        }
        catch (IllegalArgumentException exception) {
            throw new DataAccessException("Invalid UUID format in server response.", exception);
        }
    }

    static String requireText(JsonNode node, String field) {
        String value = textAt(node, field);
        if (value == null || value.trim().isEmpty()) {
            throw new DataAccessException("Missing field '" + field + "' in server response.");
        }
        return value;
    }

    static String textAt(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        JsonNode child = node.get(field);
        return child.isTextual() ? child.asText() : null;
    }

    static int requireInt(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field) || !node.get(field).isNumber()) {
            throw new DataAccessException("Missing numeric field '" + field + "' in server response.");
        }
        return node.get(field).asInt();
    }

    static double requireDouble(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field) || !node.get(field).isNumber()) {
            throw new DataAccessException("Missing numeric field '" + field + "' in server response.");
        }
        return node.get(field).asDouble();
    }
}
