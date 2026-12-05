package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryFriendshipRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.FriendsController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.FriendsPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.FriendsViewModel;
import ca.utoronto.csc207.geochallenge.usecases.friends.ManageFriendsInteractor;
import java.awt.Component;
import java.awt.Container;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class FriendsViewRequestTest {
  @Test
  void openScreensPickUpTheOtherPlayersActionsWithoutManualRefresh() throws Exception {
    InMemoryFriendshipRepository repository = new InMemoryFriendshipRepository();
    FriendsView alice = onEdt(() -> screen(repository, "alice", "Alice"));
    FriendsView bob = onEdt(() -> screen(repository, "bob", "Bob"));
    try {
      await(
          () ->
              find(alice, JButton.class, "Add Friend").isEnabled()
                  && find(bob, JButton.class, "Add Friend").isEnabled());
      onEdt(
          () -> {
            alice.addNotify();
            bob.addNotify();
            find(alice, JTextField.class, null).setText("bob");
            find(alice, JButton.class, "Add Friend").doClick(0);
            return null;
          });
      await(
          () ->
              find(alice, JButton.class, "Cancel") != null
                  && find(bob, JButton.class, "Accept") != null);
      onEdt(
          () -> {
            assertNull(find(alice, JButton.class, "Accept"));
            assertNotNull(find(bob, JButton.class, "Reject"));
            assertNotNull(find(bob, JLabel.class, "Alice  @alice"));
            assertEquals(0, find(bob, JTable.class, null).getRowCount());
            find(bob, JButton.class, "Accept").doClick(0);
            return null;
          });
      await(
          () ->
              find(alice, JTable.class, null).getRowCount() == 1
                  && find(bob, JTable.class, null).getRowCount() == 1);
      onEdt(
          () -> {
            assertNull(find(alice, JButton.class, "Cancel"));
            assertNull(find(bob, JButton.class, "Accept"));
            assertEquals("@bob", find(alice, JTable.class, null).getValueAt(0, 1));
            assertEquals("@alice", find(bob, JTable.class, null).getValueAt(0, 1));
            return null;
          });
    } finally {
      onEdt(
          () -> {
            alice.removeNotify();
            bob.removeNotify();
            return null;
          });
    }
  }

  private static FriendsView screen(
      InMemoryFriendshipRepository repository, String username, String name) {
    PlayerProfile player = new PlayerProfile(UUID.randomUUID(), username, name);
    repository.registerProfile(player);
    InMemoryUserSession session = new InMemoryUserSession();
    session.start(player);
    FriendsViewModel model = new FriendsViewModel();
    FriendsController controller =
        new FriendsController(new ManageFriendsInteractor(repository, new FriendsPresenter(model)));
    FriendsView view = new FriendsView(controller, model, session, ignored -> {});
    view.refresh();
    return view;
  }

  private static void await(Callable<Boolean> condition) throws Exception {
    long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(12);
    while (System.nanoTime() < deadline) {
      if (onEdt(condition)) {
        return;
      }
      Thread.sleep(50);
    }
    fail("Timed out waiting for the other player's Friends screen");
  }

  private static <T> T onEdt(Callable<T> task) throws Exception {
    FutureTask<T> future = new FutureTask<>(task);
    SwingUtilities.invokeAndWait(future);
    return future.get();
  }

  private static <T> T find(Container parent, Class<T> type, String text) {
    for (Component component : parent.getComponents()) {
      String label =
          component instanceof JButton
              ? ((JButton) component).getText()
              : component instanceof JLabel ? ((JLabel) component).getText() : null;
      if (type.isInstance(component) && (text == null || text.equals(label))) {
        return type.cast(component);
      }
      if (component instanceof Container) {
        T child = find((Container) component, type, text);
        if (child != null) {
          return child;
        }
      }
    }
    return null;
  }
}
