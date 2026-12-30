-- Qualify table columns in record_validated_score: OUT parameters use the
-- same names (best_score, games_played) and would otherwise be ambiguous.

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
    v_score numeric := round(coalesce(p_score, -1), 2);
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

    v_new_best := v_score > v_old_best;

    update public.profiles p
    set
        best_score = greatest(p.best_score, v_score),
        games_played = p.games_played + 1,
        updated_at = case when v_new_best then now() else p.updated_at end
    where p.id = p_user_id;

    if v_new_best then
        insert into public.scores (user_id, score) values (p_user_id, v_score);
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

revoke all on function public.record_validated_score(uuid, numeric) from public, anon, authenticated;
grant execute on function public.record_validated_score(uuid, numeric) to service_role;
