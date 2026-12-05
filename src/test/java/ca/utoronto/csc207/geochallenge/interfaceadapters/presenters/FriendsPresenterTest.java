package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsOutputData;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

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
