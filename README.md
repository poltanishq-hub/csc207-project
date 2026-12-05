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
Use the repository root as the working directory. Set `SUPABASE_URL`,
`SUPABASE_PUBLISHABLE_KEY`, and `MAPILLARY_ACCESS_TOKEN` in **Run → Edit
Configurations → Main → Environment variables** or the project’s git-ignored `.env`.
Use a Mapillary client access token for the photo lookup.

### Play the daily challenge

1. Run `ca.utoronto.csc207.geochallenge.Main`, sign in and click **Play today's challenge**.
2. Study the Mapillary photo. Click **Show map** to place or move your guess on the JXMapViewer map inside the game window. **Show photo** returns to the clue. Choose **Confirm guess** to see the actual capture location and the round score.
3. Each round has a two-minute timer. A timeout without a marker earns zero. If the map tiles fail, use **Retry map** to resume the same round. Each daily target has a fixed Mapillary image ID, so every player and retry gets the same photo.
4. After round five, choose **View final results**. Returning to Play on the same Toronto date opens the saved result.

## Architecture guidelines

The intended direction of dependencies is inward:

- `entities`: core domain objects and rules; no Swing, HTTP, or database imports.
- `usecases`: application actions, input/output models, and interfaces (ports) for required external operations.
- `interfaceadapters`: controllers, presenters, and view models that translate between Swing and use cases.
- `frameworksanddrivers`: Swing screens and concrete API/database implementations.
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
