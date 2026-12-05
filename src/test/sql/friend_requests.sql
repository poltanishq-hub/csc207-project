-- Run after both app migrations in a disposable PostgreSQL database with Supabase auth roles.
begin;
insert into auth.users (id, raw_user_meta_data) values
('11111111-aaaa-4000-aaaa-111111111111', '{"username":"req_alice","display_name":"Alice"}'),
('22222222-bbbb-4000-bbbb-222222222222', '{"username":"req_bob","display_name":"Bob"}'),
('33333333-cccc-4000-cccc-333333333333', '{"username":"req_eve","display_name":"Eve"}');

set local role authenticated;
do $$
declare
    alice constant uuid := '11111111-aaaa-4000-aaaa-111111111111';
    bob constant uuid := '22222222-bbbb-4000-bbbb-222222222222';
    eve constant uuid := '33333333-cccc-4000-cccc-333333333333';
    request_id uuid;
begin
    perform set_config('request.jwt.claim.sub', alice::text, true);
    begin
        insert into public.geochallenge_friendships (requester_id, addressee_id, status)
        values (alice, bob, 'accepted');
        raise exception 'A sender created an accepted friendship directly';
    exception when insufficient_privilege then null;
    end;
    insert into public.geochallenge_friendships (requester_id, addressee_id)
        values (alice, bob) returning id into request_id;
    if not exists (select from public.geochallenge_friend_list where id = request_id
                   and status = 'pending' and username = 'req_bob' and addressee_id = bob) then
        raise exception 'Sender cannot see outgoing pending request';
    end if;
    update public.geochallenge_friendships set status = 'accepted' where id = request_id;
    if found then raise exception 'Sender accepted their own request'; end if;

    perform set_config('request.jwt.claim.sub', eve::text, true);
    if exists (select from public.geochallenge_friend_list where id = request_id) then
        raise exception 'Request visible to a third player';
    end if;
    delete from public.geochallenge_friendships where id = request_id;
    if found then raise exception 'Third player deleted another pair’s request'; end if;

    perform set_config('request.jwt.claim.sub', bob::text, true);
    if not exists (select from public.geochallenge_friend_list where id = request_id
                   and status = 'pending' and username = 'req_alice' and addressee_id = bob) then
        raise exception 'Recipient cannot see incoming pending request';
    end if;
    begin
        insert into public.geochallenge_friendships (requester_id, addressee_id) values (bob, alice);
        raise exception 'Opposite-direction duplicate request succeeded';
    exception when unique_violation then null;
    end;
    begin
        update public.geochallenge_friendships set requester_id = eve where id = request_id;
        raise exception 'Recipient changed a participant';
    exception when insufficient_privilege then null;
    end;
    delete from public.geochallenge_friendships where id = request_id and status = 'pending';
    if not found then raise exception 'Recipient could not reject'; end if;
    perform set_config('request.jwt.claim.sub', alice::text, true);
    if exists (select from public.geochallenge_friend_list where id = request_id) then
        raise exception 'Rejected request still visible to sender';
    end if;
    insert into public.geochallenge_friendships (requester_id, addressee_id)
        values (alice, bob) returning id into request_id;
    delete from public.geochallenge_friendships where id = request_id and status = 'pending';
    if not found then raise exception 'Sender could not cancel'; end if;
    perform set_config('request.jwt.claim.sub', bob::text, true);
    if exists (select from public.geochallenge_friend_list where id = request_id) then
        raise exception 'Canceled request still visible to recipient';
    end if;
    insert into public.geochallenge_friendships (requester_id, addressee_id)
        values (bob, alice) returning id into request_id;
    perform set_config('request.jwt.claim.sub', alice::text, true);
    update public.geochallenge_friendships set status = 'accepted' where id = request_id;
    if not found then raise exception 'Recipient could not accept'; end if;
    if not exists (select from public.geochallenge_friend_list where id = request_id
                   and status = 'accepted' and username = 'req_bob') then
        raise exception 'Recipient did not gain accepted friend';
    end if;
    perform set_config('request.jwt.claim.sub', bob::text, true);
    if not exists (select from public.geochallenge_friend_list where id = request_id
                   and status = 'accepted' and username = 'req_alice') then
        raise exception 'Sender did not gain accepted friend';
    end if;
    delete from public.geochallenge_friendships where id = request_id and status = 'accepted';
    if not found then raise exception 'Could not remove accepted friendship'; end if;
    insert into public.geochallenge_friendships (requester_id, addressee_id)
        values (bob, alice) returning id into request_id;
    perform set_config('request.jwt.claim.sub', alice::text, true);
    if not exists (select from public.geochallenge_friend_list where id = request_id
                   and status = 'pending' and username = 'req_bob') then
        raise exception 'New request after removal invisible to recipient';
    end if;
    update public.geochallenge_friendships set status = 'accepted' where id = request_id;
    if not found then raise exception 'Could not accept request after removal'; end if;
end;
$$;
rollback;
