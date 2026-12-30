-- Weekly leaderboard, score history with idempotent submissions and game modes.

alter table public.scores
    add column if not exists client_id uuid,
    add column if not exists mode text not null default 'normal';

alter table public.scores
    drop constraint if exists scores_mode_check;
alter table public.scores
    add constraint scores_mode_check check (mode in ('normal', 'no_guide', 'speed'));

create unique index if not exists scores_user_client_idx
    on public.scores (user_id, client_id)
    where client_id is not null;

create index if not exists scores_weekly_idx
    on public.scores (created_at desc, user_id, score desc);

drop function if exists public.record_validated_score(uuid, numeric);

create or replace function public.record_validated_score(
    p_user_id uuid,
    p_score numeric,
    p_client_id uuid default null,
    p_mode text default 'normal'
)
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
    v_score numeric := round(coalesce(p_score, -1), 2);
    v_mode text := case when p_mode in ('normal', 'no_guide', 'speed') then p_mode else 'normal' end;
begin
    if p_user_id is null then
        raise exception 'invalid_user';
    end if;
    if v_score < 0 or v_score > 100 then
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

    if p_client_id is not null and exists (
        select 1 from public.scores s
        where s.user_id = p_user_id and s.client_id = p_client_id
    ) then
        return query
        select
            p.best_score,
            p.games_played,
            false,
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
        return;
    end if;

    v_new_best := v_score > v_old_best;

    update public.profiles p
    set
        best_score = greatest(p.best_score, v_score),
        games_played = p.games_played + 1,
        updated_at = case when v_new_best then now() else p.updated_at end
    where p.id = p_user_id;

    insert into public.scores (user_id, score, client_id, mode)
    values (p_user_id, v_score, p_client_id, v_mode);

    delete from public.scores s
    where s.user_id = p_user_id
      and s.id not in (
          select recent.id
          from public.scores recent
          where recent.user_id = p_user_id
          order by recent.created_at desc, recent.id desc
          limit 100
      );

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

revoke all on function public.record_validated_score(uuid, numeric, uuid, text) from public, anon, authenticated;
grant execute on function public.record_validated_score(uuid, numeric, uuid, text) to service_role;

drop function if exists public.get_my_profile();

create or replace function public.get_my_profile()
returns table (
    id uuid,
    username text,
    friend_code text,
    best_score numeric,
    games_played integer,
    global_rank bigint,
    created_at timestamptz,
    weekly_best numeric,
    weekly_rank bigint
)
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_weekly_best numeric := 0;
    v_weekly_rank bigint := null;
begin
    if v_uid is null then
        raise exception 'not_authenticated';
    end if;

    insert into public.profiles (id, username, friend_code)
    values (v_uid, public.generate_random_username(), public.generate_friend_code())
    on conflict on constraint profiles_pkey do nothing;

    select coalesce(max(s.score), 0)
    into v_weekly_best
    from public.scores s
    where s.user_id = v_uid
      and s.created_at >= date_trunc('week', now());

    if v_weekly_best > 0 then
        select count(*)::bigint + 1
        into v_weekly_rank
        from (
            select s.user_id, max(s.score) as wb
            from public.scores s
            where s.created_at >= date_trunc('week', now())
            group by s.user_id
        ) other
        where other.wb > v_weekly_best;
    end if;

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
        p.created_at,
        v_weekly_best,
        v_weekly_rank
    from public.profiles p
    where p.id = v_uid;
end;
$$;

revoke all on function public.get_my_profile() from public, anon;
grant execute on function public.get_my_profile() to authenticated;

create or replace function public.get_weekly_leaderboard(p_limit integer default 50)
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
    with weekly as (
        select s.user_id, max(s.score) as best_score
        from public.scores s
        where s.created_at >= date_trunc('week', now())
        group by s.user_id
    ),
    ranked as (
        select
            p.id,
            p.username,
            w.best_score,
            rank() over (order by w.best_score desc) as rank
        from weekly w
        join public.profiles p on p.id = w.user_id
        where w.best_score > 0
    )
    select
        ranked.rank,
        ranked.username,
        ranked.best_score,
        ranked.id = auth.uid() as is_me
    from ranked
    order by ranked.best_score desc, ranked.username asc
    limit greatest(1, least(coalesce(p_limit, 50), 100));
$$;

revoke all on function public.get_weekly_leaderboard(integer) from public, anon;
grant execute on function public.get_weekly_leaderboard(integer) to authenticated;
