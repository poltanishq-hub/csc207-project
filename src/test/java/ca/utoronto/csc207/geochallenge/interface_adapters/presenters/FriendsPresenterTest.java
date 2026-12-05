package ca.utoronto.csc207.geochallenge.interface_adapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.use_cases.friends.ManageFriendsOutputData;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FriendsPresenterTest {

    @Test
    void populatesFriendRowsAndStatusMessage() {
        FriendsViewModel viewModel = new FriendsViewModel();
        FriendsPresenter presenter = new FriendsPresenter(viewModel);

        PlayerProfile alice = new PlayerProfile(UUID.randomUUID(), "alice", "Alice");
        presenter.prepareSuccessView(new ManageFriendsOutputData(List.of(alice), "Added alice."));

        assertEquals(1, viewModel.getFriends().size());
        assertEquals("alice", viewModel.getFriends().get(0).getUsername());
        assertEquals("Added alice.", viewModel.getStatusMessage());
        assertEquals("", viewModel.getErrorMessage());
        assertEquals("", viewModel.getEmptyMessage());
    }

    @Test
    void setsEmptyMessageWhenNoFriendsExist() {
        FriendsViewModel viewModel = new FriendsViewModel();
        FriendsPresenter presenter = new FriendsPresenter(viewModel);

        presenter.prepareSuccessView(new ManageFriendsOutputData(Collections.emptyList(), ""));

        assertTrue(viewModel.getFriends().isEmpty());
        assertEquals("You have not added any friends yet.", viewModel.getEmptyMessage());
    }

    @Test
    void setsErrorMessageOnFailure() {
        FriendsViewModel viewModel = new FriendsViewModel();
        FriendsPresenter presenter = new FriendsPresenter(viewModel);

        presenter.prepareFailView("No player found.");

        assertEquals("No player found.", viewModel.getErrorMessage());
        assertEquals("", viewModel.getStatusMessage());
    }
}
