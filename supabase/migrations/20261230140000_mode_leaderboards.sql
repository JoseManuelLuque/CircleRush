-- Per-mode best scores and leaderboards.

create table if not exists public.profile_mode_bests (
    user_id uuid not null references public.profiles(id) on delete cascade,
    mode text not null check (mode in ('normal', 'no_guide', 'speed')),
    best_score numeric(5,2) not null default 0 check (best_score >= 0 and best_score <= 100),
    updated_at timestamptz not null default now(),
    primary key (user_id, mode)
);

alter table public.profile_mode_bests enable row level security;
revoke all on table public.profile_mode_bests from anon, authenticated;

-- Backfill from recorded scores and from each profile's global best.
insert into public.profile_mode_bests (user_id, mode, best_score, updated_at)
select s.user_id, s.mode, max(s.score), max(s.created_at)
from public.scores s
group by s.user_id, s.mode
on conflict (user_id, mode) do update
set
    best_score = greatest(public.profile_mode_bests.best_score, excluded.best_score),
    updated_at = greatest(public.profile_mode_bests.updated_at, excluded.updated_at);

insert into public.profile_mode_bests (user_id, mode, best_score, updated_at)
select p.id, 'normal', p.best_score, p.updated_at
from public.profiles p
where p.best_score > 0
on conflict (user_id, mode) do update
set
    best_score = greatest(public.profile_mode_bests.best_score, excluded.best_score),
    updated_at = greatest(public.profile_mode_bests.updated_at, excluded.updated_at);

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

    insert into public.profile_mode_bests (user_id, mode, best_score, updated_at)
    values (p_user_id, v_mode, v_score, now())
    on conflict (user_id, mode) do update
    set
        best_score = greatest(public.profile_mode_bests.best_score, excluded.best_score),
        updated_at = case
            when excluded.best_score > public.profile_mode_bests.best_score then now()
            else public.profile_mode_bests.updated_at
        end;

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

drop function if exists public.get_global_leaderboard(integer);
drop function if exists public.get_weekly_leaderboard(integer);
drop function if exists public.get_friends_leaderboard();

create or replace function public.get_global_leaderboard(
    p_mode text default 'normal',
    p_limit integer default 50
)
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
    with ranked as (
        select
            p.id,
            p.username,
            pmb.best_score,
            pmb.updated_at,
            rank() over (order by pmb.best_score desc) as rank
        from public.profile_mode_bests pmb
        join public.profiles p on p.id = pmb.user_id
        where pmb.mode = case when p_mode in ('normal', 'no_guide', 'speed') then p_mode else 'normal' end
          and pmb.best_score > 0
    )
    select
        ranked.rank,
        ranked.username,
        ranked.best_score,
        ranked.id = auth.uid() as is_me
    from ranked
    order by ranked.best_score desc, ranked.updated_at asc
    limit greatest(1, least(coalesce(p_limit, 50), 100));
$$;

create or replace function public.get_weekly_leaderboard(
    p_mode text default 'normal',
    p_limit integer default 50
)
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
          and s.mode = case when p_mode in ('normal', 'no_guide', 'speed') then p_mode else 'normal' end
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

create or replace function public.get_friends_leaderboard(
    p_mode text default 'normal'
)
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
    with selected_mode as (
        select case when p_mode in ('normal', 'no_guide', 'speed') then p_mode else 'normal' end as mode
    ),
    participants as (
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
            coalesce(pmb.best_score, 0) as best_score,
            p.updated_at,
            rank() over (order by coalesce(pmb.best_score, 0) desc) as rank
        from participants pt
        join public.profiles p on p.id = pt.player_id
        left join public.profile_mode_bests pmb
            on pmb.user_id = p.id
           and pmb.mode = (select mode from selected_mode)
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

create or replace function public.get_my_mode_rankings()
returns table (
    mode text,
    best_score numeric,
    global_rank bigint,
    weekly_best numeric,
    weekly_rank bigint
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

    return query
    with modes(mode) as (
        values ('normal'), ('no_guide'), ('speed')
    ),
    gb as (
        select pmb.mode, pmb.best_score
        from public.profile_mode_bests pmb
        where pmb.user_id = v_uid
    ),
    weekly as (
        select s.mode, max(s.score) as weekly_best
        from public.scores s
        where s.user_id = v_uid
          and s.created_at >= date_trunc('week', now())
        group by s.mode
    )
    select
        m.mode,
        coalesce(gb.best_score, 0) as best_score,
        case
            when coalesce(gb.best_score, 0) > 0 then (
                select count(*)::bigint + 1
                from public.profile_mode_bests other
                where other.mode = m.mode
                  and other.best_score > gb.best_score
            )
            else null
        end as global_rank,
        coalesce(w.weekly_best, 0) as weekly_best,
        case
            when coalesce(w.weekly_best, 0) > 0 then (
                select count(*)::bigint + 1
                from (
                    select s2.user_id, max(s2.score) as wb
                    from public.scores s2
                    where s2.mode = m.mode
                      and s2.created_at >= date_trunc('week', now())
                    group by s2.user_id
                ) other_week
                where other_week.wb > w.weekly_best
            )
            else null
        end as weekly_rank
    from modes m
    left join gb on gb.mode = m.mode
    left join weekly w on w.mode = m.mode;
end;
$$;

revoke all on function public.get_global_leaderboard(text, integer) from public, anon;
revoke all on function public.get_weekly_leaderboard(text, integer) from public, anon;
revoke all on function public.get_friends_leaderboard(text) from public, anon;
revoke all on function public.get_my_mode_rankings() from public, anon;

grant execute on function public.get_global_leaderboard(text, integer) to authenticated;
grant execute on function public.get_weekly_leaderboard(text, integer) to authenticated;
grant execute on function public.get_friends_leaderboard(text) to authenticated;
grant execute on function public.get_my_mode_rankings() to authenticated;
