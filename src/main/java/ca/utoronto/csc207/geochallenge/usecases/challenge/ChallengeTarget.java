package ca.utoronto.csc207.geochallenge.usecases.challenge;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Project-owned search points. Saved IDs remain meaningful if a provider refreshes its imagery. */
public final class ChallengeTarget {
  private static final List<ChallengeTarget> CATALOGUE =
      List.of(
          new ChallengeTarget(
              "toronto-university", "University Avenue, Toronto", 43.6534, -79.3874),
          new ChallengeTarget("london-whitehall", "Whitehall, London", 51.5042, -0.1262),
          new ChallengeTarget("paris-rivoli", "Rue de Rivoli, Paris", 48.8602, 2.3419),
          new ChallengeTarget("nyc-broadway", "Broadway, New York", 40.7309, -73.9924),
          new ChallengeTarget("tokyo-shibuya", "Shibuya, Tokyo", 35.6595, 139.7005),
          new ChallengeTarget("sydney-george", "George Street, Sydney", -33.8655, 151.2075),
          new ChallengeTarget("berlin-linden", "Unter den Linden, Berlin", 52.5174, 13.3896),
          new ChallengeTarget("sf-lombard", "Lombard Street, San Francisco", 37.8021, -122.4187),
          new ChallengeTarget("madrid-alcala", "Calle de Alcalá, Madrid", 40.4191, -3.6953),
          new ChallengeTarget("dublin-oconnell", "O’Connell Street, Dublin", 53.3494, -6.2604),
          new ChallengeTarget("chicago-michigan", "Michigan Avenue, Chicago", 41.8900, -87.6244),
          new ChallengeTarget(
              "vancouver-burrard", "Burrard Street, Vancouver", 49.2845, -123.1202));

  public final String id;
  public final String name;
  public final GeoPoint searchPoint;

  private ChallengeTarget(String id, String name, double latitude, double longitude) {
    this.id = id;
    this.name = name;
    this.searchPoint = new GeoPoint(latitude, longitude);
  }

  /** Selects the same five shuffled targets for every player on the given date. */
  public static List<ChallengeTarget> forDate(LocalDate date) {
    List<ChallengeTarget> targets = new ArrayList<>(CATALOGUE);
    Collections.shuffle(targets, new Random(date.toEpochDay()));
    return List.copyOf(targets.subList(0, 5));
  }

  /** Resolves a saved target ID to its display name, falling back to the ID. */
  public static String displayName(String id) {
    return CATALOGUE.stream()
        .filter(target -> target.id.equals(id))
        .map(target -> target.name)
        .findFirst()
        .orElse(id);
  }
}
