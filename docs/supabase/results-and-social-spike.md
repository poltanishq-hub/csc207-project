# Supabase Results and Social Persistence Spike

This guide provides setup and verification instructions for the database schema owned by **P1** (Leaderboard, Results, and Social Persistence).

---

## 1. Ownership & Scope

This migration owns:
- `public.geochallenge_daily_results`
- `public.geochallenge_round_results`
- `public.geochallenge_friendships`
- `public.geochallenge_friend_list`
- `public.geochallenge_leaderboard_view`
- The atomic result-save function `public.geochallenge_save_result(jsonb)`, indexes, and row-level security (RLS) policies.

It depends upon `public.geochallenge_profiles` (created in `docs/supabase/geochallenge_auth_spike.sql` by P3).

---

## 2. Dashboard Setup Instructions

1. Log in to the shared Supabase project.
2. Ensure `geochallenge_auth_spike.sql` has already been run.
3. Open **SQL Editor → New query**, paste the full [results and social migration](geochallenge_results_and_social.sql) from this branch, and click **Run** once. Use the updated file even if an earlier version was applied. It installs the friend-list view and enforces one active relationship per pair in either direction. If an older installation has duplicates, the migration keeps one accepted row in preference to a pending row.
4. Verify in **Table Editor** that `geochallenge_daily_results`, `geochallenge_round_results`, and `geochallenge_friendships` appear with RLS enabled.

---

## 3. RLS Security Model

- **Public Client Safety:** The desktop application communicates using the `publishable/anon` key and user JWT tokens. It has no service-role key.
- **Write Isolation:**
  - A user can only insert daily results where `user_id = auth.uid()`.
  - A user can only insert round results attached to their own daily result.
  - A request starts pending. Either participant can dismiss it, and only the recipient can accept it. Existing accepted friendships stay accepted when the social migration is reapplied.
- **Read Access:**
  - Daily results are readable by all authenticated users to allow global leaderboard computation.
  - Round results are readable by all authenticated users for performance reviews.
  - Friendships are private: only visible to the two users involved in the relationship.

---

## 4. How a completed score reaches the leaderboard

Finishing the fifth round in the app calls `POST /rest/v1/rpc/geochallenge_save_result` with a signed-in user token. The JSON body has a single `result` argument containing the result ID, player ID, Toronto challenge date, completion timestamp, total, and five numbered round records. The function saves the total and rounds together in one transaction. A missed guess is a saved round with zero points.

Use the app flow below to create test scores. Inserting a daily total by itself leaves that player’s daily result incomplete and occupies their one result for that date. The leaderboard view excludes historical results with fewer than five round records.

## 5. Two-account acceptance check

1. Run the branch containing the fix, or pull `master` after the PR merges. Complete the dashboard setup above. In IntelliJ, open the Maven project and run `ca.utoronto.csc207.geochallenge.Main` with the repository root as its working directory. Use your existing Main configuration with `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, `GOOGLE_STREET_VIEW_STATIC_API_KEY`, and `GOOGLE_MAPS_JAVASCRIPT_API_KEY`.
2. Use two test accounts, A and B, on the same Supabase project. Start with accounts who are not already friends and have not played today. To create one, choose **Create an account** on the login screen, enter a unique username, display name, email and password, then choose **Create account**. If email confirmation is enabled, confirm the email and log in. Write down both *usernames* for the friend check. Use one running app and switch accounts with **Log out**. Finish both games on the same Toronto date shown on Home. In the steps below, an already-selected leaderboard tab is disabled.
3. **As A**, choose **Play today's challenge → Show map**, click a position, then choose **Confirm guess → Next round**. Repeat for five rounds. After the fifth guess, wait for **View final results**, open it and record A’s total. Choose **Home → Log out**.
4. **As B**, complete all five rounds the same way and record B’s total. From the final results, choose **Leaderboard → Global**. Find both usernames with their recorded totals and five round scores. The higher total ranks first. Ties use earlier completion time, then username. Choose **Friends**. B should appear with the same score and A should be absent.
5. **Still as B**, choose **Manage Friends**, type A’s exact username, and click **Add Friend**. A appears above the friends list with **Cancel**. On **Leaderboard → Friends**, B still sees only their own score. Sign in as A and open **Manage Friends**. B appears above the list with **Accept** and **Reject**. Choose **Accept**. Both players now see each other as friends and can compare their original scores.
6. As A, choose **Back to Home**. Choose **View today's results** and verify A’s saved total. Open **Leaderboard → Friends** and verify that A can also see B. Choose **Manage Friends**, select B’s row and click **Remove Selected**. Return to **Leaderboard → Friends**. A should remain and B should disappear. Switch to **Global** and verify both scores are still present.

7. Send a fresh request to the player you removed. Switch accounts and confirm the search box is empty. Type the sender’s username: **Add Friend** should be disabled while the incoming request is pending. Accept it and confirm the friendship appears on both screens.

### Optional database cross-check

In the Supabase SQL Editor, substitute the two actual usernames and the date shown on Home. Expect two rows, five rounds each, and the same totals and order as the app’s Global board for those players.

```sql
select username, total_score, completed_at, json_array_length(round_results) as rounds
from public.geochallenge_leaderboard_view
where username in ('player_a', 'player_b')
  and challenge_date = date '2026-12-04'
order by total_score desc, completed_at asc, username asc;
```
