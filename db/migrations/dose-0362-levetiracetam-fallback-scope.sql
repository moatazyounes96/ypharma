-- dose-0362: close the second leak found by measuring dose-0361's effect.
--
-- Rules 250 (oral liquid) and 251 (oral solid) are the levetiracetam general adult immediate-release rules: they carry
-- no unit strength, so the card function treats them as the fallback for any product with no anchored rule. Both are
-- scoped 'any'. Once rule 395 was withdrawn, the five extended-release 750 mg products fell through to rule 251 and were
-- shown "500 mg twice daily to start", which is an immediate-release regimen on an extended-release tablet and also
-- cannot be made from a 750 mg tablet at all. The same leak would have hit any extended-release product at a strength
-- with no anchored extended-release rule.
--
-- Expected end state after this: the eleven 750 mg products (five extended-release, six immediate-release) carry no card.
-- No leaflet states a 750-specific levetiracetam regimen, so nothing is written for that strength. Those eleven cardless
-- products are the chosen end state, not a defect.
begin;

update clinical.dose_rule
   set release_scope = 'immediate',
       reviewed_by = 'Moataz Younes (via main 2026-12-09 16:59 EET, applying his standing delegation اكتب واعتمد مباشرة of 2026-12-08 08:35:48 EET, message wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA); release-scope correction directed by Moataz Younes via main 2026-12-09 22:32 EET',
       reviewed_at = now(),
       updated_at = now()
 where rule_id in (250,251)
   and coalesce(release_scope,'any') <> 'immediate';

set constraints all immediate;
commit;

select rule_id, form_filter, release_scope, review_status from clinical.dose_rule where rule_id in (250,251) order by rule_id;
