package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.maps.BrowserGuessMap;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.maps.StreetViewPhotoSource;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.ChallengeGameView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.ChallengePresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.ResultViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.GetDailyResultOutputData;
import io.github.cdimascio.dotenv.Dotenv;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.JPanel;

/** Wires the two Google adapters at the edge of the application when Play is opened. */
public final class GameComposition {
  private GameComposition() {}

  /**
   * Builds the daily game and opens the leaderboard for the date of its result.
   *
   * @param session player's ordered guesses and persistence for this daily challenge
   * @param home action that returns the player to the home screen
   * @param leaderboard action that opens rankings for the completed challenge date
   * @return a game panel wired to the supplied daily session
   */
  public static ChallengeGameView create(
      DailyGameSession session, Runnable home, Consumer<LocalDate> leaderboard) {
    Dotenv settings = Dotenv.configure().ignoreIfMissing().load();
    return createWithGoogle(
        session, settings::get, home, result -> resultView(result, home, leaderboard));
  }

  /**
   * Builds the daily game with a leaderboard action that takes no date.
   *
   * @param session player's ordered guesses and persistence for this daily challenge
   * @param home action that returns the player to the home screen
   * @param leaderboard navigation action for the leaderboard
   * @return a game panel wired to the supplied daily session
   */
  public static ChallengeGameView create(
      DailyGameSession session, Runnable home, Runnable leaderboard) {
    return create(session, home, date -> leaderboard.run());
  }

  /**
   * Builds a practice game with an in-memory result repository.
   *
   * @param home action that returns the player to the home screen
   * @param leaderboard action that opens rankings for the completed challenge date
   * @return a practice game panel with its own in-memory results
   */
  public static ChallengeGameView practice(Runnable home, Consumer<LocalDate> leaderboard) {
    return create(
        new DailyGameSession(UUID.randomUUID(), Clock.systemUTC(), new InMemoryResultRepository()),
        home,
        leaderboard);
  }

  /**
   * Builds a practice game with a leaderboard action that takes no date.
   *
   * @param home action that returns the player to the home screen
   * @param leaderboard navigation action for the leaderboard
   * @return a practice game panel with its own in-memory results
   */
  public static ChallengeGameView practice(Runnable home, Runnable leaderboard) {
    return practice(home, date -> leaderboard.run());
  }

  static FinalResultView resultView(
      DailyResult result, Runnable home, Consumer<LocalDate> leaderboard) {
    ResultViewModel model = new ResultViewModel();
    FinalResultView view = new FinalResultView(model, result.getChallengeDate(), leaderboard, home);
    new ChallengePresenter(model).prepareSuccessView(new GetDailyResultOutputData(result));
    return view;
  }

  static ChallengeGameView createWithGoogle(
      DailyGameSession session,
      Function<String, String> settings,
      Runnable home,
      Function<DailyResult, JPanel> resultScreen) {
    return new ChallengeGameView(
        session,
        () ->
            new StreetViewPhotoSource(
                HttpClient.newHttpClient(),
                required(settings, "GOOGLE_STREET_VIEW_STATIC_API_KEY")),
        changed ->
            new BrowserGuessMap(required(settings, "GOOGLE_MAPS_JAVASCRIPT_API_KEY"), changed),
        home,
        resultScreen);
  }

  private static String required(Function<String, String> settings, String name) {
    String value = settings.apply(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException(
          "Set " + name + " in the run configuration or .env and restart.");
    }
    return value.trim();
  }
}
