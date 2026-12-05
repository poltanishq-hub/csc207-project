package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.entities.RoundResult;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.RoundResultView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.GuessMap;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.RoundResultPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import com.example.swing.SwingCountdownTimer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Displays one game on the EDT. Network I/O runs in cancellable background workers. */
public final class ChallengeGameView extends JPanel {
  /** Creates the guess map when a game needs one. */
  @FunctionalInterface
  public interface MapFactory {
    /** Opens a map that calls the listener when the player's selection changes. */
    GuessMap open(Runnable selectionChanged) throws IOException;
  }

  private final DailyGameSession session;
  private final Supplier<RoundPhotoSource> photoFactory;
  private RoundPhotoSource photos;
  private final MapFactory maps;
  private final Runnable home;
  private final Function<DailyResult, JPanel> resultScreen;
  private final RoundResultPresenter roundPresenter;
  private final RoundResultView roundReveal;
  private final JLabel heading = new JLabel();
  private final JLabel message = new JLabel();
  private final PhotoPanel photo = new PhotoPanel();
  private final CardLayout cardLayout = new CardLayout();
  private final JPanel cards = new JPanel(cardLayout);
  private EmbeddedMapPanel mapPanel;
  private boolean showingMap;
  private final JButton openMap = new JButton("Show map");
  private final JButton retryMap = new JButton("Retry map");
  private final JButton action = new JButton();
  private final JButton leave = new JButton("Return home");
  private final SwingCountdownTimer timer = new SwingCountdownTimer(120);
  private final RoundCountdown countdown = new RoundCountdown(timer, this::finishRound);
  private EmbeddedMapPanel.Status mapStatus = EmbeddedMapPanel.Status.READY;
  private GuessMap map;
  private SwingWorker<?, ?> worker;
  private boolean closed;
  private int round = 1;
  private GeoPoint actual;
  private Runnable primary;

  /** Builds the game screen with an existing photo source. */
  public ChallengeGameView(
      DailyGameSession session,
      RoundPhotoSource photos,
      MapFactory maps,
      Runnable home,
      Function<DailyResult, JPanel> resultScreen) {
    this(session, () -> photos, maps, home, resultScreen);
  }

