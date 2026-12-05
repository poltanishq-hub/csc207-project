package ca.utoronto.csc207.geochallenge.testing;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.SwingGuessMap;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

/** Offline map for exercising round selection and retry. */
public final class OfflineRoundMap implements SwingGuessMap {
  public static final GeoPoint POSITION = new GeoPoint(43, -79);
  private Consumer<Status> status;
  private final Runnable selectionChanged;
  private volatile boolean available = true;
  private GeoPoint guess;

  /** Creates a map fixture with the supplied selection callback. */
  public OfflineRoundMap(Runnable selectionChanged) throws IOException {
    this.selectionChanged = selectionChanged;
  }

  public void setAvailable(boolean available) {
    this.available = available;
  }

  /** Simulates the map provider reporting the player's marker selection. Called on the EDT. */
  public void select(GeoPoint point) {
    guess = point;
    selectionChanged.run();
  }

  @Override
  public JPanel openPanel(Consumer<Status> listener) {
    status = listener;
    retry();
    return new JPanel();
  }

  @Override
  public void retry() {
    status.accept(available ? Status.READY : Status.FAILED);
  }

  @Override
  public void startRound(int round) {
    guess = null;
  }

  @Override
  public GeoPoint guess() {
    return guess;
  }

  @Override
  public GeoPoint reveal(GeoPoint target) {
    return guess;
  }

  @Override
  public void close() {}

  /** Creates an offline photo fixture for a round. */
  public static RoundPhotoSource.Photo photo() throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", bytes);
    return new RoundPhotoSource.Photo(bytes.toByteArray(), POSITION);
  }
}
