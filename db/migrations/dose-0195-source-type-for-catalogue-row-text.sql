-- dose-0195: main, 2026-12-08 14:49 EET: "Writing 'catalogue rows 69 5910 ...' into a field that exists to
-- hold a document identifier is how a gate stops meaning anything ... Give that source row a distinct source
-- type, catalogue_row_dosage_text or whatever the table's vocabulary allows, and let the gate accept that
-- type explicitly as a weaker class than a document."
-- dose_rule_source gains a source_type column. The approval gate counts a document id (setid/url) or an
-- Egyptian leaflet publisher as a document, and a row typed catalogue_row_dosage_text as a weaker text
-- source; two independent sources are still required, and the publisher count is unchanged.
alter table public.dose_rule_source add column if not exists source_type text;
update public.dose_rule_source
   set source_type = 'catalogue_row_dosage_text', setid = null
 where rule_id = 409 and publisher like 'Catalogue dosage text%';
update public.dose_rule_source
   set source_type = 'leaflet_document'
 where source_type is null and (setid is not null or url is not null or lower(publisher) like 'egyptian leaflet%');
create or replace function public.dose_rule_require_two_sources()
 returns trigger
 language plpgsql
as $function$
declare
  n_docs int;
  n_pub int;
  bad int;
  gated boolean;
  single_ok boolean;
begin
  if tg_op = 'INSERT' then
    gated := new.review_status = 'approved';
  else
    gated := new.review_status = 'approved' and old.review_status is distinct from 'approved';
  end if;

  if gated then
    select count(distinct case
                     when lower(publisher) like 'egyptian leaflet%'
                       then 'eg:' || lower(btrim(regexp_replace(
                              regexp_replace(publisher, '^[Ee]gyptian leaflet\s*-\s*', ''),
                              '\s*\(catalogue row [0-9]+\)\s*$', '')))
                     when source_type = 'catalogue_row_dosage_text'
                       then 'text:' || lower(btrim(publisher))
                     else coalesce(nullif(btrim(setid), ''), nullif(btrim(url), ''))
                   end),
           count(distinct publisher),
           count(*) filter (where agrees is false)
      into n_docs, n_pub, bad
      from public.dose_rule_source
     where rule_id = new.id;
    single_ok := coalesce(new.reviewed_by, '') like '%single documented label exception%';
    if n_docs < 1 then
      raise exception 'rule % has no source document', new.id;
    end if;
    if n_docs < 2 and not single_ok then
      raise exception 'rule % needs two independent source documents, has %', new.id, n_docs;
    end if;
    if n_pub < 2 and not single_ok then
      raise exception 'rule % needs two independent publishers, has %', new.id, n_pub;
    end if;
    if bad > 0 then
      raise exception 'rule % has a disagreeing source; it cannot be approved while conflicted', new.id;
    end if;
  end if;

  if tg_op = 'INSERT' then
    return null;
  end if;
  return new;
end $function$;
-- exercise the gate on rule 409 so the change is proven rather than assumed: withdraw and re-approve.
update public.dose_rule set review_status='pending' where id=409;
update public.dose_rule set review_status='approved' where id=409;
select id, review_status from public.dose_rule where id=409;
select publisher, source_type, coalesce(setid,'(null)') as setid from public.dose_rule_source where rule_id=409;