  /** Builds the game screen with a photo source initialized when play begins. */
  public ChallengeGameView(
      DailyGameSession session,
      Supplier<RoundPhotoSource> photoFactory,
      MapFactory maps,
      Runnable home,
      Function<DailyResult, JPanel> resultScreen) {
    super(new BorderLayout(10, 10));
    this.session = session;
    this.photoFactory = photoFactory;
    this.maps = maps;
    this.home = home;
    this.resultScreen = resultScreen;
    RoundViewModel roundModel = new RoundViewModel();
    roundPresenter = new RoundResultPresenter(roundModel);
    roundReveal = new RoundResultView(roundModel);
    roundReveal.setVisible(false);
    setPreferredSize(new Dimension(900, 620));
    setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
    JPanel top = new JPanel(new BorderLayout());
    top.add(heading, BorderLayout.WEST);
    top.add(timer.getTimerLabel(), BorderLayout.EAST);
    final JPanel bottom = new JPanel(new BorderLayout());
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    buttons.add(openMap);
    buttons.add(retryMap);
    buttons.add(action);
    buttons.add(leave);
    bottom.add(message, BorderLayout.NORTH);
    bottom.add(buttons, BorderLayout.SOUTH);
    add(top, BorderLayout.NORTH);
    cards.add(photo, "photo");
    add(cards, BorderLayout.CENTER);
    add(roundReveal, BorderLayout.EAST);
    add(bottom, BorderLayout.SOUTH);
    openMap.addActionListener(e -> showMap(!showingMap));
    retryMap.setVisible(false);
    retryMap.addActionListener(
        e -> {
          showMap(true);
          mapStatusChanged(EmbeddedMapPanel.Status.LOADING);
          mapPanel.retry();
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
    background(
        session::savedResult,
        saved -> saved.ifPresentOrElse(this::summary, this::startMap),
        () ->
            retry("Could not check today's result. Check your connection.", this::checkSavedGame));
  }

  private void startMap() {
    try {
      photos = photoFactory.get();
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
      retry(
          "Could not open the local guess map. Check that port 8080 is available.", this::startMap);
      return;
    }
    loadRound();
  }

  private void loadRound() {
    roundReveal.setVisible(false);
    final ChallengeTarget target = session.target(round);
    heading.setText("Round " + round + " of 5");
    message.setText("Loading the round photo…");
    primary("Loading…", null);
    showMap(false);
    openMap.setEnabled(false);
    photo.showImage(null);
    background(
        () -> {
          RoundPhotoSource.Photo loaded = photos.load(target);
          BufferedImage image = ImageIO.read(new ByteArrayInputStream(loaded.image));
          if (image == null) {
            throw new IOException("Unreadable round image.");
          }
          return new LoadedPhoto(image, loaded.position);
        },
        loaded -> {
          actual = loaded.position;
          photo.showImage(loaded.image);
          map.startRound(round);
          openMap.setEnabled(true);
          countdown.startRound(120);
          updateGuessControls();
        },
        () ->
            retry(
                "Photo unavailable. Check your connection, Street View key and IP restriction.",
                this::loadRound));
  }

  private void showMap(boolean show) {
    if (show && mapPanel == null) {
      mapStatusChanged(EmbeddedMapPanel.Status.LOADING);
      mapPanel = new EmbeddedMapPanel(map.page(), this::mapStatusChanged);
      cards.add(mapPanel, "map");
    }
    showingMap = show;
    cardLayout.show(cards, show ? "map" : "photo");
    openMap.setText(show ? "Show photo" : "Show map");
  }

  private void mapStatusChanged(EmbeddedMapPanel.Status status) {
    if (closed || map == null) {
      return;
    }
    mapStatus = status;
    countdown.setMapAvailable(status == EmbeddedMapPanel.Status.READY);
    retryMap.setVisible(status != EmbeddedMapPanel.Status.READY);
    if (countdown.isActive()) {
      updateGuessControls();
    }
  }

  private void updateGuessControls() {
    GeoPoint guess = map.guess();
    primary("Confirm guess", countdown.canFinish() && guess != null ? this::finishRound : null);
    if (mapStatus == EmbeddedMapPanel.Status.LOADING) {
      message.setText("Loading the map. The round timer is paused.");
    } else if (mapStatus == EmbeddedMapPanel.Status.FAILED) {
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
    RoundResult result = session.finishRound(round, guess, actual);
    showMap(true);
    showRoundResult(result);
  }

  void showRoundResult(RoundResult result) {
    roundPresenter.present(result);
    roundReveal.setVisible(true);
    if (result.getRoundNumber() == 5) {
      saveFinalScore();
    } else {
      message.setText("");
      primary(
          "Next round",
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
    background(
        session::save,
        result -> {
          leave.setEnabled(true);
          message.setText("Score saved.");
          primary("View final results", () -> summary(result));
        },
        () -> {
          leave.setEnabled(true);
          retry("Your score could not be saved. Retry before leaving.", this::saveFinalScore);
        });
  }

  private void summary(DailyResult result) {
    closeResources();
    removeAll();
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
      mapPanel.close();
      cards.remove(mapPanel);
      mapPanel = null;
    }
    if (map != null) {
      map.close();
      map = null;
    }
  }

  private static final class LoadedPhoto {
    final BufferedImage image;
    final GeoPoint position;

    LoadedPhoto(BufferedImage image, GeoPoint position) {
      this.image = image;
      this.position = position;
    }
  }

  private static final class PhotoPanel extends JPanel {
    private BufferedImage image;

    void showImage(BufferedImage next) {
      image = next;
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
      g.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
    }
  }
}
