package ca.utoronto.csc207.geochallenge.usecases.challenge;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Input data for the get daily result use case. Controller creates one of this and passes it to the
 * interactor. It has user id and date.
 */
public class GetDailyResultInputData {
  private final UUID userId;
  private final LocalDate date;

  /**
   * Identifies the player and challenge date whose result should be retrieved.
   *
   * @param userId ID of the player whose data is being accessed
   * @param date date that identifies the daily challenge
   */
  public GetDailyResultInputData(UUID userId, LocalDate date) {
    this.userId = userId;
    this.date = date;
  }

  /**
   * Returns the user ID.
   *
   * @return player's stable account ID
   */
  public UUID getUserId() {
    return userId;
  }

  /**
   * Returns the date.
   *
   * @return date of the daily challenge
   */
  public LocalDate getDate() {
    return date;
  }
}
