-- Run after both GeoChallenge migrations in a disposable PostgreSQL test database.
begin;
do $$
declare
    player uuid := gen_random_uuid();
    header_only uuid := gen_random_uuid();
    partial_game uuid := gen_random_uuid();
    finished_game uuid := gen_random_uuid();
    visible_rounds json;
begin
    insert into auth.users (id, raw_user_meta_data)
    values (player, jsonb_build_object('username', 'test_' || left(player::text, 8),
                                      'display_name', 'Leaderboard fixture'));
    insert into public.geochallenge_daily_results (id, user_id, challenge_date, total_score)
    values (header_only, player, date '2000-01-01', 0),
           (partial_game, player, date '2000-01-02', 0),
           (finished_game, player, date '2000-01-03', 0);
    insert into public.geochallenge_round_results (daily_result_id, round_number, location_id, score)
    select partial_game, n, 'location-' || n, 0 from generate_series(1, 4) as n
    union all
    select finished_game, n, 'location-' || n, 0 from generate_series(5, 1, -1) as n;

    if exists (select from public.geochallenge_leaderboard_view
               where daily_result_id in (header_only, partial_game)) then
        raise exception 'An unfinished game appeared on the leaderboard';
    end if;
    select round_results into strict visible_rounds from public.geochallenge_leaderboard_view
    where daily_result_id = finished_game;
    if (select array_agg((r->>'round_number')::int order by pos)
        from json_array_elements(visible_rounds) with ordinality as rounds(r, pos))
        is distinct from array[1,2,3,4,5] then
        raise exception 'Expected five ordered rounds, including missed guesses';
    end if;
end;
$$;
rollback;
