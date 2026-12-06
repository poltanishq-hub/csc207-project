package ca.utoronto.csc207.geochallenge;

import ca.utoronto.csc207.geochallenge.entities.DailyResult;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess.InMemoryResultRepository;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.ChallengeGameView;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.swing.JxGuessMap;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.views.FinalResultView;
import ca.utoronto.csc207.geochallenge.interfaceadapters.controllers.DailyGameController;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.ChallengePresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.presenters.RoundResultPresenter;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.ResultViewModel;
import ca.utoronto.csc207.geochallenge.interfaceadapters.viewmodels.RoundViewModel;
import ca.utoronto.csc207.geochallenge.usecases.challenge.DailyGameSession;
import ca.utoronto.csc207.geochallenge.usecases.challenge.GetDailyResultOutputData;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ResultRepository;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import com.example.mapillaryapi.MapillaryPhotoSource;
import com.example.maps.MapServiceFactory;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Wires the Mapillary and JXMapViewer adapters at the edge of the application when Play is opened.
 */
public final class GameComposition {
  private GameComposition() {}

  /**
   * Builds the daily game and opens the leaderboard for the date of its result.
   *
   * @param player signed-in player
   * @param clock clock for the challenge date
   * @param results repository for completed games
   * @param home action that returns the player to the home screen
   * @param leaderboard action that opens rankings for the completed challenge date
   * @return the daily game panel for this player
   */
  public static ChallengeGameView create(
      UUID player,
      Clock clock,
      ResultRepository results,
      Runnable home,
      Consumer<LocalDate> leaderboard) {
    return createGame(
        player,
        clock,
        results,
        MapillaryPhotoSource::new,
        changed -> new JxGuessMap(MapServiceFactory.getMapService(), changed),
        home,
        result -> resultView(result, home, leaderboard));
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
        UUID.randomUUID(), Clock.systemUTC(), new InMemoryResultRepository(), home, leaderboard);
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

  /** Wires one game to its photo provider, map, result store, and navigation callbacks. */
  public static ChallengeGameView createGame(
      UUID player,
      Clock clock,
      ResultRepository results,
      Supplier<RoundPhotoSource> photos,
      ChallengeGameView.MapFactory maps,
      Runnable home,
      Function<DailyResult, JPanel> resultScreen) {
    RoundViewModel model = new RoundViewModel();
    RoundResultPresenter presenter =
        new RoundResultPresenter(model, GameComposition::onDisplayThread);
    DailyGameSession game = new DailyGameSession(player, clock, results, photos, presenter);
    return new ChallengeGameView(new DailyGameController(game), model, maps, home, resultScreen);
  }

  private static void onDisplayThread(Runnable update) {
    if (SwingUtilities.isEventDispatchThread()) {
      update.run();
    } else {
      SwingUtilities.invokeLater(update);
    }
  }
}
