-- dose-0117: repair of my own mistake in dose-0116.
--
-- In dose-0116 I rewrote reviewed_by without setting review_status in the same statement. A write to
-- reviewed_by flips an approved rule back to pending, exactly as a write to a clinical or source
-- column does. That took 41 approved rules down, including 384, 385, 386 and 387 which I had
-- approved today. Restoring them here.
--
-- The three rules that were already pending before dose-0116 (331, 332, 333, the ketoprofen
-- prolonged-release rules suspended on 2026-12-08) stay pending.
--
-- rules_version was incremented on the rules touched by dose-0116. It is the app's cache-busting
-- counter, so the effect is a refetch, not a clinical change.

update public.dose_rule
   set review_status = 'approved'
 where reviewed_by like '%wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FFNUI2N0Y2OTA2MURGNTcyQkYA%'
    or reviewed_by like '%wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FCM0IxNzhGNDM1NDc4N0EwOEYA%'
    or reviewed_by like '%wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA%';

update public.dose_rule set review_status = 'pending' where id in (331, 332, 333);

select review_status, count(*) from public.dose_rule group by 1;
select id, review_status from public.dose_rule where id in (184,270,330,331,332,333,384,385,386,387) order by id;
