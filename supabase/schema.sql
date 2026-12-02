-- The shared ranking. Paste the whole file into Supabase → SQL Editor → Run, once.
--
-- One row per phone: its nickname and its three numbers — the best one set, the best ten-set
-- total, and every pushup ever. The app never touches the table: it reads the leaderboard view and
-- writes through submit_scores, which only ever raises a number. The phone's own id (device_id) is
-- never readable; the board and the player pages use a second, public one (player_id), so nobody
-- can write over someone else's row by copying it off the board.

create table if not exists public.players (
  device_id   uuid        primary key,
  player_id   uuid        not null unique default gen_random_uuid(),
  nickname    text        not null check (char_length(nickname) between 1 and 12),
  best_set    int         not null default 0 check (best_set between 0 and 5000),
  best_set_at timestamptz,
  best_ten    int         not null default 0 check (best_ten between 0 and 50000),
  best_ten_at timestamptz,
  total       int         not null default 0 check (total >= 0),
  total_at    timestamptz,
  created_at  timestamptz not null default now()
);

-- No policies: with RLS on, the app's key can neither read nor write the table itself.
alter table public.players enable row level security;

-- The board, with each player's place on all three rankings: more first, and on a tie whoever got
-- there first. A view runs as its owner, so it reads the table past RLS; device_id is left out.
create or replace view public.leaderboard as
  select
    player_id, nickname,
    best_set, best_set_at, row_number() over (order by best_set desc, best_set_at asc nulls last) as rank_set,
    best_ten, best_ten_at, row_number() over (order by best_ten desc, best_ten_at asc nulls last) as rank_ten,
    total,    total_at,    row_number() over (order by total desc,    total_at asc nulls last)    as rank_total
  from public.players;

revoke all on public.leaderboard from anon, authenticated;
grant select on public.leaderboard to anon, authenticated;

-- Sends what the phone holds; each number is kept only if it is higher than what is stored, so
-- sending the same thing again changes nothing. Answers with the player's row of the board.
create or replace function public.submit_scores(
  p_device uuid, p_nickname text, p_best_set int, p_best_ten int, p_total int
)
returns setof public.leaderboard
language plpgsql
security definer
set search_path = public
as $$
declare
  pid uuid;
begin
  insert into public.players as p (device_id, nickname, best_set, best_set_at, best_ten, best_ten_at, total, total_at)
  values (
    p_device, left(trim(p_nickname), 12),
    greatest(p_best_set, 0), case when p_best_set > 0 then now() end,
    greatest(p_best_ten, 0), case when p_best_ten > 0 then now() end,
    greatest(p_total, 0),    case when p_total > 0 then now() end
  )
  on conflict (device_id) do update set
    nickname    = excluded.nickname,
    best_set    = greatest(p.best_set, excluded.best_set),
    best_set_at = case when excluded.best_set > p.best_set then now() else p.best_set_at end,
    best_ten    = greatest(p.best_ten, excluded.best_ten),
    best_ten_at = case when excluded.best_ten > p.best_ten then now() else p.best_ten_at end,
    total       = greatest(p.total, excluded.total),
    total_at    = case when excluded.total > p.total then now() else p.total_at end
  returning p.player_id into pid;

  return query select * from public.leaderboard where player_id = pid;
end;
$$;

revoke all on function public.submit_scores(uuid, text, int, int, int) from public;
grant execute on function public.submit_scores(uuid, text, int, int, int) to anon, authenticated;
