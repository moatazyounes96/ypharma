
create or replace function public.check_interactions(ids bigint[])
returns table(a_id bigint, b_id bigint, a_name text, b_name text, level text)
language sql security definer set search_path = public stable as $fn$
  select p.a_id, p.b_id, da.name, db.name, p.level
  from public.interaction_pairs p
  join public.interaction_drugs da on da.ddinter_id = p.a_id
  join public.interaction_drugs db on db.ddinter_id = p.b_id
  where p.a_id = any(ids) and p.b_id = any(ids)
  order by case p.level when 'Major' then 1 when 'Moderate' then 2 when 'Minor' then 3 else 4 end
$fn$;
revoke all on function public.check_interactions(bigint[]) from public;
grant execute on function public.check_interactions(bigint[]) to anon, authenticated;

alter table public.packages add column if not exists ingredient_ids bigint[];
update public.packages p
set ingredient_ids = m.ids
from (select category, row_no, array_agg(ddinter_id order by ddinter_id) ids
      from public.package_interaction_map group by 1,2) m
where p.category = m.category and p.row_no = m.row_no;
