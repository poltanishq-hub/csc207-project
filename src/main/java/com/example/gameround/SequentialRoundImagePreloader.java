package com.example.gameround;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Loads round images in order, retrying unsuccessful searches with backoff.
 *
 * @param <T> type of image result produced by a successful search
 */
public final class SequentialRoundImagePreloader<T> {

  /**
   * Searches one batch of candidate images for a round.
   *
   * @param <T> type of image result produced by a successful search
   */
  @FunctionalInterface
  public interface BatchSearch<T> {
    /**
     * Returns the next image found for the numbered round.
     *
     * @param roundNumber one-based round number
     * @return image result for the round, or {@code null} if the batch found no usable image
     * @throws Exception if the image search fails
     */
    T search(int roundNumber) throws Exception;
  }

  /** Waits between successive image searches. */
  @FunctionalInterface
  public interface Sleeper {
    /**
     * Waits for the specified retry delay.
     *
     * @param milliseconds length of the pause in milliseconds
     * @throws InterruptedException if the waiting thread is interrupted
     */
    void sleep(long milliseconds) throws InterruptedException;
  }

  /** Receives details of an unsuccessful batch before the next attempt. */
  @FunctionalInterface
  public interface RetryListener {
    /**
     * Reports the failed batch and the delay before retrying it.
     *
     * @param roundNumber one-based round number
     * @param failedBatchNumber number of unsuccessful batches for this round, starting at one
     * @param failure exception raised by the failed search attempt
     * @param nextDelayMilliseconds pause in milliseconds before the next search attempt
     */
    void onRetry(
        int roundNumber, int failedBatchNumber, Exception failure, long nextDelayMilliseconds);
  }

  /**
   * Receives each successfully loaded round in sequence.
   *
   * @param <T> type of image result produced by a successful search
   */
  @FunctionalInterface
  public interface RoundReady<T> {
    /**
     * Publishes the loaded result for the numbered round.
     *
     * @param roundNumber one-based round number
     * @param result loaded image result for the numbered round
     */
    void accept(int roundNumber, T result);
  }

  private final BatchSearch<T> batchSearch;
  private final Sleeper sleeper;
  private final RetryListener retryListener;

  private final long initialRetryDelayMilliseconds;
  private final long maximumRetryDelayMilliseconds;

  /**
   * Configures the image search, retry callbacks, and limits on the retry delay.
   *
   * @param batchSearch operation that searches one batch of candidate images
   * @param sleeper operation used to wait between failed search attempts
   * @param retryListener receives the attempt number and delay after a failed batch
   * @param initialRetryDelayMilliseconds positive delay after the first failed batch, in
   *     milliseconds
   * @param maximumRetryDelayMilliseconds upper bound on the retry delay, in milliseconds
   */
  public SequentialRoundImagePreloader(
      BatchSearch<T> batchSearch,
      Sleeper sleeper,
      RetryListener retryListener,
      long initialRetryDelayMilliseconds,
      long maximumRetryDelayMilliseconds) {

    this.batchSearch = Objects.requireNonNull(batchSearch, "Batch search cannot be null.");

    this.sleeper = Objects.requireNonNull(sleeper, "Sleeper cannot be null.");

    this.retryListener = Objects.requireNonNull(retryListener, "Retry listener cannot be null.");

    if (initialRetryDelayMilliseconds <= 0) {
      throw new IllegalArgumentException("Initial retry delay must be positive.");
    }

    if (maximumRetryDelayMilliseconds < initialRetryDelayMilliseconds) {

      throw new IllegalArgumentException(
          "Maximum retry delay must be at least " + "the initial retry delay.");
    }

    this.initialRetryDelayMilliseconds = initialRetryDelayMilliseconds;

    this.maximumRetryDelayMilliseconds = maximumRetryDelayMilliseconds;
  }

