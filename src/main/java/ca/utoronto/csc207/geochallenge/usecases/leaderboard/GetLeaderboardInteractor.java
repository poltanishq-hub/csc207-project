package ca.utoronto.csc207.geochallenge.usecases.leaderboard;

import ca.utoronto.csc207.geochallenge.entities.LeaderboardEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Use-case interactor for retrieving global or friends-only daily leaderboards. */
public final class GetLeaderboardInteractor implements GetLeaderboardInputBoundary {
  private final LeaderboardRepository leaderboardRepository;
  private final GetLeaderboardOutputBoundary outputBoundary;

  /**
   * Connects leaderboard queries to their repository and output boundary.
   *
   * @param leaderboardRepository source of global and friends-only rankings
   * @param outputBoundary presenter that receives the result or a user-facing failure
   */
  public GetLeaderboardInteractor(
      LeaderboardRepository leaderboardRepository, GetLeaderboardOutputBoundary outputBoundary) {
    this.leaderboardRepository =
        Objects.requireNonNull(leaderboardRepository, "Leaderboard repository is required.");
    this.outputBoundary = Objects.requireNonNull(outputBoundary, "Output boundary is required.");
  }

  @Override
  public void execute(GetLeaderboardInputData inputData) {
    if (inputData == null || inputData.getChallengeDate() == null || inputData.getScope() == null) {
      outputBoundary.prepareFailView("Challenge date and leaderboard view are required.");
      return;
    }

    LocalDate date = inputData.getChallengeDate();
    LeaderboardScope scope = inputData.getScope();
    UUID requesterId = inputData.getRequesterUserId();

    if (scope == LeaderboardScope.FRIENDS && requesterId == null) {
      outputBoundary.prepareFailView("Please log in to view your friends leaderboard.");
      return;
    }

    try {
      List<LeaderboardEntry> entries =
          scope == LeaderboardScope.GLOBAL
              ? leaderboardRepository.globalLeaderboard(date)
              : leaderboardRepository.friendsLeaderboard(requesterId, date);

      outputBoundary.prepareSuccessView(
          new GetLeaderboardOutputData(date, scope, entries, requesterId));
    } catch (RuntimeException exception) {
      outputBoundary.prepareFailView("Could not load the leaderboard. Please try again.");
    }
  }
}
