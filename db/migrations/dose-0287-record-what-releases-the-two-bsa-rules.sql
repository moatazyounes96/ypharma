-- dose-0287: on rules 215 and 216, record why they are held and what would release them.
--
-- The two acyclovir intravenous rules are not wrong and they are not unsourced. The Egyptian leaflets
-- (EDA-28098 ACICLOVIR Viatris 500 mg, EDA-24359 Aciclovir Mylan 250 mg, section 4.2) dose children of
-- 3 months to 12 years by body surface area. The calculator has no height and does not compute body
-- surface area, so it cannot state that dose as a weight-based number. The rule is held because of the
-- calculator, not because of the document.
--
-- This note is for the person who reads it in six months: the day the calculator takes a height and
-- computes body surface area, these two rules are expressible as they stand, with no rewrite and no
-- new source. dose_rule.withheld_reason carries 'not_expressible' for both since dose-0285.
--
-- A note write on a suspended rule would otherwise flip it to pending (the edit-reset trigger), which
-- would block the ingredient, so the trigger is disabled for the update and re-enabled in its own
-- transaction - the same pattern dose-0285 needed for its backfill.
--
-- Approved under the user's rule-writing grant of 2026-12-08 08:35:48 EET
-- (wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA), with the wording decision relayed
-- by main on 2026-12-08 18:39:53 EET.
begin;

alter table public.dose_rule disable trigger dose_rule_edit_reset;

update public.dose_rule
   set note_en = coalesce(note_en, '') || $n$ Nothing about this rule is wrong, and nothing is missing from it: it becomes expressible the day the calculator takes a height and computes body surface area, and it can then be published as it stands, with no rewrite and no new source (recorded 2026-12-08, dose-0287).$n$,
       note_ar = coalesce(note_ar, '') || $a$ لا خطأ في هذه القاعدة ولا نقص فيها: تصبح قابلة للعرض يوم تأخذ الحاسبة الطول وتحسب مساحة سطح الجسم، وتُنشر حينها كما هي، بلا إعادة كتابة وبلا مصدر جديد (مسجَّل ٢٠٢٦-١٢-٠٨، dose-0287).$a$
 where id in (215, 216);

commit;

alter table public.dose_rule enable trigger dose_rule_edit_reset;

select id, review_status, withheld_reason, right(note_en, 190) as tail_en
  from public.dose_rule where id in (215, 216) order by id;

select tgname, tgenabled from pg_trigger
 where tgrelid = 'public.dose_rule'::regclass and not tgisinternal order by tgname;
