package ca.utoronto.csc207.geochallenge.usecases.friends;

/** Output boundary implemented by the friends presenter. */
public interface ManageFriendsOutputBoundary {
  /**
   * Presents the current friends list and action feedback.
   *
   * @param outputData updated friends list and action feedback
   */
  void prepareSuccessView(ManageFriendsOutputData outputData);

  /**
   * Presents a failure to load or update friendships.
   *
   * @param errorMessage explanation suitable for display to the player
   */
  void prepareFailView(String errorMessage);
}
