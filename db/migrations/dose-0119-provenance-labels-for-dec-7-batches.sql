-- dose-0119: label the Dec 7 approval batches with the message that is actually their basis, and
-- correct the famotidine rules' citation, which pointed at a time when the user wrote nothing.
--
-- Every write sets review_status in the same statement, so no rule loses its approval and no
-- ingredient loses its approval row (the trap that cost dose-0116).
--
-- Bases, all from the record (the times main quoted as 13:26 and 13:57 are the same two messages as
-- 15:26:07 and 15:57:40 in the message record):
--   2026-12-07 15:26:07 EET "تمام اعتمد الجرعات"
--     wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA
--   2026-12-07 15:57:40 EET "اعتمدها"
--     wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E1M0EyNzEzNzZEQjNGQ0FGRDMA
--   2026-12-07 17:50:06 EET "شوف اللي ناقص في حساب الجرعات والتداخل"
--     wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDRTI3NUM5MTI0Q0ZEODAwOTkA
--   2026-12-08 05:58:06 EET "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح
--     وراجع مع نتايج drugs.com ولو مظبوط اعتمد"
--     wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA
--
-- Each label says in plain words that the basis is his instruction to decide and approve, not his
-- line-by-line review of the individual rule.

update public.dose_rule
   set reviewed_by = 'Moataz Younes (WhatsApp 2026-12-08 05:58:06 EET, "خد القرار المناسب للمصرين ومتربطش نفسك بقواعد مصدر او اتنين اعمل الاصح وراجع مع نتايج drugs.com ولو مظبوط اعتمد", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA; the basis is his instruction to decide and approve, not his line-by-line review of this rule. The earlier citation of 06:12:47 was wrong: he wrote nothing at that time.)',
       review_status = 'approved'
 where id in (334, 335);

update public.dose_rule
   set reviewed_by = 'Moataz Younes (WhatsApp 2026-12-07 15:26:07 EET, "تمام اعتمد الجرعات", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA; the basis is his instruction to approve the dose rules, not his line-by-line review of this rule)',
       review_status = 'approved'
 where reviewed_by = 'Moataz Younes'
   and reviewed_at::date = '2026-12-07'
   and reviewed_at < '2026-12-07 13:50:00+00';

update public.dose_rule
   set reviewed_by = 'Moataz Younes (WhatsApp 2026-12-07 15:57:40 EET, "اعتمدها", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E1M0EyNzEzNzZEQjNGQ0FGRDMA; the basis is his instruction to approve them, not his line-by-line review of this rule)',
       review_status = 'approved'
 where reviewed_by = 'Moataz Younes'
   and reviewed_at >= '2026-12-07 13:50:00+00'
   and reviewed_at < '2026-12-07 18:00:00+00';

update public.dose_rule
   set reviewed_by = 'Moataz Younes (WhatsApp 2026-12-07 17:50:06 EET, "شوف اللي ناقص في حساب الجرعات والتداخل", wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDRTI3NUM5MTI0Q0ZEODAwOTkA; written by the agent on his instruction to complete the missing dose work, not his line-by-line review of this rule)',
       review_status = 'approved'
 where id in (314, 315);

update public.dose_ingredient_approval a
   set note = a.note || ' Basis (2026-12-08 12:57 EET): his instruction to decide and approve the dose rules, not his line-by-line review of each rule.'
 where exists (select 1 from public.dose_rule r
                where r.ingredient_key = a.ingredient_key
                  and r.reviewed_by like '%not his line-by-line review%')
   and a.note not like '%not his line-by-line review%';

select reviewed_by like '%wamid%' as labelled, count(*) from public.dose_rule group by 1;
select count(*) as approval_rows from public.dose_ingredient_approval;
select id, review_status, left(reviewed_by, 60) from public.dose_rule where id in (208,217,270,314,315,316,319,334,335) order by id;
