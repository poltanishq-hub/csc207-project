package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.RoundResultView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.DailyGameController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import com.example.swing.SwingCountdownTimer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Displays one game on the EDT. Network I/O runs in cancellable background workers. */
public final class ChallengeGameView extends JPanel {
  /** Creates the guess map when a game needs one. */
  @FunctionalInterface
  public interface MapFactory {
    /**
     * Opens a map that calls the listener when the player's selection changes.
     *
     * @param selectionChanged callback invoked when the player selects a map location
     * @return a map that can receive guesses and reveal the target
     * @throws IOException if the map cannot be opened
     */
    SwingGuessMap open(Runnable selectionChanged) throws IOException;
  }

  private final DailyGameController controller;
  private final RoundViewModel roundModel;

  /** Opens the interactive map and connects its selection callback. */
  private final MapFactory maps;

  /** Returns the player to the home screen when the game closes. */
  private final Runnable home;

  /** Creates the summary panel for a completed challenge. */
  private final Function<DailyResult, JPanel> resultScreen;

  /** Displays the completed round beside the map. */
  private final RoundResultView roundReveal;

  /** Identifies the round currently being played. */
  private final JLabel heading = new JLabel();

  /** Displays instructions, operation status, and recoverable failures. */
  private final JLabel message = new JLabel();

  /** Displays the current round's image. */
  private final PhotoPanel photo = new PhotoPanel();

  private final JLabel photoCredit = new JLabel();

  /** Chooses the visible panel in the card container. */
  private final CardLayout cardLayout = new CardLayout();

  /** Contains the panels managed by the card layout. */
  private final JPanel cards = new JPanel(cardLayout);

  /** Embeds the current guess map once it has been opened. */
  private JPanel mapPanel;

  /** Tracks whether the map card is selected. */
  private boolean showingMap;

  /** Switches between the photo and map cards. */
  private final JButton openMap = new JButton("Show map");

  /** Reloads the map after a loading failure. */
  private final JButton retryMap = new JButton("Retry map");

  /** Runs the current primary action for the game. */
  private final JButton action = new JButton();

  /** Returns home from the current challenge. */
  private final JButton leave = new JButton("Return home");

  /** Displays and updates the remaining round time. */
  private final SwingCountdownTimer timer = new SwingCountdownTimer(120);

  /** Coordinates timer expiry with map availability and round completion. */
  private final RoundCountdown countdown = new RoundCountdown(timer, this::finishRound);

  /** Latest loading state reported by the embedded map. */
  private SwingGuessMap.Status mapStatus = SwingGuessMap.Status.READY;

  /** Receives player guesses and displays the target after each round. */
  private SwingGuessMap map;

  /** Background operation currently associated with the game screen. */
  private SwingWorker<?, ?> worker;

  /** Marks a game that has been left and should ignore late callbacks. */
  private boolean closed;

  /** One-based number of the current round. */
  private int round = 1;

  /** Capture coordinates of the image being scored. */
  private GeoPoint actual;

  /** Action currently assigned to the primary game button. */
  private Runnable primary;

  /** Builds a game screen observing the model wired to its gameplay controller. */
  public ChallengeGameView(
      DailyGameController controller,
      RoundViewModel roundModel,
      MapFactory maps,
      Runnable home,
      Function<DailyResult, JPanel> resultScreen) {
    super(new BorderLayout(10, 10));
    this.controller = controller;
    this.roundModel = roundModel;
    this.maps = maps;
    this.home = home;
    this.resultScreen = resultScreen;
    roundReveal = new RoundResultView(roundModel);
    roundModel.addPropertyChangeListener(this::gameChanged);
    roundReveal.setVisible(false);
    setPreferredSize(new Dimension(900, 620));
    AtlasTheme.page(this);
    AtlasTheme.heading(heading, 30);
    JPanel top = new JPanel(new BorderLayout());
    top.add(heading, BorderLayout.WEST);
    JLabel time = timer.getTimerLabel();
    time.setOpaque(true);
    time.setBackground(AtlasTheme.INK);
    time.setForeground(Color.WHITE);
    time.setFont(new Font(Font.MONOSPACED, Font.BOLD, 21));
    time.setBorder(BorderFactory.createEmptyBorder(4, 14, 4, 14));
    time.getAccessibleContext().setAccessibleName("Time remaining");
    top.add(time, BorderLayout.EAST);
    final JPanel bottom = new JPanel(new BorderLayout(0, 8));
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
    AtlasTheme.primary(action);
    buttons.add(openMap);
    buttons.add(retryMap);
    buttons.add(action);
    JPanel controls = new JPanel(new BorderLayout());
    controls.add(leave, BorderLayout.WEST);
    controls.add(buttons, BorderLayout.EAST);
    message.setForeground(AtlasTheme.MUTED);
    bottom.add(message, BorderLayout.NORTH);
    bottom.add(controls, BorderLayout.SOUTH);
    add(top, BorderLayout.NORTH);
    JPanel clue = new JPanel(new BorderLayout());
    clue.add(photo, BorderLayout.CENTER);
    photoCredit.putClientProperty("html.disable", Boolean.TRUE);
    photoCredit.setOpaque(true);
    photoCredit.setBackground(AtlasTheme.INK);
    photoCredit.setForeground(Color.WHITE);
    photoCredit.setFont(photoCredit.getFont().deriveFont(12f));
    photoCredit.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
    clue.add(photoCredit, BorderLayout.SOUTH);
    cards.add(clue, "photo");
    add(cards, BorderLayout.CENTER);
    add(roundReveal, BorderLayout.EAST);
    add(bottom, BorderLayout.SOUTH);
    openMap.addActionListener(e -> showMap(!showingMap));
    retryMap.setVisible(false);
    retryMap.addActionListener(
        e -> {
          showMap(true);
          mapStatusChanged(SwingGuessMap.Status.LOADING);
          map.retry();
        });
    action.addActionListener(
        e -> {
          if (primary != null) {
            primary.run();
          }
        });
    leave.addActionListener(e -> returnHome());
    openMap.setEnabled(false);
    checkSavedGame();
  }

