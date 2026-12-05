package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.maps.BrowserGuessMap;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.maps.StreetViewPhotoSource;
import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.swing.ChallengeGameView;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.DailyGameSession;
import io.github.cdimascio.dotenv.Dotenv;

import ca.utoronto.csc207.geochallenge.frameworks_and_drivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.interface_adapters.presenters.ChallengePresenter;
import ca.utoronto.csc207.geochallenge.interface_adapters.view_models.ResultViewModel;
import ca.utoronto.csc207.geochallenge.use_cases.challenge.GetDailyResultOutputData;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.LocalDate;
import java.util.function.Consumer;
import java.util.UUID;

/** Wires the two Google adapters at the edge of the application when Play is opened. */
public final class GameComposition {
    private GameComposition() { }

    public static ChallengeGameView create(DailyGameSession session, Runnable home, Consumer<LocalDate> leaderboard) {
        Dotenv settings = Dotenv.configure().ignoreIfMissing().load();
        String browserKey = required(settings, "GOOGLE_MAPS_JAVASCRIPT_API_KEY");
        String photoKey = required(settings, "GOOGLE_STREET_VIEW_STATIC_API_KEY");
        return new ChallengeGameView(session, new StreetViewPhotoSource(HttpClient.newHttpClient(), photoKey),
                changed -> new BrowserGuessMap(browserKey, changed), home, result -> {
                    ResultViewModel model = new ResultViewModel();
                    FinalResultView view = new FinalResultView(model, result.getChallengeDate(), leaderboard, home);
                    new ChallengePresenter(model).prepareSuccessView(new GetDailyResultOutputData(result));
                    return view;
                });
    }

    public static ChallengeGameView practice(Runnable home, Consumer<LocalDate> leaderboard) {
        return create(new DailyGameSession(UUID.randomUUID(), Clock.systemUTC(), new InMemoryResultRepository()),
                home, leaderboard);
    }

    private static String required(Dotenv settings, String name) {
        String value = settings.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set " + name + " in the run configuration or .env and restart.");
        }
        return value.trim();
    }

    public static ChallengeGameView create(DailyGameSession session, Runnable home, Runnable leaderboard) {
        return create(session, home, date -> leaderboard.run());
    }

    public static ChallengeGameView practice(Runnable home, Runnable leaderboard) {
        return practice(home, date -> leaderboard.run());
    }
}
