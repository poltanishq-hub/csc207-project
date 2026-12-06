package ca.utoronto.csc207.geochallenge.usecases.challenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import java.util.Optional;

/** Outcomes of playing and persisting a daily game, independent of any UI toolkit. */
public interface DailyGameOutputBoundary {
  /** Reports the existing result, or an empty value if play can begin. */
  void savedGameChecked(Optional<DailyResult> saved);

  /** Publishes a photo together with its capture position and attribution. */
  void photoLoaded(RoundPhotoSource.Photo photo);

  /** Publishes the scored or missed round after it has been recorded. */
  void roundFinished(FinishRoundOutputData round);

  /** Reports the persisted result, including a previously saved copy on retry. */
  void gameSaved(DailyResult result);

  /** Reports that the initial saved-game lookup can be retried. */
  void lookupFailed();

  /** Reports a configuration message, or null for an unavailable photo. */
  void photoFailed(String reason);

  /** Reports that the completed game remains available to save again. */
  void saveFailed();
}
