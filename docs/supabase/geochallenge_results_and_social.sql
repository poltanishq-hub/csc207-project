-- GeoGuessr Daily Challenge: results and social persistence migration (P1)
--
-- Scope: Defines tables, RLS policies, views, and indexes for:
-- 1. Daily results (geochallenge_daily_results)
-- 2. Round results (geochallenge_round_results)
-- 3. Friend relationships (geochallenge_friendships)
-- 4. Public leaderboard view (geochallenge_leaderboard_view)
--
-- Depends on: geochallenge_profiles (from geochallenge_auth_spike.sql)

begin;

-- ============================================================================
-- 1. DAILY RESULTS TABLE
-- ============================================================================
create table if not exists public.geochallenge_daily_results (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    challenge_date date not null,
    total_score integer not null,
    completed_at timestamptz not null default now(),
    constraint geochallenge_daily_results_unique_user_date
        unique (user_id, challenge_date),
    constraint geochallenge_daily_results_total_score_range
        check (total_score between 0 and 25000)
);

-- Index for daily leaderboard lookups
create index if not exists idx_geochallenge_daily_results_date_score
    on public.geochallenge_daily_results (challenge_date, total_score desc, completed_at asc);

-- ============================================================================
-- 2. ROUND RESULTS TABLE
-- ============================================================================
create table if not exists public.geochallenge_round_results (
    id uuid primary key default gen_random_uuid(),
    daily_result_id uuid not null references public.geochallenge_daily_results(id) on delete cascade,
    round_number integer not null,
    location_id text not null,
    guess_lat double precision not null,
    guess_lon double precision not null,
    distance_km double precision not null,
    score integer not null,
    constraint geochallenge_round_results_unique_round
        unique (daily_result_id, round_number),
    constraint geochallenge_round_results_round_number_range
        check (round_number between 1 and 5),
    constraint geochallenge_round_results_score_range
        check (score between 0 and 5000),
    constraint geochallenge_round_results_distance_non_negative
        check (distance_km >= 0),
    constraint geochallenge_round_results_lat_range
        check (guess_lat between -90.0 and 90.0),
    constraint geochallenge_round_results_lon_range
        check (guess_lon between -180.0 and 180.0)
);

-- ============================================================================
-- An expired round has no guess or distance and earns zero. Existing rows remain valid.
alter table public.geochallenge_round_results
    alter column guess_lat drop not null,
    alter column guess_lon drop not null,
    alter column distance_km drop not null;
alter table public.geochallenge_round_results drop constraint if exists geochallenge_round_guess_consistent;
alter table public.geochallenge_round_results add constraint geochallenge_round_guess_consistent check (
    (guess_lat is not null and guess_lon is not null and distance_km is not null)
    or (guess_lat is null and guess_lon is null and distance_km is null and score = 0)
);

-- PostgREST executes this function in one transaction under the caller's RLS policies.
create or replace function public.geochallenge_save_result(result jsonb) returns void
language plpgsql security invoker set search_path = '' as $$
declare
    result_id uuid := (result->>'id')::uuid;
    owner_id uuid := (result->>'user_id')::uuid;
    play_date date := (result->>'challenge_date')::date;
    points integer;
begin
    if jsonb_array_length(result->'rounds') is distinct from 5 then
        raise exception 'A daily result requires five rounds';
    end if;
    select sum(r.score) into points from jsonb_to_recordset(result->'rounds') as r(score integer);
    if points is distinct from (result->>'total_score')::integer then
        raise exception 'Daily total does not match round scores';
    end if;
    insert into public.geochallenge_daily_results(id,user_id,challenge_date,total_score,completed_at)
    values(result_id, owner_id, play_date, points, (result->>'completed_at')::timestamptz)
    on conflict (user_id, challenge_date) do nothing;
    if not found then
        -- A retry after a lost response can acknowledge this exact submission.
        if exists (select 1 from public.geochallenge_daily_results
                   where id = result_id and user_id = owner_id and challenge_date = play_date) then
            return;
        end if;
        raise unique_violation using message = 'This daily challenge is already complete';
    end if;
    insert into public.geochallenge_round_results
        (daily_result_id, round_number, location_id, guess_lat, guess_lon, distance_km, score)
    select result_id, r.* from jsonb_to_recordset(result->'rounds') as
        r(round_number integer, location_id text, guess_lat float8, guess_lon float8, distance_km float8, score integer);
end;
$$;
revoke all on function public.geochallenge_save_result(jsonb) from public;
grant execute on function public.geochallenge_save_result(jsonb) to authenticated;

-- 3. FRIENDSHIPS TABLE
-- ============================================================================
create table if not exists public.geochallenge_friendships (
    id uuid primary key default gen_random_uuid(),
    requester_id uuid not null references auth.users(id) on delete cascade,
    addressee_id uuid not null references auth.users(id) on delete cascade,
    status text not null default 'pending',
    created_at timestamptz not null default now(),
    constraint geochallenge_friendships_no_self_friend
        check (requester_id <> addressee_id),
    constraint geochallenge_friendships_status_valid
        check (status in ('pending', 'accepted', 'rejected'))
);

-- Upgrade earlier installations. A pair may have been added in both directions.
-- Keep its accepted relationship (or earliest request), preserving existing friends.
alter table public.geochallenge_friendships
    alter column status set default 'pending',
    drop constraint if exists geochallenge_friendships_unique_pair;
