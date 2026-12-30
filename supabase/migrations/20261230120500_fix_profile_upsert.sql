-- Use the primary-key constraint name in ON CONFLICT so PL/pgSQL OUT
-- parameters (e.g. "id") cannot be confused with table columns.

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
    on conflict on constraint profiles_pkey do nothing;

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
    on conflict on constraint profiles_pkey do nothing;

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

revoke all on function public.get_my_profile() from public, anon;
revoke all on function public.update_username(text) from public, anon;
grant execute on function public.get_my_profile() to authenticated;
grant execute on function public.update_username(text) to authenticated;
