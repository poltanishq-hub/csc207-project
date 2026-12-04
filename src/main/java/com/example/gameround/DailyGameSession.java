package com.example.gameround;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.ResultRepository;
import com.example.maps.DistanceCalculator;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Pins the player, targets and date at launch, even if play spans midnight. */
public final class DailyGameSession {
    private final UUID player;
    private final LocalDate date;
    private final Clock clock;
    private final List<String> targets;
    private final List<RoundResult> rounds = new ArrayList<>();
    private DailyResult completed;

    public DailyGameSession(UUID player, Clock clock) {
        this.player = player;
        this.clock = clock;
        date = LocalDate.now(clock.withZone(ZoneId.of("America/Toronto")));
        targets = DailyTargets.forDate(date);
    }

    public String target(int round) {
        return targets.get(round - 1);
    }

    public void record(int round, double[] guess, double[] location, int score) {
        if (round != rounds.size() + 1) {
            throw new IllegalStateException("Rounds must be recorded once, in order.");
        }
        rounds.add(guess == null ? RoundResult.missed(round, target(round))
                : new RoundResult(round, target(round), new GeoPoint(guess[0], guess[1]),
                        DistanceCalculator.calculateDistanceKm(guess, location), score));
        if (round == targets.size()) {
            int total = rounds.stream().mapToInt(RoundResult::getScore).sum();
            completed = new DailyResult(null, player, date, rounds, total, clock.instant());
        }
    }

    public void save(ResultRepository repository) {
        if (completed == null) throw new IllegalStateException("Challenge is incomplete.");
        repository.saveCompletedResult(completed);
    }
}