  /**
   * Keeps retrying the same round until it successfully obtains a non-null image result.
   *
   * <p>One call to batchSearch.search() represents one batch of 25 candidate-location attempts in
   * GeoChallenge.
   *
   * @param roundNumber one-based round number
   * @param cancelled predicate checked between attempts and before publishing an image
   * @return the first non-null image result for this round
   * @throws InterruptedException if loading is cancelled or the thread is interrupted
   */
  public T loadRoundUntilSuccess(int roundNumber, BooleanSupplier cancelled)
      throws InterruptedException {

    validateRoundNumber(roundNumber);

    Objects.requireNonNull(cancelled, "Cancellation supplier cannot be null.");

    int failedBatchNumber = 0;

    long retryDelay = initialRetryDelayMilliseconds;

    while (true) {

      checkCancellation(roundNumber, cancelled);

      try {

        T result = batchSearch.search(roundNumber);

        if (result == null) {
          throw new IllegalStateException("Image search returned null for round " + roundNumber);
        }

        checkCancellation(roundNumber, cancelled);

        return result;

      } catch (InterruptedException exception) {

        Thread.currentThread().interrupt();

        throw exception;

      } catch (Exception exception) {

        checkCancellation(roundNumber, cancelled);

        failedBatchNumber++;

        retryListener.onRetry(roundNumber, failedBatchNumber, exception, retryDelay);

        try {

          sleeper.sleep(retryDelay);

        } catch (InterruptedException interruption) {

          Thread.currentThread().interrupt();

          throw interruption;
        }

        retryDelay = nextDelay(retryDelay);
      }
    }
  }

  /**
   * Searches the supplied rounds in ascending order.
   *
   * <p>A later round cannot start until the current round has successfully loaded and been
   * published.
   *
   * @param rounds positive round numbers in strictly increasing order
   * @param cancelled predicate checked between attempts and before publishing an image
   * @param roundReady callback that receives each image before the next round starts loading
   * @throws InterruptedException if loading is cancelled or the thread is interrupted
   */
  public void preloadSequentially(
      List<Integer> rounds, BooleanSupplier cancelled, RoundReady<T> roundReady)
      throws InterruptedException {

    Objects.requireNonNull(rounds, "Round list cannot be null.");

    Objects.requireNonNull(cancelled, "Cancellation supplier cannot be null.");

    Objects.requireNonNull(roundReady, "Round-ready callback cannot be null.");

    validateRoundSequence(rounds);

    for (Integer roundNumber : rounds) {

      checkCancellation(roundNumber, cancelled);

      T result = loadRoundUntilSuccess(roundNumber, cancelled);

      checkCancellation(roundNumber, cancelled);

      // Publish this round before beginning the next one.
      roundReady.accept(roundNumber, result);
    }
  }

  private void validateRoundNumber(int roundNumber) {

    if (roundNumber < 1) {
      throw new IllegalArgumentException("Round number must be positive.");
    }
  }

  private void validateRoundSequence(List<Integer> rounds) {

    Set<Integer> seen = new HashSet<>();

    int previousRound = 0;

    for (Integer roundNumber : rounds) {

      if (roundNumber == null || roundNumber < 1) {
        throw new IllegalArgumentException("Round numbers must be positive.");
      }

      if (!seen.add(roundNumber) || roundNumber <= previousRound) {

        throw new IllegalArgumentException(
            "Round numbers must be unique " + "and strictly increasing.");
      }

      previousRound = roundNumber;
    }
  }

  private long nextDelay(long currentDelay) {

    if (currentDelay >= maximumRetryDelayMilliseconds / 2) {
      return maximumRetryDelayMilliseconds;
    }

    return Math.min(currentDelay * 2, maximumRetryDelayMilliseconds);
  }

  private void checkCancellation(int roundNumber, BooleanSupplier cancelled)
      throws InterruptedException {

    if (Thread.currentThread().isInterrupted() || cancelled.getAsBoolean()) {

      throw new InterruptedException("Preloading cancelled during round " + roundNumber);
    }
  }
}
