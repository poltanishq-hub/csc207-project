package ca.utoronto.csc207.geochallenge.use_cases.friends;

/** Output boundary implemented by the friends presenter. */
public interface ManageFriendsOutputBoundary {
    void prepareSuccessView(ManageFriendsOutputData outputData);

    void prepareFailView(String errorMessage);
}
