package ca.utoronto.csc207.geochallenge.usecases.challenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.entities.RoundScoring;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** One player's ordered guesses for the Toronto date pinned when they entered the challenge. */
public final class DailyGameSession implements DailyGameInputBoundary {
  private final DailyGameOutputBoundary output;
  private final Supplier<RoundPhotoSource> photoFactory;
  private RoundPhotoSource photos;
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
   * @param photoFactory lazy source of attributed round images
   * @param output receives gameplay outcomes and recoverable failures
   */
  public DailyGameSession(
      UUID player,
      Clock clock,
      ResultRepository results,
      Supplier<RoundPhotoSource> photoFactory,
      DailyGameOutputBoundary output) {
    this.player = player;
    this.clock = clock;
    this.results = results;
    this.output = output;
    this.photoFactory = photoFactory;
    date = LocalDate.now(clock.withZone(ZoneId.of("America/Toronto")));
    targets = ChallengeTarget.forDate(date);
  }

  /**
   * Looks up the player's previously saved result for this challenge date.
   *
   * @return the saved result, or empty if the player has not completed this challenge
   */
  private Optional<DailyResult> savedResult() {
    return results.resultFor(player, date);
  }

  /**
   * Returns the target for a one-based round number.
   *
   * @param round one-based round number
   * @return the catalogue entry for the requested round
   */
  private ChallengeTarget target(int round) {
    return targets.get(round - 1);
  }

  @Override
  public void checkSavedGame() {
    Optional<DailyResult> saved;
    try {
      saved = savedResult();
    } catch (RuntimeException unavailable) {
      output.lookupFailed();
      return;
    }
    output.savedGameChecked(saved);
  }

  @Override
  public void loadPhoto(int round) {
    ChallengeTarget target = target(round);
    if (photos == null) {
      try {
        photos = photoFactory.get();
      } catch (RuntimeException configurationError) {
        output.photoFailed(configurationError.getMessage());
        return;
      }
    }
    RoundPhotoSource.Photo photo;
    try {
      photo = photos.load(target);
      if (photo == null || photo.image == null || photo.position == null) {
        output.photoFailed(null);
        return;
      }
    } catch (Exception unavailable) {
      if (unavailable instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      output.photoFailed(null);
      return;
    }
    output.photoLoaded(photo);
  }

  @Override
  public void finishRound(FinishRoundInputData input) {
    int round = input.round;
    GeoPoint guess = input.guess;
    if (round != rounds.size() + 1 || round > targets.size()) {
      throw new IllegalStateException("Rounds must be recorded once, in order.");
    }
    ChallengeTarget target = target(round);
    String id = target.id;
    RoundResult result;
    if (guess == null) {
      result = RoundResult.missed(round, id);
    } else {
      double distance = guess.distanceTo(input.photoLocation);
      result = new RoundResult(round, id, guess, distance, RoundScoring.scoreForDistance(distance));
    }
    rounds.add(result);
    if (rounds.size() == targets.size()) {
      int total = rounds.stream().mapToInt(RoundResult::getScore).sum();
      completed = new DailyResult(null, player, date, rounds, total, clock.instant());
    }
    output.roundFinished(new FinishRoundOutputData(result, target.name, targets.size()));
  }

  @Override
  public void saveGame() {
    if (completed == null) {
      throw new IllegalStateException("Challenge is incomplete.");
    }
    DailyResult saved;
    try {
      saved = save();
    } catch (RuntimeException unavailable) {
      output.saveFailed();
      return;
    }
    output.gameSaved(saved);
  }

  /**
   * Saves the completed result or recovers the result already stored for that day.
   *
   * @return the persisted result for this player and challenge date
   */
  private DailyResult save() {
    try {
      results.saveCompletedResult(completed);
      return completed;
    } catch (IllegalStateException duplicate) {
      // A previous save may have succeeded even if the client lost its response.
      return savedResult().orElseThrow(() -> duplicate);
    }
  }
}
