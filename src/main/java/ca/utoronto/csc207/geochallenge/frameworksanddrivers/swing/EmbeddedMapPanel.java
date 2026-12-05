package ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing;

import java.net.URI;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javax.swing.SwingUtilities;

/** Hosts the game's loopback Google map inside a Swing card. */
final class EmbeddedMapPanel extends JFXPanel {
  enum Status {
    LOADING,
    READY,
    FAILED
  }

  private WebView view;
  private final URI page;

  EmbeddedMapPanel(URI page, Consumer<Status> onStatus) {
    this.page = page;
    Platform.setImplicitExit(false);
    Platform.runLater(
        () -> {
          // Java 11 defaults to the older URLConnection loader, which drops CORS headers.
          System.setProperty("com.sun.webkit.useHTTP2Loader", "true");
          WebpTileLoader.install();
          view = new WebView();
          view.setContextMenuEnabled(false);
          setScene(new Scene(view));
          WebEngine engine = view.getEngine();
          // The loopback page publishes SDK status through the WebEngine title property.
          engine
              .titleProperty()
              .addListener(
                  (property, oldTitle, title) -> {
                    if (!page.toString().equals(engine.getLocation())) {
                      return;
                    }
                    if ("Guess map ready".equals(title)) {
                      publish(onStatus, Status.READY);
                    } else if ("Guess map unavailable".equals(title)) {
                      publish(onStatus, Status.FAILED);
                    }
                  });
          engine
              .getLoadWorker()
              .stateProperty()
              .addListener(
                  (property, oldState, state) -> {
                    if (state == Worker.State.SCHEDULED) {
                      publish(onStatus, Status.LOADING);
                    } else if (state == Worker.State.FAILED) {
                      publish(onStatus, Status.FAILED);
                    }
                  });
          engine.load(page.toString());
        });
  }

  private static void publish(Consumer<Status> listener, Status status) {
    SwingUtilities.invokeLater(() -> listener.accept(status));
  }

  void retry() {
    Platform.runLater(() -> view.getEngine().load(page.toString()));
  }

  void close() {
    Platform.runLater(
        () -> {
          view.getEngine().load(null);
          setScene(null);
          view = null;
        });
  }
}
