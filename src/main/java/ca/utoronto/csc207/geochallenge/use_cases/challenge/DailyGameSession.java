package ca.utoronto.csc207.geochallenge.use_cases.challenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** One player's ordered guesses for the Toronto date pinned when they entered the challenge. */
public final class DailyGameSession {
    private final UUID player;
    private final Clock clock;
    private final LocalDate date;
    private final ResultRepository results;
    private final List<ChallengeTarget> targets;
    private final List<RoundResult> rounds = new ArrayList<>();
    private DailyResult completed;

    public DailyGameSession(UUID player, Clock clock, ResultRepository results) {
        this.player = player;
        this.clock = clock;
        this.results = results;
        date = LocalDate.now(clock.withZone(ZoneId.of("America/Toronto")));
        targets = ChallengeTarget.forDate(date);
    }

    public Optional<DailyResult> savedResult() {
        return results.resultFor(player, date);
    }

    public ChallengeTarget target(int round) {
        return targets.get(round - 1);
    }

    public RoundResult finishRound(int round, GeoPoint guess, GeoPoint photoLocation) {
        if (round != rounds.size() + 1 || round > targets.size()) {
            throw new IllegalStateException("Rounds must be recorded once, in order.");
        }
        String id = target(round).id;
        RoundResult result;
        if (guess == null) {
            result = RoundResult.missed(round, id);
        } else {
            double distance = guess.distanceTo(photoLocation);
            result = new RoundResult(round, id, guess, distance, scoreForDistance(distance));
        }
        rounds.add(result);
        if (rounds.size() == targets.size()) {
            int total = rounds.stream().mapToInt(RoundResult::getScore).sum();
            completed = new DailyResult(null, player, date, rounds, total, clock.instant());
        }
        return result;
    }

    public static int scoreForDistance(double distanceKm) {
        return (int) Math.round(5000 * Math.exp(-distanceKm / 2000.0));
    }

    public DailyResult save() {
        if (completed == null) throw new IllegalStateException("Challenge is incomplete.");
        try {
            results.saveCompletedResult(completed);
            return completed;
        } catch (IllegalStateException duplicate) {
            // A previous save may have succeeded even if the client lost its response.
            return savedResult().orElseThrow(() -> duplicate);
        }
    }
}
