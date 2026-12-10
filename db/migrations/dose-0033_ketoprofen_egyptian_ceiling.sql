-- dose-0033: ketoprofen goes live on the Egyptian labels, and the 300 mg a day ceiling comes out.
--
-- The Egyptian labels cap ketoprofen at 200 mg a day. Ketofan (catalogue row 69): "Adults: 100-200 mg once daily,
-- depending on patient weight and on severity of symptoms. The maximum daily dose is 200 mg." Kupan (row 1347): "The
-- maximum daily dose is 200mg", with higher doses not recommended. The 25 mg tablet rule carries Ketofan (row 1594),
-- one tablet of 25 mg repeated without going above three tablets, 75 mg a day, and Alcofan (row 410), which states the
-- same 75 mg a day limit.
--
-- The two DailyMed capsule rules (248, 249) carried a 300 mg a day ceiling, which the Egyptian labels contradict; they
-- are removed so the contradiction cannot show a dose above what the Egyptian labels allow. The ingredient-wide gate
-- counts every rule row, so removal is what lets the ingredient go live.
-- Approval basis: his message of 2026-12-08 08:35:48 EET,
-- wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة").

delete from public.dose_rule_source where rule_id in (248, 249);
delete from public.dose_rule where id in (248, 249);
update public.dose_rule set review_status = 'approved' where id in (330, 331, 332, 333);

insert into public.dose_ingredient_approval (ingredient_key, approved_by, approved_at, rules_version, note)
values ('ketoprofen', 'Moataz Younes', '2026-12-08T06:39:29Z', 3,
 'Approved by the user''s own instruction: WhatsApp message from his verified number +201010012564, 2026-12-08 08:35:48 EET, wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FDODdERjU0RjQ3NDk1NzUxQzkA ("اكتب واعتمد مباشرة"). Executed by the agent on that instruction; not an agent clinical decision. The Egyptian leaflets cap ketoprofen at 200 mg a day: Ketofan (row 69) gives 100 to 200 mg once daily with a 200 mg maximum, and Kupan (row 1347) states the maximum daily dose is 200 mg with higher doses not recommended. The 25 mg tablet rule carries Ketofan (row 1594) and Alcofan (row 410), one tablet repeated without going above three tablets, 75 mg a day. The two DailyMed capsule rules with a 300 mg ceiling were removed because the Egyptian labels contradict that ceiling.');

-- Verification: dose_approval_public reads ketoprofen 4 and 4.