  private void checkSavedGame() {
    heading.setText("Today's challenge");
    message.setText("Checking your daily result…");
    primary("Loading…", null);
    runCommand(controller::checkSavedGame);
  }

  private void gameChanged(PropertyChangeEvent event) {
    if (closed) {
      return;
    }
    switch (event.getPropertyName()) {
      case RoundViewModel.GAME_CHECKED:
        if (roundModel.getSavedResult() == null) {
          startMap();
        } else {
          summary(roundModel.getSavedResult());
        }
        break;
      case RoundViewModel.PHOTO_LOADED:
        decodePhoto();
        break;
      case RoundViewModel.ROUND_CHANGED:
        showRoundResult();
        break;
      case RoundViewModel.GAME_SAVED:
        leave.setEnabled(true);
        message.setText("Score saved.");
        primary(roundModel.getNextButtonText(), () -> summary(roundModel.getSavedResult()));
        break;
      case RoundViewModel.LOOKUP_FAILED:
        retry((String) event.getNewValue(), this::checkSavedGame);
        break;
      case RoundViewModel.PHOTO_FAILED:
        retry((String) event.getNewValue(), this::loadRound);
        break;
      case RoundViewModel.SAVE_FAILED:
        leave.setEnabled(true);
        retry((String) event.getNewValue(), this::saveFinalScore);
        break;
      default:
        break;
    }
  }

  private void startMap() {
    try {
      map =
          maps.open(
              () ->
                  SwingUtilities.invokeLater(
                      () -> {
                        if (!closed && countdown.canFinish()) {
                          updateGuessControls();
                        }
                      }));
    } catch (IllegalStateException configurationError) {
      retry(configurationError.getMessage(), this::startMap);
      return;
    } catch (IOException unavailable) {
      retry("Could not open the guess map. Please retry.", this::startMap);
      return;
    }
    loadRound();
  }

  private void loadRound() {
    roundReveal.setVisible(false);
    heading.setText("Round " + round + " of 5");
    message.setText("Loading the round photo…");
    primary("Loading…", null);
    showMap(false);
    openMap.setEnabled(false);
    photo.showImage(null);
    photoCredit.setText("");
    int requestedRound = round;
    runCommand(() -> controller.loadPhoto(requestedRound));
  }

  private void decodePhoto() {
    byte[] bytes = roundModel.getPhotoBytes();
    background(
        () -> {
          BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
          if (image == null) {
            throw new IOException("Unreadable round image.");
          }
          return image;
        },
        image -> {
          actual = roundModel.getPhotoLocation();
          photo.showImage(image);
          photoCredit.setText(roundModel.getCredit());
          map.startRound(round);
          openMap.setEnabled(true);
          countdown.startRound(120);
          updateGuessControls();
        },
        () -> retry(RoundViewModel.PHOTO_UNAVAILABLE, this::loadRound));
  }

  private void showMap(boolean show) {
    if (show && mapPanel == null) {
      mapStatusChanged(SwingGuessMap.Status.LOADING);
      mapPanel = map.openPanel(this::mapStatusChanged);
      cards.add(mapPanel, "map");
    }
    showingMap = show;
    cardLayout.show(cards, show ? "map" : "photo");
    openMap.setText(show ? "Show photo" : "Show map");
  }

