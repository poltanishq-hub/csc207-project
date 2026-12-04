package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing;

import ca.utoronto.csc207.geochallenge.entities.PlayerProfile;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.session.InMemoryUserSession;
import ca.utoronto.csc207.geochallenge.interface_adapters.controllers.AuthController;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HomePlayTest {
    @Test
    void playStartsTheChallengeOnlyWhenClicked() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            InMemoryUserSession session = new InMemoryUserSession();
            session.start(new PlayerProfile(UUID.randomUUID(), "traveler", "Traveler"));
            AtomicInteger launches = new AtomicInteger();
            HomeView home = new HomeView(new AuthController(input -> {}, input -> {}, () -> {}),
                    session, Clock.systemUTC(), launches::incrementAndGet);

            JButton play = findPlayButton(home);
            assertNotNull(play);
            assertEquals(0, launches.get());
            play.doClick(0);
            assertEquals(1, launches.get());
        });
    }

    private static JButton findPlayButton(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton && "Play today's challenge".equals(((JButton) child).getText())) {
                return (JButton) child;
            }
            if (child instanceof Container) {
                JButton found = findPlayButton((Container) child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
