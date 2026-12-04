package My_Tests;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.InMemoryResultRepository;
import com.example.gameround.DailyGameSession;
import com.example.gameround.DailyTargets;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class DailyGameSessionTest {
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T02:00:00Z"), ZoneOffset.UTC);
    private final LocalDate dateInToronto = LocalDate.of(2026, 12, 4);

    @Test
    void differentPlayersAndRetriesResolveTheSameFiveDailyImageIds() {
        DailyGameSession first = new DailyGameSession(UUID.randomUUID(), clock);
        DailyGameSession second = new DailyGameSession(UUID.randomUUID(), clock);
        assertEquals(5, new HashSet<>(DailyTargets.forDate(dateInToronto)).size());
        assertNotEquals(DailyTargets.forDate(dateInToronto), DailyTargets.forDate(dateInToronto.plusDays(1)));
        for (int i = 5; i >= 1; i--) {
            assertEquals(first.target(i), second.target(i));
            assertEquals(DailyTargets.forDate(dateInToronto).get(i - 1), first.target(i));
        }
    }

    @Test
    void persistsTheFinishedGameWithItsOriginalDayPlayerTargetsAndMissedRound() {
        UUID player = UUID.randomUUID();
        DailyGameSession session = new DailyGameSession(player, clock);
        InMemoryResultRepository repo = new InMemoryResultRepository();
        assertThrows(IllegalStateException.class, () -> session.save(repo));
        double[] target = {20, 30};
        for (int i = 1; i <= 4; i++) session.record(i, target, target, 5000);
        session.record(5, null, target, 0);
        session.save(repo);

        DailyResult saved = repo.resultFor(player, dateInToronto).orElseThrow();
        assertEquals(20000, saved.getTotalScore());
        assertEquals(session.target(5), saved.getRoundResults().get(4).getLocationId());
        assertNull(saved.getRoundResults().get(4).getGuess());
        assertEquals(20, saved.getRoundResults().get(0).getGuess().getLatitude());
        assertEquals(0, saved.getRoundResults().get(0).getDistanceKm());
        InMemoryResultRepository retry = new InMemoryResultRepository();
        session.save(retry);
        assertEquals(saved.getId(), retry.resultFor(player, dateInToronto).orElseThrow().getId());
    }
}
