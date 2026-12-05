# GeoGuessr Daily Challenge

A Java Swing desktop application for a five-round daily geography guessing game.

## Requirements

- JDK 11 or later (the project compiles against Java 11)
- Maven 3.9 or later, or IntelliJ IDEA's bundled Maven
- Git

Check your setup:

```bash
java -version
javac -version
mvn -version
```

## Build and test

Run these commands from the directory containing `pom.xml`:

```bash
mvn test       # compile and run unit tests
mvn package    # compile, test, and package the project
mvn clean      # remove generated build output
```

## Run the desktop application

In IntelliJ, open the project folder, load the Maven project, and run `Main.java`.
Use the repository root as the working directory. Set the Supabase variables in the
IntelliJ run configuration. Under **Run → Edit Configurations → Main → Environment
variables**, also set the two Google keys from `.env.example`. For the Google keys
you can alternatively use a local, git-ignored `.env`.

### Play the daily challenge

1. Enable **Street View Static API** and **Maps JavaScript API** in your billing-enabled Google Cloud project.
2. Restrict `GOOGLE_STREET_VIEW_STATIC_API_KEY` to Street View Static API and the public IP addresses of the computers/networks used for the demo. Restrict `GOOGLE_MAPS_JAVASCRIPT_API_KEY` to Maps JavaScript API and allow the website `http://localhost:8080/*`.
3. Run `ca.utoronto.csc207.geochallenge.Main`, sign in and click **Play today's challenge**. Leave local TCP port 8080 available. The game starts a loopback-only listener on the player's computer.
4. Study the Street View photo in Swing. Click **Open guess map**, place or move the marker in your browser, then switch back to Swing and click **Confirm guess**. The same browser tab follows all five rounds and reveals both markers after each guess. Each round has a two-minute timer. An unanswered timeout earns zero.
5. Complete round five and open **View final results**. Returning to Play on the same Toronto date opens the saved result. A failed image load retries the same target, and a failed save can be retried in the same session.

`GameComposition` selects the Google adapters. The optional `MapillaryPhotoSource` implements the same photo interface and uses `MAPILLARY_ACCESS_TOKEN` when constructed. A game never switches providers mid-round.

## Architecture guidelines

The intended direction of dependencies is inward:

- `entities`: core domain objects and rules; no Swing, HTTP, or database imports.
- `use_cases`: application actions, input/output models, and interfaces (ports) for required external operations.
- `interface_adapters`: controllers, presenters, and view models that translate between Swing and use cases.
- `frameworks_and_drivers`: Swing screens and concrete API/database implementations.
- `Main`: composition root that constructs and connects the objects.

Do not create a class just to fill a folder. Add classes when there is a defined use case or responsibility. Keep the initial structure small and follow the CSC207 course notes.

## Team workflow

1. Keep `main` buildable.
2. Create a branch for each coherent task: `feature/<short-name>` or `fix/<short-name>`.
3. Commit and push the branch, then open a Pull Request into `main`.
4. Have a different teammate review it; address feedback and run `mvn test` before merging.
5. Everyone should author PRs and review teammates' PRs throughout development.

## Secrets

Never commit API keys, database passwords, or service-role credentials. Put local configuration in an ignored `.env` file or environment variables and document safe setup with placeholders in `.env.example` if needed.

### Database setup for daily scores

Apply [the results and social migration](docs/supabase/geochallenge_results_and_social.sql) after the profile schema and before running the updated client. Existing installations should reapply the migration to install the atomic score-saving function and support rounds that expired without a guess.
