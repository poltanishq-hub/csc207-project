package ca.utoronto.csc207.geochallenge.use_cases.friends;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.InMemoryFriendshipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManageFriendsInteractorTest {
    private UUID meId;
    private UUID aliceId;
    private InMemoryFriendshipRepository repository;
    private RecordingPresenter presenter;
    private ManageFriendsInteractor interactor;

    @BeforeEach
    void setUp() {
        meId = UUID.randomUUID();
        aliceId = UUID.randomUUID();
        repository = new InMemoryFriendshipRepository();
        repository.registerProfile(new PlayerProfile(meId, "me", "Me"));
        repository.registerProfile(new PlayerProfile(aliceId, "alice", "Alice"));
        presenter = new RecordingPresenter();
        interactor = new ManageFriendsInteractor(repository, presenter);
    }

    @Test
    void addsAndRemovesFriendUpdatingProfileList() {
        interactor.addFriend(new AddFriendInputData(meId, "Alice"));

        assertNull(presenter.error);
        assertNotNull(presenter.outputData);
        assertEquals(1, presenter.outputData.getFriends().size());
        assertEquals("alice", presenter.outputData.getFriends().get(0).getUsername());

        interactor.removeFriend(new RemoveFriendInputData(meId, aliceId));

        assertNull(presenter.error);
        assertTrue(presenter.outputData.getFriends().isEmpty());
    }

    @Test
    void reportsErrorWhenUsernameNotFound() {
        interactor.addFriend(new AddFriendInputData(meId, "unknown_player"));

        assertNull(presenter.outputData);
        assertEquals("No player found with username \"unknown_player\".", presenter.error);
    }

    @Test
    void rejectsSelfFriendingWithFriendlyMessage() {
        interactor.addFriend(new AddFriendInputData(meId, "me"));

        assertEquals("You cannot add yourself as a friend.", presenter.error);
    }

    @Test
    void rejectsDuplicateFriendshipWithFriendlyMessage() {
        interactor.addFriend(new AddFriendInputData(meId, "alice"));
        interactor.addFriend(new AddFriendInputData(meId, "alice"));

        assertEquals("You are already friends with \"alice\".", presenter.error);
    }

    @Test
    void missingPlayerOrSelectionProducesActionableFeedback() {
        interactor.loadFriends(null);
        assertEquals("Please log in to view your friends.", presenter.error);
        interactor.addFriend(null);
        assertEquals("Please log in to add friends.", presenter.error);
        interactor.addFriend(new AddFriendInputData(null, "alice"));
        assertEquals("Please log in to add friends.", presenter.error);
        interactor.removeFriend(new RemoveFriendInputData(meId, null));
        assertEquals("Select a friend to remove.", presenter.error);
        assertNull(presenter.outputData);
    }

    private static final class RecordingPresenter implements ManageFriendsOutputBoundary {
        private ManageFriendsOutputData outputData;
        private String error;

        @Override
        public void prepareSuccessView(ManageFriendsOutputData outputData) {
            this.outputData = outputData;
            this.error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.outputData = null;
            this.error = errorMessage;
        }
    }
}
