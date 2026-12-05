# P1 Database & Persistence: Plan and Progress Tracker

**Developer Role:** P1 (Leaderboard, Results, and Social Persistence)  
**Lead Use Case:** US-4 (Compare with other players / Leaderboards & Friends) & Result Storage for US-2/US-3  
**Architecture:** Clean Architecture & SOLID Principles  
**Backend:** Supabase PostgreSQL + REST Data API (PostgREST)  

---

## 1. Role & Objective Overview

As developer **P1**, the core responsibilities outlined in `geoguessr_daily_challenge_spec.md` are:
1. **Database Schema & Security (Supabase):**
   - Tables and constraints for storing daily challenge results (`daily_results`, `round_results`) and friend connections (`friendships`).
   - Row-Level Security (RLS) policies allowing authenticated desktop users to safely record their own scores and read global/friends leaderboards without service-role keys or plain SQL injection risks.
   - Consistent naming with existing tables (e.g. `geochallenge_profiles` created in P3's auth spike).
2. **Domain Contracts & Repository Interfaces:**
   - Define clean, inward-pointing interfaces: `ResultRepository`, `LeaderboardRepository`, `FriendshipRepository`.
   - Define data models: `DailyResult`, `RoundResult`, `LeaderboardEntry`, `Friendship`.
3. **In-Memory Fakes:**
   - Provide in-memory implementations of the repositories so the rest of the team (P2, P3, P4) can test and develop game play, authentication, and result presentation independently without network dependencies.
4. **Concrete Supabase Gateways:**
   - Implement production-ready repositories using `HttpTransport` + Jackson JSON handling that talk to Supabase's PostgREST API with the logged-in user's JWT token.
5. **US-4 Use Cases, Interface Adapters, Swing Views, and Wiring:**
   - Implement `GetLeaderboardInteractor`, `ManageFriendsInteractor`, controllers, presenters, view models, `LeaderboardView` (showing total and per-round scores), `FriendsView`, and wire them in `Main` / `MainFrame` / `HomeView`.
6. **Testing & Validation:**
   - Unit tests verifying contract behavior, sorting, tie-breaking, error handling, HTTP payload/response mapping, interactors, and presenters.

---

## 2. Subtask Breakdown & Progress

### Phase 1: Database Schema & Migration Design (SQL)

- [x] **Subtask 1.1 – 1.5: Schema, RLS Policies, Leaderboard View & Migration Script**
  - **Status:** Completed (`docs/supabase/geochallenge_results_and_social.sql`)

---

### Phase 2: Database Verification & HTTP Spike Testing

- [x] **Subtask 2.1: Write Setup & Verification Guide**
  - **Status:** Completed (`docs/supabase/results-and-social-spike.md`)

- [ ] **Subtask 2.2: Test HTTP Spike with Live Supabase Project**
  - **Goal:** Run `docs/supabase/geochallenge_results_and_social.sql` in the shared Supabase SQL Editor and test inserting/reading rows with real tokens.
  - **Status:** Pending manual execution in your Supabase dashboard.

---

### Phase 3: Clean Architecture Contracts & Domain Entities

- [x] **Subtask 3.1: Define Entities and Data Objects** (`RoundResult`, `DailyResult`, `LeaderboardEntry` with `dailyResult` & `roundResults`, `Friendship`)
  - **Status:** Completed

- [x] **Subtask 3.2: Define Repository Interfaces** (`ResultRepository`, `LeaderboardRepository`, `FriendshipRepository`)
  - **Status:** Completed

---

### Phase 4: In-Memory / Test Repositories

- [x] **Subtask 4.1: Implement In-Memory Repositories** (`InMemoryResultRepository`, `InMemoryLeaderboardRepository`, `InMemoryFriendshipRepository`)
  - **Status:** Completed

- [x] **Subtask 4.2: Unit Tests for Repository Contracts** (`InMemoryRepositoriesTest`)
  - **Status:** Completed

---

### Phase 5: Concrete Supabase Gateways & Resilience

- [x] **Subtask 5.1: PostgREST HTTP Client, Session Token Store & JSON Mapper**
  - **Files:** `SupabaseSessionStore`, `SupabaseRestClient`, `SupabaseResultMapper`, `DataAccessException`, updated `SupabaseAuthGateway`
  - **Status:** Completed

- [x] **Subtask 5.2: Implement `SupabaseResultRepository`**
  - **Status:** Completed + unit tested (`SupabaseResultRepositoryTest`)

- [x] **Subtask 5.3: Implement `SupabaseLeaderboardRepository` & `SupabaseFriendshipRepository`**
  - **Status:** Completed + unit tested (`SupabaseLeaderboardRepositoryTest`, `SupabaseFriendshipRepositoryTest`)

- [x] **Subtask 5.4: Error Handling & Resilience**
  - **Status:** Completed (HTTP errors, 409 conflicts, missing tokens, and `IOException`s mapped cleanly without leaking secrets).

---

### Phase 6: US-4 Use Cases, Presenters, Controllers & Swing UI

- [x] **Subtask 6.1: Use Case Interactors & Boundaries**
  - **Files:** `use_cases/leaderboard/*` (`GetLeaderboardInteractor`, etc.), `use_cases/friends/*` (`ManageFriendsInteractor`, etc.)
  - **Status:** Completed + unit tested (`GetLeaderboardInteractorTest`, `ManageFriendsInteractorTest`)

- [x] **Subtask 6.2: Interface Adapters (Controllers, Presenters, ViewModels)**
  - **Files:** `LeaderboardController`, `FriendsController`, `LeaderboardPresenter`, `FriendsPresenter`, `LeaderboardViewModel`, `FriendsViewModel`, updated `AppScreen`
  - **Status:** Completed + unit tested (`LeaderboardPresenterTest`, `FriendsPresenterTest`)

- [x] **Subtask 6.3: Swing Views & Composition Root Wiring**
  - **Files:** `LeaderboardView`, `FriendsView`, updated `HomeView`, `MainFrame`, `Main`
  - **Status:** Completed

---

## 3. Current Work Log

| Date | Subtask | Summary of Changes | Next Steps |
|------|---------|--------------------|------------|
| 2026-11-21 | Initialization | Created planning & progress document based on spec. | Set up files across the architectural layers. |
| 2026-11-22 | Initial File Creation | Created SQL migration, spike docs, domain entities, use-case repository interfaces, in-memory test repositories, and gateway skeletons. | Run HTTP Spike (2.2) or implement concrete Supabase PostgREST clients. |
| 2026-11-23 | Leaderboard Details Update | Updated `LeaderboardEntry` to include `dailyResult` and direct `roundResults` access; updated `InMemoryLeaderboardRepository`, tests, and SQL view. | Implement concrete gateways, US-4 interactors, UI, and tests. |
| 2026-11-29 | Full P1 Implementation | Implemented `SupabaseSessionStore`, `SupabaseRestClient`, `SupabaseResultMapper`, all 3 `Supabase*Repository` classes, `GetLeaderboardInteractor`, `ManageFriendsInteractor`, controllers, presenters, view models, `LeaderboardView` (with per-round scores), `FriendsView`, `Main`/`MainFrame`/`HomeView` wiring, and 28 new unit tests (78 total tests passing). | Run `docs/supabase/geochallenge_results_and_social.sql` in Supabase SQL Editor and test end-to-end with `.env` values. |
