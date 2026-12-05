package ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Presentation state for the friends management screen. */
public final class FriendsViewModel {
  public static final String FRIENDS_STATE_CHANGED = "friendsStateChanged";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private List<FriendRow> friends = Collections.emptyList();
  private String emptyMessage = "";
  private String statusMessage = "";
  private String errorMessage = "";

  public List<FriendRow> getFriends() {
    return friends;
  }

  public void setFriends(List<FriendRow> friends) {
    this.friends =
        friends == null
            ? Collections.emptyList()
            : Collections.unmodifiableList(new ArrayList<>(friends));
  }

  public String getEmptyMessage() {
    return emptyMessage;
  }

  public void setEmptyMessage(String emptyMessage) {
    this.emptyMessage = emptyMessage == null ? "" : emptyMessage;
  }

  public String getStatusMessage() {
    return statusMessage;
  }

  public void setStatusMessage(String statusMessage) {
    this.statusMessage = statusMessage == null ? "" : statusMessage;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage == null ? "" : errorMessage;
  }

  /** Registers a listener for updates to the Friends screen. */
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

    /** Creates a row with the friend's identity and public names. */
    public FriendRow(UUID userId, String username, String displayName) {
      this.userId = userId;
      this.username = username;
      this.displayName = displayName;
    }

    public UUID getUserId() {
      return userId;
    }

    public String getUsername() {
      return username;
    }

    public String getDisplayName() {
      return displayName;
    }
  }
}
