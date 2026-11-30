
package My_Tests;

import com.example.gameround.SequentialRoundImagePreloader;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SequentialRoundImagePreloaderTest {

    @Test
    void successfulFirstBatchShouldNotRetry() throws Exception {

        AtomicInteger batchCalls = new AtomicInteger();
        List<Long> delays = new ArrayList<>();

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> {
                            batchCalls.incrementAndGet();
                            return "round-" + round;
                        },

                        delays::add,

                        (round, batch, error, delay) ->
                                fail("Unexpected retry occurred."),

                        1000,
                        15000
                );

        String result = preloader.loadRoundUntilSuccess(
                2,
                () -> false
        );

        assertEquals("round-2", result);
        assertEquals(1, batchCalls.get());
        assertTrue(delays.isEmpty());
    }

    @Test
    void failedBatchOf25ShouldRetrySameRound()
            throws Exception {

        AtomicInteger batchCalls = new AtomicInteger();
        AtomicInteger candidateAttempts = new AtomicInteger();

        List<Integer> searchedRounds = new ArrayList<>();
        List<Long> delays = new ArrayList<>();

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> {

                            int batch = batchCalls.incrementAndGet();

                            searchedRounds.add(round);

                            // Simulate 25 failed location attempts.
                            for (int i = 0; i < 25; i++) {
                                candidateAttempts.incrementAndGet();
                            }

                            if (batch == 1) {
                                throw new IOException(
                                        "No image found in first batch."
                                );
                            }

                            return "round-" + round + "-image";
                        },

                        delays::add,

                        (round, batch, error, delay) -> {
                        },

                        1000,
                        15000
                );

        String result = preloader.loadRoundUntilSuccess(
                2,
                () -> false
        );

        assertEquals("round-2-image", result);
        assertEquals(2, batchCalls.get());
        assertEquals(50, candidateAttempts.get());

        assertEquals(
                List.of(2, 2),
                searchedRounds
        );

        assertEquals(
                List.of(1000L),
                delays
        );
    }

    @Test
    void nextRoundMustWaitForCurrentRound()
            throws Exception {

        AtomicInteger roundTwoBatches = new AtomicInteger();

        List<String> events = new ArrayList<>();

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> {

                            events.add("search-" + round);

                            if (round == 2
                                    && roundTwoBatches.incrementAndGet() == 1) {

                                throw new IOException(
                                        "Round 2 batch failed."
                                );
                            }

                            return "image-" + round;
                        },

                        milliseconds -> {
                            // No actual waiting in unit tests.
                        },

                        (round, batch, error, delay) -> {
                        },

                        100,
                        400
                );

        preloader.preloadSequentially(
                List.of(2, 3, 4),
                () -> false,
                (round, result) ->
                        events.add("ready-" + round)
        );

        assertEquals(
                List.of(
                        "search-2",
                        "search-2",
                        "ready-2",
                        "search-3",
                        "ready-3",
                        "search-4",
                        "ready-4"
                ),
                events
        );
    }

    @Test
    void retryDelayShouldIncreaseButRespectMaximum()
            throws Exception {

        AtomicInteger batchCalls = new AtomicInteger();
        List<Long> delays = new ArrayList<>();

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> {

                            int attempt = batchCalls.incrementAndGet();

                            if (attempt <= 5) {
                                throw new IOException(
                                        "Temporary Mapillary failure."
                                );
                            }

                            return "ready";
                        },

                        delays::add,

                        (round, batch, error, delay) -> {
                        },

                        100,
                        400
                );

        String result = preloader.loadRoundUntilSuccess(
                3,
                () -> false
        );

        assertEquals("ready", result);

        assertEquals(
                List.of(100L, 200L, 400L, 400L, 400L),
                delays
        );
    }

    @Test
    void interruptionShouldStopBeforeNextRound() {

        List<Integer> startedRounds = new ArrayList<>();

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> {

                            startedRounds.add(round);

                            throw new IOException(
                                    "Temporary failure."
                            );
                        },

                        milliseconds -> {
                            throw new InterruptedException(
                                    "Test cancellation."
                            );
                        },

                        (round, batch, error, delay) -> {
                        },

                        100,
                        400
                );

        try {

            assertThrows(
                    InterruptedException.class,

                    () -> preloader.preloadSequentially(
                            List.of(2, 3),
                            () -> false,
                            (round, result) ->
                                    fail("No round should be published.")
                    )
            );

            assertEquals(
                    List.of(2),
                    startedRounds
            );

            assertTrue(
                    Thread.currentThread().isInterrupted()
            );

        } finally {

            Thread.interrupted();
        }
    }

    @Test
    void cancellationShouldPreventAnySearch() {

        AtomicInteger batchCalls = new AtomicInteger();

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> {
                            batchCalls.incrementAndGet();
                            return "image";
                        },

                        milliseconds -> {
                        },

                        (round, batch, error, delay) -> {
                        },

                        100,
                        400
                );

        assertThrows(
                InterruptedException.class,

                () -> preloader.preloadSequentially(
                        List.of(2, 3),
                        () -> true,
                        (round, result) -> {
                        }
                )
        );

        assertEquals(0, batchCalls.get());
    }

    @Test
    void duplicateRoundNumbersShouldBeRejected() {

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> "image-" + round,
                        milliseconds -> {
                        },
                        (round, batch, error, delay) -> {
                        },
                        100,
                        400
                );

        assertThrows(
                IllegalArgumentException.class,

                () -> preloader.preloadSequentially(
                        List.of(2, 2, 3),
                        () -> false,
                        (round, result) -> {
                        }
                )
        );
    }

    @Test
    void unorderedRoundNumbersShouldBeRejected() {

        SequentialRoundImagePreloader<String> preloader =
                new SequentialRoundImagePreloader<>(
                        round -> "image-" + round,
                        milliseconds -> {
                        },
                        (round, batch, error, delay) -> {
                        },
                        100,
                        400
                );

        assertThrows(
                IllegalArgumentException.class,

                () -> preloader.preloadSequentially(
                        List.of(2, 4, 3),
                        () -> false,
                        (round, result) -> {
                        }
                )
        );
    }
}