with ranked as (
    select id, row_number() over (
        partition by least(requester_id, addressee_id), greatest(requester_id, addressee_id)
        order by (status = 'accepted') desc, created_at, id
    ) as position
    from public.geochallenge_friendships where status in ('pending', 'accepted')
)
delete from public.geochallenge_friendships f using ranked r
where f.id = r.id and r.position > 1;
create unique index if not exists geochallenge_friendships_active_pair
    on public.geochallenge_friendships (least(requester_id, addressee_id), greatest(requester_id, addressee_id))
    where status in ('pending', 'accepted');

create index if not exists idx_geochallenge_friendships_users
    on public.geochallenge_friendships (requester_id, addressee_id);

-- ============================================================================
-- 4. ROW LEVEL SECURITY (RLS) POLICIES
-- ============================================================================
alter table public.geochallenge_daily_results enable row level security;
alter table public.geochallenge_round_results enable row level security;
alter table public.geochallenge_friendships enable row level security;

-- 4.1 Daily results RLS:
-- Any authenticated user can read daily results for leaderboard calculation.
drop policy if exists geochallenge_daily_results_read on public.geochallenge_daily_results;
create policy geochallenge_daily_results_read
    on public.geochallenge_daily_results
    for select
    to authenticated
    using (true);

-- A player can only insert their own daily result.
drop policy if exists geochallenge_daily_results_insert on public.geochallenge_daily_results;
create policy geochallenge_daily_results_insert
    on public.geochallenge_daily_results
    for insert
    to authenticated
    with check (auth.uid() = user_id);

-- 4.2 Round results RLS:
-- Round breakdowns are visible to authenticated players (for review).
drop policy if exists geochallenge_round_results_read on public.geochallenge_round_results;
create policy geochallenge_round_results_read
    on public.geochallenge_round_results
    for select
    to authenticated
    using (true);

-- Round results can only be inserted if the parent daily_result belongs to auth.uid().
drop policy if exists geochallenge_round_results_insert on public.geochallenge_round_results;
create policy geochallenge_round_results_insert
    on public.geochallenge_round_results
    for insert
    to authenticated
    with check (
        exists (
            select 1 from public.geochallenge_daily_results dr
            where dr.id = daily_result_id and dr.user_id = auth.uid()
        )
    );

-- 4.3 Friendships RLS:
-- Players can view friendships in which they are either requester or addressee.
drop policy if exists geochallenge_friendships_read on public.geochallenge_friendships;
create policy geochallenge_friendships_read
    on public.geochallenge_friendships
    for select
    to authenticated
    using (auth.uid() = requester_id or auth.uid() = addressee_id);

-- Players can initiate a friend request/link where they are the requester.
drop policy if exists geochallenge_friendships_insert on public.geochallenge_friendships;
create policy geochallenge_friendships_insert
    on public.geochallenge_friendships
    for insert
    to authenticated
    with check (auth.uid() = requester_id and status = 'pending');

-- Only the recipient may accept. Column privileges below keep the endpoints immutable.
drop policy if exists geochallenge_friendships_accept on public.geochallenge_friendships;
create policy geochallenge_friendships_accept on public.geochallenge_friendships
    for update to authenticated
    using (auth.uid() = addressee_id and status = 'pending')
    with check (auth.uid() = addressee_id and status = 'accepted');

-- Either participant can dismiss a request or remove an accepted friendship.
drop policy if exists geochallenge_friendships_delete on public.geochallenge_friendships;
create policy geochallenge_friendships_delete
    on public.geochallenge_friendships
    for delete
    to authenticated
    using (auth.uid() = requester_id or auth.uid() = addressee_id);

-- ============================================================================
-- Resolve the other player's public name and the relationship in one snapshot.
create or replace view public.geochallenge_friend_list with (security_invoker = true) as
select f.id, f.addressee_id, f.status, p.user_id, p.username, p.display_name
from public.geochallenge_friendships f
join public.geochallenge_profiles p on p.user_id =
    case when f.requester_id = auth.uid() then f.addressee_id else f.requester_id end
where auth.uid() in (f.requester_id, f.addressee_id) and f.status in ('pending', 'accepted');

-- 5. LEADERBOARD VIEW
-- ============================================================================
-- Joins daily results with public profiles, ranked deterministically:
-- 1) total_score DESC
-- 2) completed_at ASC
-- 3) username ASC
create or replace view public.geochallenge_leaderboard_view
with (security_invoker = true) as
select
    dr.id as daily_result_id,
    dr.user_id,
    p.username,
    p.display_name,
    dr.challenge_date,
    dr.total_score,
    dr.completed_at,
    json_agg(json_build_object(
        'round_number', rr.round_number,
        'location_id', rr.location_id,
        'guess_lat', rr.guess_lat,
        'guess_lon', rr.guess_lon,
        'distance_km', rr.distance_km,
        'score', rr.score
    ) order by rr.round_number) as round_results
from public.geochallenge_daily_results dr
join public.geochallenge_profiles p on dr.user_id = p.user_id
join public.geochallenge_round_results rr on rr.daily_result_id = dr.id
group by dr.id, p.user_id
having count(*) = 5;

-- ============================================================================
-- 6. PERMISSIONS
-- ============================================================================
grant select, insert on public.geochallenge_daily_results to authenticated;
grant select, insert on public.geochallenge_round_results to authenticated;
revoke all on public.geochallenge_friendships from public, anon, authenticated;
grant select, delete, insert (requester_id, addressee_id, status), update (status)
    on public.geochallenge_friendships to authenticated;
grant select on public.geochallenge_friend_list to authenticated;
grant select on public.geochallenge_leaderboard_view to authenticated;

commit;
