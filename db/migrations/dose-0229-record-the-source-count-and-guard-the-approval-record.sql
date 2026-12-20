-- dose-0229: record how many documents an approval rested on, and refuse to leave the approval record blank.
--
-- Two things, both from the owner's 16:12 instruction.
--
-- 1. The count is a fact, not a gate. He retired the one-or-two-source rule himself at 05:58:06, so a gate
--    that refuses new single-source rules would put it back under a different name. But the schema should
--    be able to say whether a rule was approved on one document or three, so the number is recorded on the
--    rule at the moment of approval: source_docs_at_approval. It is written by the same BEFORE trigger that
--    decides approval, so it cannot drift from what was actually checked, and it is not maintained
--    afterwards: it records what the approval rested on, not what the rule carries today.
--
-- 2. No auto-writer. A trigger that fills in an approver would turn a person's decision into a side
--    effect, so the approval row is still written by hand. Instead there is a guard: a deferred constraint
--    trigger on dose_rule and on dose_ingredient_approval that fails the transaction if, at commit, any
--    ingredient has an approved rule and no approver on its approval row. That catches the loss at the
--    moment it happens instead of leaving a gate that passes over a blank record.
--
-- The document identity below is the same expression the approval gate has always used: an Egyptian
-- leaflet name, a catalogue row text, or a setid/url. Two rows that name the same document count once.
--
-- The backfill needs one UPDATE over dose_rule, which would otherwise trip dose_rule_edit_reset on every
-- approved rule - resetting status, bumping rules_version and deleting approval rows. The trigger is
-- disabled for exactly that statement and re-enabled in the same transaction, so there is no window where
-- it is off outside this migration. Nothing else about a rule changes: no status, no content, no version.
--
-- Negative tests still standing under the dose-0226 function: a rule whose sources are removed is refused
-- ("has no documented source"), and a rule with a disagreeing source is refused. Both were proved inside a
-- rolled-back transaction on rule 409, which came back approved, version 4, with two sources.

begin;

create or replace function public.dose_rule_source_docs(p_rule_id bigint)
returns int
language sql
stable
as $function$
  select count(distinct case
                  when lower(publisher) like 'egyptian leaflet%'
                    then 'eg:' || lower(btrim(regexp_replace(
                           regexp_replace(publisher, '^[Ee]gyptian leaflet\s*-\s*', ''),
                           '\s*\(catalogue row [0-9]+\)\s*$', '')))
                  when source_type = 'catalogue_row_dosage_text'
                    then 'text:' || lower(btrim(publisher))
                  else coalesce(nullif(btrim(setid), ''), nullif(btrim(url), ''))
                end)::int
    from public.dose_rule_source
   where rule_id = p_rule_id;
$function$;

alter table public.dose_rule add column if not exists source_docs_at_approval int;

create or replace function public.dose_rule_require_two_sources()
 returns trigger
 language plpgsql
as $function$
declare
  n_docs int;
  bad int;
  gated boolean;
begin
  if tg_op = 'INSERT' then
    gated := new.review_status = 'approved';
  else
    gated := new.review_status = 'approved' and old.review_status is distinct from 'approved';
  end if;

  if gated then
    n_docs := public.dose_rule_source_docs(new.id);
    select count(*) filter (where agrees is false) into bad
      from public.dose_rule_source where rule_id = new.id;
    if n_docs < 1 then
      raise exception 'rule % has no documented source; a rule cannot be approved without one that names its document', new.id;
    end if;
    if bad > 0 then
      raise exception 'rule % has a disagreeing source; it cannot be approved while conflicted', new.id;
    end if;
    new.source_docs_at_approval := n_docs;
  end if;

  if tg_op = 'INSERT' then
    return null;
  end if;
  return new;
end $function$;

alter table public.dose_rule disable trigger dose_rule_edit_reset;
update public.dose_rule r
   set source_docs_at_approval = public.dose_rule_source_docs(r.id)
 where r.review_status = 'approved';
alter table public.dose_rule enable trigger dose_rule_edit_reset;


create or replace function public.dose_check_approval_record()
returns void
language plpgsql
as $function$
declare
  bad text;
begin
  select string_agg(distinct r.ingredient_key, ', ' order by r.ingredient_key)
    into bad
    from public.dose_rule r
    left join public.dose_ingredient_approval a on a.ingredient_key = r.ingredient_key
   where r.review_status = 'approved'
     and (a.ingredient_key is null or btrim(coalesce(a.approved_by, '')) = '');
  if bad is not null then
    raise exception 'approval record missing for: %. Those ingredients have an approved rule and no approver on their approval row. Re-insert the row by hand with its provenance; nothing fills it in automatically.', bad;
  end if;
end $function$;

create or replace function public.dose_assert_approval_record()
returns trigger
language plpgsql
as $function$
begin
  perform public.dose_check_approval_record();
  return null;
end $function$;

drop trigger if exists dose_rule_approval_record_check on public.dose_rule;
create constraint trigger dose_rule_approval_record_check
  after insert or update on public.dose_rule
  deferrable initially deferred
  for each row execute function public.dose_assert_approval_record();

drop trigger if exists dose_ingredient_approval_row_check on public.dose_ingredient_approval;
create constraint trigger dose_ingredient_approval_row_check
  after delete on public.dose_ingredient_approval
  deferrable initially deferred
  for each row execute function public.dose_assert_approval_record();

commit;

select count(*) filter (where review_status = 'approved') as approved,
       count(*) filter (where review_status = 'approved' and source_docs_at_approval is null) as approved_without_count,
       min(source_docs_at_approval) as min_docs, max(source_docs_at_approval) as max_docs
  from public.dose_rule;
select source_docs_at_approval, count(*) from public.dose_rule where review_status = 'approved'
 group by 1 order by 1;
select public.dose_check_approval_record();
