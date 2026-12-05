package ca.utoronto.csc207.geochallenge.interfaceadapters.presenters;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel.FriendRow;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsOutputBoundary;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsOutputData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Formats friend-management output data into display-ready state for {@link FriendsViewModel}. */
public final class FriendsPresenter implements ManageFriendsOutputBoundary {
  private final FriendsViewModel viewModel;

  /**
   * Connects friendship and request updates to the Friends screen model.
   *
   * @param viewModel supplies the presentation state for this screen
   */
  public FriendsPresenter(FriendsViewModel viewModel) {
    this.viewModel = Objects.requireNonNull(viewModel, "View model is required.");
  }

  @Override
  public void prepareSuccessView(ManageFriendsOutputData outputData) {
    Objects.requireNonNull(outputData, "Output data is required.");

    viewModel.setRequests(outputData.getRequests());
    List<PlayerProfile> profiles = outputData.getFriends();
    if (profiles.isEmpty()) {
      viewModel.setFriends(Collections.emptyList());
      viewModel.setEmptyMessage("You have not added any friends yet.");
    } else {
      List<FriendRow> rows = new ArrayList<>(profiles.size());
      for (PlayerProfile profile : profiles) {
        rows.add(
            new FriendRow(profile.getUserId(), profile.getUsername(), profile.getDisplayName()));
      }
      viewModel.setFriends(rows);
      viewModel.setEmptyMessage("");
    }

    viewModel.setErrorMessage("");
    viewModel.setStatusMessage(outputData.getStatusMessage());
    viewModel.fireStateChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.setStatusMessage("");
    viewModel.setErrorMessage(
        errorMessage == null || errorMessage.trim().isEmpty()
            ? "Could not complete friend request."
            : errorMessage);
    viewModel.fireStateChanged();
  }
}
