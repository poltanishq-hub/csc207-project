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

  /** Identifies the player and challenge date whose result should be retrieved. */
  public GetDailyResultInputData(UUID userId, LocalDate date) {
    this.userId = userId;
    this.date = date;
  }

  public UUID getUserId() {
    return userId;
  }

  public LocalDate getDate() {
    return date;
  }
}
