package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.ChallengeGameView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.JxGuessMap;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.ChallengePresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.ResultViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.GetDailyResultOutputData;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import com.example.mapillaryapi.MapillaryPhotoSource;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.JPanel;

/**
 * Wires the Mapillary and JXMapViewer adapters at the edge of the application when Play is opened.
 */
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
    return createGame(
        session, MapillaryPhotoSource::new, home, result -> resultView(result, home, leaderboard));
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

  static ChallengeGameView createGame(
      DailyGameSession session,
      Supplier<RoundPhotoSource> photos,
      Runnable home,
      Function<DailyResult, JPanel> resultScreen) {
    return new ChallengeGameView(session, photos, JxGuessMap::new, home, resultScreen);
  }
}
