package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing;

import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebView;

import java.net.URI;

/** Hosts the game's loopback Google map inside a Swing card. */
final class EmbeddedMapPanel extends JFXPanel {
    private WebView view;

    EmbeddedMapPanel(URI page) {
        Platform.setImplicitExit(false);
        Platform.runLater(() -> {
            // Java 11 defaults to the older URLConnection loader, which drops CORS headers.
            System.setProperty("com.sun.webkit.useHTTP2Loader", "true");
            WebpTileLoader.install();
            view = new WebView();
            view.setContextMenuEnabled(false);
            setScene(new Scene(view));
            view.getEngine().load(page.toString());
        });
    }

    void close() {
        Platform.runLater(() -> {
            view.getEngine().load(null);
            setScene(null);
            view = null;
        });
    }
}