  private void mapStatusChanged(SwingGuessMap.Status status) {
    if (closed || map == null) {
      return;
    }
    mapStatus = status;
    countdown.setMapAvailable(status == SwingGuessMap.Status.READY);
    retryMap.setVisible(status != SwingGuessMap.Status.READY);
    if (countdown.isActive()) {
      updateGuessControls();
    }
  }

  private void updateGuessControls() {
    GeoPoint guess = map.guess();
    primary("Confirm guess", countdown.canFinish() && guess != null ? this::finishRound : null);
    if (mapStatus == SwingGuessMap.Status.LOADING) {
      message.setText("Loading the map. The round timer is paused.");
    } else if (mapStatus == SwingGuessMap.Status.FAILED) {
      message.setText(
          "Map unavailable. The timer is paused. Retry the map to continue this round.");
    } else if (guess != null) {
      message.setText(
          String.format(
              "Selected %.3f°, %.3f°. Confirm here or move the marker on the map.",
              guess.getLatitude(), guess.getLongitude()));
    } else {
      message.setText("Study the photo, then select Show map to place your guess.");
    }
  }

  private void finishRound() {
    if (!countdown.canFinish()) {
      return;
    }
    countdown.endRound();
    GeoPoint guess = map.reveal(actual);
    showMap(true);
    controller.finishRound(round, guess, actual);
  }

  private void showRoundResult() {
    roundReveal.setVisible(true);
    if (roundModel.isFinalRound()) {
      saveFinalScore();
    } else {
      message.setText("");
      primary(
          roundModel.getNextButtonText(),
          () -> {
            round++;
            loadRound();
          });
    }
  }

  private void saveFinalScore() {
    message.setText("");
    primary("Saving score…", null);
    leave.setEnabled(false);
    runCommand(controller::saveGame);
  }

  private void summary(DailyResult result) {
    closed = true;
    closeResources();
    removeAll();
    setBorder(null);
    add(resultScreen.apply(result), BorderLayout.CENTER);
    revalidate();
    repaint();
  }

  private void primary(String label, Runnable handler) {
    primary = handler;
    action.setText(label);
    action.setEnabled(handler != null);
  }

  private void retry(String explanation, Runnable retry) {
    message.setText(explanation);
    primary("Retry", retry);
  }

  /** Commands publish their outcomes through the model, including recoverable I/O failures. */
  private void runCommand(Runnable command) {
    SwingWorker<Void, Void> task =
        new SwingWorker<>() {
          @Override
          protected Void doInBackground() {
            command.run();
            return null;
          }
        };
    worker = task;
    task.execute();
  }

  private <T> void background(Callable<T> task, Consumer<T> success, Runnable failure) {
    SwingWorker<T, Void> next =
        new SwingWorker<>() {
          protected T doInBackground() throws Exception {
            return task.call();
          }

          protected void done() {
            if (closed || isCancelled()) {
              return;
            }
            try {
              success.accept(get());
            } catch (InterruptedException interrupted) {
              Thread.currentThread().interrupt();
              failure.run();
            } catch (ExecutionException failed) {
              failure.run();
            }
          }
        };
    worker = next;
    next.execute();
  }

  private void returnHome() {
    closed = true;
    if (worker != null) {
      worker.cancel(true);
    }
    closeResources();
    home.run();
  }

  private void closeResources() {
    countdown.endRound();
    if (mapPanel != null) {
      cards.remove(mapPanel);
      mapPanel = null;
    }
    if (map != null) {
      map.close();
      map = null;
    }
  }

  private static final class PhotoPanel extends JPanel {
    private BufferedImage image;

    private final JLabel placeholder = new JLabel("Awaiting street photo", SwingConstants.CENTER);

    PhotoPanel() {
      super(new BorderLayout());
      setBackground(AtlasTheme.INK);
      placeholder.setForeground(Color.WHITE);
      add(placeholder, BorderLayout.CENTER);
    }

    void showImage(BufferedImage next) {
      image = next;
      placeholder.setVisible(next == null);
      repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      if (image == null) {
        return;
      }
      double scale =
          Math.min(
              1,
              Math.min(
                  (double) getWidth() / image.getWidth(),
                  (double) getHeight() / image.getHeight()));
      int w = (int) (image.getWidth() * scale);
      int h = (int) (image.getHeight() * scale);
      Graphics2D scaled = (Graphics2D) g.create();
      scaled.setRenderingHint(
          RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      scaled.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
      scaled.dispose();
    }
  }
}
