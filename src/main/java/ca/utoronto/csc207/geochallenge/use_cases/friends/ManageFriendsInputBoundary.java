package ca.utoronto.csc207.geochallenge.use_cases.friends;

import java.util.UUID;

/** Input boundary for viewing, adding, and removing friends. */
public interface ManageFriendsInputBoundary {
    void loadFriends(UUID userId);

    void addFriend(AddFriendInputData inputData);

    void removeFriend(RemoveFriendInputData inputData);
}
