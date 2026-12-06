package ca.utoronto.csc207.geochallenge.usecases.challenge;

/** Player actions supported by one daily challenge. */
public interface DailyGameInputBoundary {
  /** Looks up a previously completed game before starting any map or photo services. */
  void checkSavedGame();

  /** Loads the photo for a one-based round, including retries of the same round. */
  void loadPhoto(int round);

  /** Records one guess or timeout and publishes its reveal. */
  void finishRound(FinishRoundInputData input);

  /** Persists the completed game or recovers its previously saved result. */
  void saveGame();
}
