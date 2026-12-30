-- CircleRush initial schema: profiles, friendships, best-score records and
-- security-definer RPCs used by the Android client.

create table public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    username text not null,
    friend_code text not null unique,
    best_score numeric(5,2) not null default 0 check (best_score >= 0 and best_score <= 100),
    games_played integer not null default 0 check (games_played >= 0),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create unique index profiles_username_lower_key on public.profiles (lower(username));
create index profiles_best_score_idx on public.profiles (best_score desc, updated_at asc);

create table public.friendships (
    user_id uuid not null references public.profiles(id) on delete cascade,
    friend_id uuid not null references public.profiles(id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (user_id, friend_id),
    check (user_id <> friend_id)
);

create index friendships_user_idx on public.friendships (user_id);

create table public.scores (
    id bigint generated always as identity primary key,
    user_id uuid not null references public.profiles(id) on delete cascade,
    score numeric(5,2) not null check (score >= 0 and score <= 100),
    created_at timestamptz not null default now()
);

create index scores_user_idx on public.scores (user_id, created_at desc);

alter table public.profiles enable row level security;
alter table public.friendships enable row level security;
alter table public.scores enable row level security;

-- The app only reaches data through the security-definer RPCs below.
revoke all on table public.profiles from anon, authenticated;
revoke all on table public.friendships from anon, authenticated;
revoke all on table public.scores from anon, authenticated;

create or replace function public.generate_random_username()
returns text
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    adjectives text[] := array[
        'Veloz', 'Curioso', 'Astuto', 'Tranquilo', 'Brillante',
        'Salvaje', 'Alegre', 'Audaz', 'Feroz', 'Suave', 'Listo', 'Fiel'
    ];
    nouns text[] := array[
        'Pulpo', 'Zorro', 'Lince', 'Cometa', 'Cohete', 'Gato',
        'Buho', 'Dragon', 'Tigre', 'Panda', 'Halcon', 'Delfin'
    ];
    candidate text;
begin
    loop
        candidate := adjectives[1 + floor(random() * array_length(adjectives, 1))::int]
            || nouns[1 + floor(random() * array_length(nouns, 1))::int]
            || lpad((floor(random() * 10000))::int::text, 4, '0');
        exit when not exists (
            select 1 from public.profiles where lower(username) = lower(candidate)
        );
    end loop;
    return candidate;
end;
$$;

create or replace function public.generate_friend_code()
returns text
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    candidate text;
begin
    loop
        candidate := '';
        for i in 1..6 loop
            candidate := candidate || substr(alphabet, 1 + floor(random() * 32)::int, 1);
        end loop;
        exit when not exists (
            select 1 from public.profiles where friend_code = candidate
        );
    end loop;
    return candidate;
end;
$$;

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    insert into public.profiles (id, username, friend_code)
    values (new.id, public.generate_random_username(), public.generate_friend_code())
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- Returns the authenticated player's profile plus their global rank.
create or replace function public.get_my_profile()
returns table (
    id uuid,
    username text,
    friend_code text,
    best_score numeric,
    games_played integer,
    global_rank bigint,
    created_at timestamptz
)
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'not_authenticated';
    end if;

    insert into public.profiles (id, username, friend_code)
    values (v_uid, public.generate_random_username(), public.generate_friend_code())
    on conflict (id) do nothing;

    return query
    select
        p.id,
        p.username,
        p.friend_code,
        p.best_score,
        p.games_played,
        case
            when p.best_score > 0 then (
                select count(*)::bigint + 1
                from public.profiles ranked
                where ranked.best_score > p.best_score
            )
            else null
        end as global_rank,
        p.created_at
    from public.profiles p
    where p.id = v_uid;
end;
$$;

create or replace function public.update_username(p_username text)
returns text
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_clean text := btrim(coalesce(p_username, ''));
    v_lower text;
begin
    if v_uid is null then
        raise exception 'not_authenticated';
    end if;

    if v_clean !~ '^[A-Za-z0-9_]{3,20}$' then
        raise exception 'username_invalid';
    end if;

    v_lower := lower(v_clean);
    if v_lower in ('admin', 'administrador', 'circlerush', 'pibardos', 'pibardoslabs', 'system', 'sistema', 'moderator', 'moderador') then
        raise exception 'username_reserved';
    end if;

    insert into public.profiles (id, username, friend_code)
    values (v_uid, public.generate_random_username(), public.generate_friend_code())
    on conflict (id) do nothing;

    begin
        update public.profiles
        set username = v_clean, updated_at = now()
        where id = v_uid;
    exception
        when unique_violation then
            raise exception 'username_taken';
    end;

    return v_clean;
end;
$$;

create or replace function public.get_global_leaderboard(p_limit integer default 50)
returns table (
    rank bigint,
    username text,
    best_score numeric,
    is_me boolean
)
language sql
security definer
set search_path = public, pg_temp
as $$
    select
        ranked.rank,
        ranked.username,
        ranked.best_score,
        ranked.id = auth.uid() as is_me
    from (
        select
            p.id,
            p.username,
            p.best_score,
            p.updated_at,
            rank() over (order by p.best_score desc) as rank
        from public.profiles p
        where p.best_score > 0
    ) ranked
    order by ranked.best_score desc, ranked.updated_at asc
    limit greatest(1, least(coalesce(p_limit, 50), 100));
$$;

create or replace function public.get_friends_leaderboard()
returns table (
    rank bigint,
    username text,
    best_score numeric,
    is_me boolean
)
language sql
security definer
set search_path = public, pg_temp
as $$
    with participants as (
        select auth.uid() as player_id
        union
        select f.friend_id as player_id
        from public.friendships f
        where f.user_id = auth.uid()
    ),
    ranked as (
        select
            p.id,
            p.username,
            p.best_score,
            p.updated_at,
            rank() over (order by p.best_score desc) as rank
        from public.profiles p
        join participants pt on pt.player_id = p.id
        where pt.player_id is not null
    )
    select
        ranked.rank,
        ranked.username,
        ranked.best_score,
        ranked.id = auth.uid() as is_me
    from ranked
    order by ranked.best_score desc, ranked.updated_at asc;
$$;

create or replace function public.add_friend_by_code(p_code text)
returns text
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_code text := upper(btrim(coalesce(p_code, '')));
    v_friend_id uuid;
    v_friend_username text;
begin
    if v_uid is null then
        raise exception 'not_authenticated';
    end if;

    select p.id, p.username
    into v_friend_id, v_friend_username
    from public.profiles p
    where p.friend_code = v_code
    limit 1;

    if v_friend_id is null then
        raise exception 'friend_not_found';
    end if;
    if v_friend_id = v_uid then
        raise exception 'cannot_add_self';
    end if;

    insert into public.friendships (user_id, friend_id)
    values (v_uid, v_friend_id), (v_friend_id, v_uid)
    on conflict do nothing;

    return v_friend_username;
end;
$$;

create or replace function public.remove_friend_by_username(p_username text)
returns boolean
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_friend_id uuid;
begin
    if v_uid is null then
        raise exception 'not_authenticated';
    end if;

    select p.id into v_friend_id
    from public.profiles p
    where lower(p.username) = lower(btrim(coalesce(p_username, '')))
    limit 1;

    if v_friend_id is null then
        return false;
    end if;

    delete from public.friendships
    where (user_id = v_uid and friend_id = v_friend_id)
       or (user_id = v_friend_id and friend_id = v_uid);

    return true;
end;
$$;

-- Called only by the Edge Function with the service role after recalculating
-- the score from the submitted normalized drawing points.
create or replace function public.record_validated_score(p_user_id uuid, p_score numeric)
returns table (
    best_score numeric,
    games_played integer,
    is_new_best boolean,
    global_rank bigint
)
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_old_best numeric;
    v_new_best boolean;
begin
    if p_user_id is null then
        raise exception 'invalid_user';
    end if;
    if p_score is null or p_score < 0 or p_score > 100 then
        raise exception 'invalid_score';
    end if;

    select p.best_score
    into v_old_best
    from public.profiles p
    where p.id = p_user_id
    for update;

    if not found then
        raise exception 'profile_not_found';
    end if;

    v_new_best := p_score > v_old_best;

    update public.profiles
    set
        best_score = greatest(best_score, p_score),
        games_played = games_played + 1,
        updated_at = case when v_new_best then now() else updated_at end
    where id = p_user_id;

    if v_new_best then
        insert into public.scores (user_id, score) values (p_user_id, p_score);
    end if;

    return query
    select
        p.best_score,
        p.games_played,
        v_new_best,
        case
            when p.best_score > 0 then (
                select count(*)::bigint + 1
                from public.profiles ranked
                where ranked.best_score > p.best_score
            )
            else null
        end
    from public.profiles p
    where p.id = p_user_id;
end;
$$;

revoke all on function public.generate_random_username() from public, anon, authenticated;
revoke all on function public.generate_friend_code() from public, anon, authenticated;
revoke all on function public.handle_new_user() from public, anon, authenticated;

revoke all on function public.get_my_profile() from public, anon;
revoke all on function public.update_username(text) from public, anon;
revoke all on function public.get_global_leaderboard(integer) from public, anon;
revoke all on function public.get_friends_leaderboard() from public, anon;
revoke all on function public.add_friend_by_code(text) from public, anon;
revoke all on function public.remove_friend_by_username(text) from public, anon;
revoke all on function public.record_validated_score(uuid, numeric) from public, anon, authenticated;

grant execute on function public.get_my_profile() to authenticated;
grant execute on function public.update_username(text) to authenticated;
grant execute on function public.get_global_leaderboard(integer) to authenticated;
grant execute on function public.get_friends_leaderboard() to authenticated;
grant execute on function public.add_friend_by_code(text) to authenticated;
grant execute on function public.remove_friend_by_username(text) to authenticated;
grant execute on function public.record_validated_score(uuid, numeric) to service_role;
