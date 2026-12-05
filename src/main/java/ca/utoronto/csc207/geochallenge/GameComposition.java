package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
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
import javax.swing.JPanel;
import java.util.function.Function;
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
        return createWithGoogle(session, settings::get, home, result -> resultView(result, home, leaderboard));
    }

    static FinalResultView resultView(DailyResult result, Runnable home, Consumer<LocalDate> leaderboard) {
        ResultViewModel model = new ResultViewModel();
        FinalResultView view = new FinalResultView(model, result.getChallengeDate(), leaderboard, home);
        new ChallengePresenter(model).prepareSuccessView(new GetDailyResultOutputData(result));
        return view;
    }

    public static ChallengeGameView practice(Runnable home, Consumer<LocalDate> leaderboard) {
        return create(new DailyGameSession(UUID.randomUUID(), Clock.systemUTC(), new InMemoryResultRepository()),
                home, leaderboard);
    }

    static ChallengeGameView createWithGoogle(DailyGameSession session, Function<String, String> settings,
                                              Runnable home, Function<DailyResult, JPanel> resultScreen) {
        return new ChallengeGameView(session,
                () -> new StreetViewPhotoSource(HttpClient.newHttpClient(),
                        required(settings, "GOOGLE_STREET_VIEW_STATIC_API_KEY")),
                changed -> new BrowserGuessMap(required(settings, "GOOGLE_MAPS_JAVASCRIPT_API_KEY"), changed),
                home, resultScreen);
    }

    private static String required(Function<String, String> settings, String name) {
        String value = settings.apply(name);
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
