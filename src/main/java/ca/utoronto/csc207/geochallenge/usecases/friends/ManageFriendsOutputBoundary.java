package ca.utoronto.csc207.geochallenge.usecases.friends;

/** Output boundary implemented by the friends presenter. */
public interface ManageFriendsOutputBoundary {
  /** Presents the current friends list and action feedback. */
  void prepareSuccessView(ManageFriendsOutputData outputData);

  /** Presents a failure to load or update friendships. */
  void prepareFailView(String errorMessage);
}
