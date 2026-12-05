package ca.utoronto.csc207.geochallenge.testing;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.fail;

/** Access Swing widgets on the EDT and wait for observable worker completion. */
public final class SwingTestSupport {
    private SwingTestSupport() { }

    public static <T> T onEdt(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return action.call();
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    public static void await(String description, BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        do {
            if (onEdt(condition::getAsBoolean)) return;
            Thread.sleep(15);
        } while (System.nanoTime() < deadline);
        fail("Timed out waiting for " + description);
    }

    public static <T extends Component> List<T> components(Container root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) matches.add(type.cast(child));
            if (child instanceof Container) matches.addAll(components((Container) child, type));
        }
        return matches;
    }

    public static JButton button(Container root, String text) {
        return components(root, JButton.class).stream().filter(b -> text.equals(b.getText()))
                .findFirst().orElseThrow(() -> new AssertionError("Missing button: " + text));
    }

    public static boolean hasLabel(Container root, String text) {
        return components(root, JLabel.class).stream().anyMatch(label -> text.equals(label.getText()));
    }

    public static void click(Container root, String text) throws Exception {
        onEdt(() -> {
            JButton action = button(root, text);
            if (!action.isEnabled()) fail("Disabled button: " + text);
            action.doClick(0);
            return null;
        });
    }
}
