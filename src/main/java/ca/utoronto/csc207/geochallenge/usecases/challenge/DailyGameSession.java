package ca.utoronto.csc207.geochallenge.usecases.challenge;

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

  /**
   * Starts the player's session for the daily targets selected using the supplied clock.
   *
   * @param player ID of the player taking the daily challenge
   * @param clock clock used to pin the Toronto challenge date and timestamp completion
   * @param results repository used to look up and save completed challenges
   */
  public DailyGameSession(UUID player, Clock clock, ResultRepository results) {
    this.player = player;
    this.clock = clock;
    this.results = results;
    date = LocalDate.now(clock.withZone(ZoneId.of("America/Toronto")));
    targets = ChallengeTarget.forDate(date);
  }

  /**
   * Looks up the player's previously saved result for this challenge date.
   *
   * @return the saved result, or empty if the player has not completed this challenge
   */
  public Optional<DailyResult> savedResult() {
    return results.resultFor(player, date);
  }

  /**
   * Returns the target for a one-based round number.
   *
   * @param round one-based round number
   * @return the catalogue entry for the requested round
   */
  public ChallengeTarget target(int round) {
    return targets.get(round - 1);
  }

  /**
   * Records a guess or missed round and completes the result after the final round.
   *
   * @param round one-based round number
   * @param guess selected point, or {@code null} for a missed guess
   * @param photoLocation actual capture coordinates used to score a submitted guess
   * @return the recorded guess, distance and score, or a zero-point missed round
   * @throws IllegalStateException if the round is repeated, skipped, or follows the final round
   */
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

  /**
   * Converts the distance in kilometres to round points using exponential decay.
   *
   * @param distanceKm great-circle distance in kilometres
   * @return points rounded to the nearest integer, up to 5000 for a nonnegative distance
   */
  public static int scoreForDistance(double distanceKm) {
    double tuningConstant = 5000.0; // constant used to tune the scoring function
    return (int) Math.round(5000 * Math.exp(-Math.pow(distanceKm / tuningConstant, 2)));
  }

  /**
   * Saves the completed result or recovers the result already stored for that day.
   *
   * @return the persisted result for this player and challenge date
   * @throws IllegalStateException if the challenge is incomplete
   */
  public DailyResult save() {
    if (completed == null) {
      throw new IllegalStateException("Challenge is incomplete.");
    }
    try {
      results.saveCompletedResult(completed);
      return completed;
    } catch (IllegalStateException duplicate) {
      // A previous save may have succeeded even if the client lost its response.
      return savedResult().orElseThrow(() -> duplicate);
    }
  }
}
