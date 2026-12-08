-- 0006: the two-source gate counts source documents, not publisher strings.
--
-- 0003's companion, NOT APPLIED. dose_rule_require_two_sources counted distinct
-- publisher text, so one label recorded under two spellings satisfied it: the same
-- US DailyMed label appears as both "DailyMed (FDA label)" and "U.S. FDA / DailyMed".
-- That is one document and two sources by the current test.
--
-- This version counts distinct source documents, keyed on the identifier each source
-- already carries: dose_rule_source.setid holds catalogue:<row> for Egyptian leaflets,
-- emc:<product id> for UK SmPCs and the DailyMed set id for US labels, with the url as
-- the fallback. A source carrying neither identifier cannot count toward the two, and
-- the publisher test is kept on top of it.
--
-- What it does not do: it gates approvals that happen after it is installed. It does not
-- unapprove anything already approved, and it does not fire on an INSERT that arrives
-- with review_status = 'approved' (the trigger it replaces is BEFORE UPDATE only).
--
-- Idempotent: create or replace of the existing function body. The trigger on
-- public.dose_rule keeps pointing at it.

create or replace function public.dose_rule_require_two_sources()
returns trigger
language plpgsql
as $$
declare
  n_docs int;
  n_pub int;
  bad int;
begin
  if new.review_status = 'approved' and (old.review_status is distinct from 'approved') then
    select count(distinct coalesce(nullif(btrim(setid), ''), nullif(btrim(url), ''))),
           count(distinct publisher),
           count(*) filter (where agrees is false)
      into n_docs, n_pub, bad
      from public.dose_rule_source
     where rule_id = new.id;
    if n_docs < 2 then
      raise exception 'rule % needs two independent source documents, has %', new.id, n_docs;
    end if;
    if n_pub < 2 then
      raise exception 'rule % needs two independent publishers, has %', new.id, n_pub;
    end if;
    if bad > 0 then
      raise exception 'rule % has a disagreeing source; it cannot be approved while conflicted', new.id;
    end if;
  end if;
  return new;
end $$;

-- Verification (run after installing; expect the two-document message on a rule whose
-- only two sources are the two DailyMed publisher spellings of one set id):
--   select id, review_status from public.dose_rule where id = <a rule with two sources of one setid>;
--   update public.dose_rule set review_status = 'pending' where id = <that rule>;
--   update public.dose_rule set review_status = 'approved' where id = <that rule>;
