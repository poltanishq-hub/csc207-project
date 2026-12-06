# GeoGuessr Daily Challenge

Five street photos, five guesses, one challenge shared by everyone that day. Study each photo, place a pin on the map, then see how far your guess landed from the camera. At the end, compare your score out of 25,000 with friends or the global leaderboard.

## Team Information

### Team Members

| Team member | Project role |
|---|---|
| Safid Musabbir ([safidm](https://github.com/safidm)) | P1 · Leaderboards, friendships, and shared result storage |
| Tanishq Pol ([poltanishq-hub](https://github.com/poltanishq-hub)) | P2 · Round gameplay, imagery, guess map, and scoring |
| Khizar Zaman ([khizar-z](https://github.com/khizar-z)) | P3 · Account access, player session, and Home |
| Sophie Ivanovic ([sophie-debug-art](https://github.com/sophie-debug-art)) | P4 · Round reveals and final score breakdown |

## Project Description

### Domain

**Geography and social gaming.** This Java Swing desktop game gives players the same five photos in the same order for a given Toronto date. The daily challenge resets at midnight in `America/Toronto`. Each target has a fixed Mapillary image ID. The app scores the distance to the camera’s actual capture coordinates, so a player who recognizes the exact street corner can earn the full 5,000 points.

## User Stories

### User Story 1 — Access my account

As a player, I want to register and sign in so I can return to my scores and friends under the same identity.

### User Story 2 — Play today’s challenge

As a player, I want to inspect a photo and place a guess on a map in each of five timed rounds so I can have fun and earn a daily score.

### User Story 3 — Understand my score

As a player, I want to see where each guess landed, how far it was from the target, and how many points it earned so I can understand my total.

### User Story 4 — Compare with other players

As a player, I want to connect with friends and compare completed scores on global and friends-only leaderboards so I can see how we did on the same challenge.

## Use Cases

### Use Case 1 — Sign in and reach Home

| Primary actor | Precondition | Trigger |
|---|---|---|
| Returning player | The player has a registered account and is signed out. | The player submits the login form. |

1. The player enters their email and password.
2. Supabase authenticates the credentials. The app retrieves the public player profile and starts an in-memory session.
3. Home shows the player’s username and checks whether they have completed today’s challenge.

**Outcome** — The player can open today’s game or saved result, manage friends, or view rankings. Logging out clears the local session.

**Alternatives** — A new player chooses **Create an account** and supplies a unique username, display name, email, and password. Invalid input or rejected credentials keep the player on the form with feedback.

### Use Case 2 — Play and score a round

| Primary actor | Precondition | Trigger |
|---|---|---|
| Signed-in player | Today’s challenge is unfinished. | The player chooses **Play today’s challenge**, or **Next round** after a reveal. |

1. The game loads the round’s photo and starts its two-minute timer.
2. The player chooses **Show map**, clicks to place a marker, and can move it or return to the photo.
3. **Confirm guess** locks the marker. The game calculates the great-circle distance in kilometres and awards `round(5000 × exp(−(distanceKm / 5000)²))` points. An exact guess earns 5,000 points. A sufficiently distant guess rounds to zero.
4. The reveal shows the target, the guess, the distance, and the points. After rounds one through four, the player advances with **Next round**.

**Outcome** — The session records exactly one result for the round.

**Alternatives** — When time expires, the game scores the last marker placed. With no marker, it records a missed round worth zero. An image retry reloads the same photo. If map tiles fail, the timer pauses and **Retry map** resumes the same round.

### Use Case 3 — Review a completed challenge

| Primary actor | Precondition | Trigger |
|---|---|---|
| Signed-in player | The player has finished round five or already has a saved result for today. | The player chooses **View final results** after playing or **View today’s results** on Home. |

1. After the fifth round, the game totals the five scores and saves the daily result and its five round records together. On a return visit, it retrieves that player’s saved result.
2. The final screen shows the total out of 25,000 and one row per round with the target name, guessed coordinates, distance, and points. A missed round is marked **No guess**.
3. The player can return Home or open the leaderboard for that result’s date.

**Outcome** — The player can revisit the breakdown without starting a second scored attempt.

**Alternative** — If saving fails, the game keeps the completed result in the current session and offers **Retry**.

### Use Case 4 — Compare daily scores

| Primary actor | Precondition | Trigger |
|---|---|---|
| Signed-in player | The player is on Home or the final results screen. | The player opens the leaderboard. |

1. The player chooses **Global** or **Friends**. The app loads completed results for the challenge date.
2. The global board ranks all finishers. The friends board includes the player and accepted friends who finished.
3. The player compares totals and round scores. Higher totals rank first. Ties use earlier completion time, then username.

**Outcome** — The player sees the standings for the selected group and date.

**Alternatives** — An empty board shows an empty-state message. After a failed load, retry uses the selected board and date.

### Use Case 5 — Connect with a friend

| Primary actor | Precondition | Trigger |
|---|---|---|
| Two signed-in players | Both have public usernames. | One opens **Friends** and enters the other’s exact username. |

1. The sender chooses **Add Friend**. Both players see the pending request.
2. The recipient chooses **Accept**. Each player appears in the other’s friends list.
3. Once both finish the same daily challenge, they can compare scores on the friends board.

**Outcome** — The accepted friendship persists across sessions.

**Alternatives** — The sender can cancel, the recipient can reject, and either player can remove an accepted friendship. A pending request prevents a duplicate in either direction.

## Minimal Viable Product (MVP)

| Team member | MVP use case led |
|---|---|
| Khizar (P3) | UC1 · Register, sign in, maintain the session, and reach Home |
| Tanishq (P2) | UC2 · Load the daily photo, collect a map guess, and score each round |
| Sophie (P4) | UC3 · Present round results and the saved five-round breakdown |
| Safid Musabbir (P1) | UC4 and UC5 · Rank saved scores and manage the relationships used by the friends board |

The MVP runs from registration through a saved score and a comparison between two accounts. Panoramic navigation, streaks, and live multiplayer are outside this release. The [project specification](geoguessr_daily_challenge_spec.md) records the original scope.

## Entities

| Class | Instance variables | Relevant methods |
|---|---|---|
| `PlayerProfile` | `userId`, `username`, `displayName` | `getUserId()` identifies the account across results and friendships. `getUsername()` provides the public search name. |
| `GeoPoint` | `latitude`, `longitude` | `distanceTo(other)` computes great-circle distance in kilometres. |
| `RoundResult` | `roundNumber`, `locationId`, `guess`, `distanceKm`, `score` | `missed(roundNumber, locationId)` creates a zero-point round. `getGuess()` and `getScore()` supply the breakdown. |
| `DailyResult` | `id`, `userId`, `challengeDate`, `roundResults`, `totalScore`, `completedAt` | `getRoundResults()` supplies the five rounds. `getTotalScore()` supplies the daily total. |
| `Friendship` | `requesterId`, `addresseeId`, `status`, `createdAt` | `involves(userId)` checks participation. `getStatus()` identifies the relationship state. |
| `LeaderboardEntry` | `rank`, `userId`, `username`, `displayName`, `totalScore`, `completedAt`, `dailyResult` | `getRank()` supplies the player’s standing. `getRoundResults()` exposes the score breakdown. |

## API Usage

| API or service | How the program uses it | Verification |
|---|---|---|
| Mapillary Graph API | Java requests metadata for a pinned image ID, downloads its thumbnail, and associates the photo with its capture coordinates and photographer credit. [API documentation](https://www.mapillary.com/developer/api-documentation/) | Live requests succeeded for all 12 catalog photos. Five were played through the desktop UI in one challenge. |
| Microsoft road tiles via JXMapViewer | The Swing map requests road tiles over HTTPS as players pan and zoom. JXMapViewer handles the map display, marker placement, and reveal. [Tile system](https://learn.microsoft.com/en-us/bingmaps/articles/bing-maps-tile-system) · [JXMapViewer2](https://github.com/msteiger/jxmapviewer2) | The live five-round playthrough loaded tiles and accepted guesses. An offline regression test also exercises tile failure and retry. |
| Supabase Auth | Registers players and exchanges email/password credentials for a session. [Auth documentation](https://supabase.com/docs/guides/auth) | The team’s live sign-up and login spike passed. [Spike procedure](docs/supabase/auth-spike.md) |
| Supabase Data REST API (PostgREST) | Loads public profiles, stores completed games through `geochallenge_save_result`, reads leaderboards, and persists friend requests. [Data API documentation](https://supabase.com/docs/guides/api) | The live auth spike included a profile read. Repository tests and local SQL checks cover scoring and social operations. The live map playthrough used an in-memory result repository. [Two-account database check](docs/supabase/results-and-social-spike.md#5-two-account-acceptance-check) |

## Design Diagrams

### UML Class Diagram

The diagram shows the data a completed game carries into the results screen and leaderboard. Profile and friendship links use player IDs.

```mermaid
classDiagram
    PlayerProfile "1" <-- "0..*" DailyResult : userId
    DailyResult "1" *-- "5" RoundResult : rounds
    RoundResult --> "0..1" GeoPoint : guess
    LeaderboardEntry --> "1" DailyResult : breakdown
    Friendship --> PlayerProfile : requesterId
    Friendship --> PlayerProfile : addresseeId
```

**UC2 · Confirm a guess.** The controller and presenter depend on boundaries owned by the use case. The game and reveal views observe the same view model. The session gets photos and persists results through separate data access interfaces.

```mermaid
classDiagram
    class DailyGameInputBoundary {
        <<interface>>
        +finishRound(FinishRoundInputData)
    }
    class DailyGameOutputBoundary {
        <<interface>>
        +roundFinished(FinishRoundOutputData)
    }
    class ResultRepository {
        <<interface>>
    }
    class RoundPhotoSource {
        <<interface>>
    }
    ChallengeGameView --> DailyGameController : submits guess
    DailyGameController --> DailyGameInputBoundary
    DailyGameController ..> FinishRoundInputData : creates
    DailyGameSession ..|> DailyGameInputBoundary
    DailyGameSession --> DailyGameOutputBoundary : publishes
    DailyGameSession ..> FinishRoundOutputData : creates
    DailyGameSession --> RoundResult : records
    DailyGameSession --> ResultRepository
    DailyGameSession --> RoundPhotoSource
    SupabaseResultRepository ..|> ResultRepository
    MapillaryPhotoSource ..|> RoundPhotoSource
    RoundResultPresenter ..|> DailyGameOutputBoundary
    RoundResultPresenter --> RoundViewModel : updates
    RoundResultView --> RoundViewModel : observes
    ChallengeGameView --> RoundViewModel : observes
```

### Sequence Diagrams

**UC1 · Start a session.** The gateway handles the provider calls. The interactor starts the session only after it has a player profile.

```mermaid
sequenceDiagram
    actor Player
    participant UI as LoginView
    participant C as AuthController
    participant I as LoginInteractor
    participant G as SupabaseAuthGateway
    participant S as UserSession
    participant P as AuthPresenter
    Player->>UI: Submit email and password
    UI->>C: login(email, password)
    C->>I: execute(input)
    I->>G: login(request)
    G-->>I: AuthenticationResult with profile
    I->>S: start(profile)
    I->>P: prepareSuccessView(output)
    P-->>Player: Open Home
```

**UC2–UC3 · Score a guess and save the fifth round.** The map supplies coordinates. The session owns scoring, while the presenter formats the reveal.

```mermaid
sequenceDiagram
    actor Player
    participant V as ChallengeGameView
    participant M as JxGuessMap
    participant C as DailyGameController
    participant S as DailyGameSession
    participant P as RoundResultPresenter
    participant VM as RoundViewModel
    participant R as ResultRepository
    Player->>V: Confirm guess
    V->>M: reveal(actual)
    M-->>V: Locked guess
    V->>C: finishRound(round, guess, actual)
    C->>S: finishRound(input) via input boundary
    S->>P: roundFinished(output) via output boundary
    P->>VM: Publish formatted reveal
    VM-->>V: Round changed
    alt Rounds 1 through 4
        V-->>Player: Reveal and Next round
    else Round 5
        V->>C: saveGame()
        C->>S: saveGame() via input boundary
        S->>R: saveCompletedResult(completed)
        S->>P: gameSaved(result) via output boundary
        P->>VM: Publish saved result
        VM-->>V: Game saved
        V-->>Player: Offer View final results
    end
```

**UC4 · Load the friends leaderboard.** The signed-in player’s ID and challenge date travel together through the request.

```mermaid
sequenceDiagram
    actor Player
    participant V as LeaderboardView
    participant C as LeaderboardController
    participant I as GetLeaderboardInteractor
    participant R as LeaderboardRepository
    participant P as LeaderboardPresenter
    participant VM as LeaderboardViewModel
    Player->>V: Select Friends
    V->>C: Request friends board for date
    C->>I: execute(input)
    I->>R: friendsLeaderboard(playerId, date)
    R-->>I: Ranked entries
    I->>P: prepareSuccessView(output)
    P->>VM: Set ranked rows and publish state
    VM-->>V: Refresh the table
```

## How to Run

You need a graphical desktop, a JDK (the Maven build targets Java 11), Maven 3.9+ or IntelliJ IDEA’s bundled Maven, and internet access for live play.

1. Open the folder containing `pom.xml` in IntelliJ and load the Maven project.
2. **Set up Supabase once per project.** For a new demo database, enable email/password authentication. The immediate sign-up-to-Home flow uses **Confirm email** off. In the Supabase SQL Editor, run the [profile schema](docs/supabase/geochallenge_auth_spike.sql) first and the [results and social migration](docs/supabase/geochallenge_results_and_social.sql) second. Teammates using an already-configured project can proceed to step 3.
3. Create an IntelliJ **Application** run configuration for `ca.utoronto.csc207.geochallenge.Main`. Use the repository root as its working directory. Under **Environment variables**, set the following values. [.env.example](.env.example) lists the names.

   | Variable | Value |
   |---|---|
   | `SUPABASE_URL` | The project’s HTTPS base URL |
   | `SUPABASE_PUBLISHABLE_KEY` | The project’s publishable client key |
   | `MAPILLARY_ACCESS_TOKEN` | A Mapillary client access token for loading round photos |

   The app reads the two Supabase variables from the running Java process. Mapillary also reads its token from a project-root `.env`. Keep real credentials out of Git and use only a publishable Supabase key in the desktop client.

4. Run `Main`, create an account or log in, then choose **Play today's challenge**. After the fifth round, open **View final results** and choose **Leaderboard** to compare scores.

Run these commands from the repository root to test and package the application.

```sh
mvn test
mvn package
```

## Notes

`Main` and `GameComposition` wire the app. Entities hold game data, use cases own the rules and repository interfaces, and the outer adapters handle Swing, HTTP, and PostgreSQL access through Supabase. This lets the same round-scoring code run with live imagery or test fixtures.

For a team demo, run the [two-account walkthrough](docs/supabase/results-and-social-spike.md#5-two-account-acceptance-check) to check saved scores, rankings, and friend requests on the shared project. For development, use a feature branch, run `mvn test`, and have a teammate review the PR into `master`.
