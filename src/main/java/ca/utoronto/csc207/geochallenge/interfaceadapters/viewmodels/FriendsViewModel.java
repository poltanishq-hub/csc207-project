package ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels;

import ca.utoronto.csc207.geochallenge.usecases.friends.FriendsList;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Presentation state for the friends management screen. */
public final class FriendsViewModel {

  /** Creates an empty friends list with no status or error feedback. */
  public FriendsViewModel() {}

  /** Property name published when the friends list changes. */
  public static final String FRIENDS_STATE_CHANGED = "friendsStateChanged";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private List<FriendRow> friends = Collections.emptyList();
  private List<FriendsList.Request> requests = List.of();

  /**
   * Lists the pending requests for this player.
   *
   * @return incoming and outgoing requests
   */
  public List<FriendsList.Request> getRequests() {
    return requests;
  }

  /**
   * Updates the requests shown to the player.
   *
   * @param requests pending requests from the latest load
   */
  public void setRequests(List<FriendsList.Request> requests) {
    this.requests = List.copyOf(requests);
  }

  private String emptyMessage = "";
  private String statusMessage = "";
  private String errorMessage = "";

  /**
   * Returns the friends.
   *
   * @return friend rows in presentation order
   */
  public List<FriendRow> getFriends() {
    return friends;
  }

  /**
   * Updates the friends displayed by the view.
   *
   * @param friends accepted friends to present
   */
  public void setFriends(List<FriendRow> friends) {
    this.friends =
        friends == null
            ? Collections.emptyList()
            : Collections.unmodifiableList(new ArrayList<>(friends));
  }

  /**
   * Returns the empty message.
   *
   * @return message displayed when the list contains no entries
   */
  public String getEmptyMessage() {
    return emptyMessage;
  }

  /**
   * Updates the empty message displayed by the view.
   *
   * @param emptyMessage message displayed when the list contains no entries
   */
  public void setEmptyMessage(String emptyMessage) {
    this.emptyMessage = emptyMessage == null ? "" : emptyMessage;
  }

  /**
   * Returns the status message.
   *
   * @return feedback from the most recent friend-list action
   */
  public String getStatusMessage() {
    return statusMessage;
  }

  /**
   * Updates the status message displayed by the view.
   *
   * @param statusMessage feedback about the latest friend-list action
   */
  public void setStatusMessage(String statusMessage) {
    this.statusMessage = statusMessage == null ? "" : statusMessage;
  }

  /**
   * Returns the error message.
   *
   * @return error text to display, or an empty string when there is no error
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Updates the error message displayed by the view.
   *
   * @param errorMessage explanation suitable for display to the player
   */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage == null ? "" : errorMessage;
  }

  /**
   * Registers a listener for updates to the Friends screen.
   *
   * @param listener listener to notify when the presenter publishes new screen state
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  /** Notifies listeners after the presenter has updated the friend list and messages. */
  public void fireStateChanged() {
    support.firePropertyChange(FRIENDS_STATE_CHANGED, null, this);
  }

  /** Formatted row representing an accepted friend. */
  public static final class FriendRow {
    private final UUID userId;
    private final String username;
    private final String displayName;

    /**
     * Creates a row with the friend's identity and public names.
     *
     * @param userId ID of the player whose data is being accessed
     * @param username public username that identifies the player
     * @param displayName public name shown to other players
     */
    public FriendRow(UUID userId, String username, String displayName) {
      this.userId = userId;
      this.username = username;
      this.displayName = displayName;
    }

    /**
     * Returns the user ID.
     *
     * @return player's stable account ID
     */
    public UUID getUserId() {
      return userId;
    }

    /**
     * Returns the username.
     *
     * @return public username used to identify the player
     */
    public String getUsername() {
      return username;
    }

    /**
     * Returns the display name.
     *
     * @return name shown to other players
     */
    public String getDisplayName() {
      return displayName;
    }
  }
}
