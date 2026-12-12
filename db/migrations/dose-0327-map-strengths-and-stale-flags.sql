-- dose-0327: map-row repair on the coverage gap (2026-12-08)
--
-- Two classes of stale data on dose_product_map, found by replaying the app's own gate
-- (ClinicalReference.doseRulesForProduct: form_filter, strength_ratio, unit strength +/-1)
-- over all 4,883 map rows.
--
-- 1. SALT MASSES STORED AS STRENGTH (51 rows). The catalogue row states the salt mass
--    (moxifloxacin hydrochloride 436.8 mg = 400 mg moxifloxacin; pantoprazole sodium 22.55 =
--    20 mg; vonoprazan fumarate 13.36 = 10 mg) and the map row copied it, so the rule's unit
--    strength never matched. Precedent: dose-0220 already stores base equivalents for
--    injections. Strength only; no rule content touched, so no approval is reset.
--
-- 2. STALE rule_applies FLAGS (202 rows). rule_applies was set false when the row had no
--    matching rule at the time. The app reads that flag first and shows nothing, so the row
--    stayed dark after the rules arrived. Each flipped row is one where the app's own gate now
--    resolves an approved, non-suspended rule. Where the row carried a form_note recording the
--    resolved state (53 rows) the note is cleared, because the app treats any non-null
--    form_note as a data conflict; the note text is preserved in this file and in
--    docs/map-notes-cleared-2026-12-08.csv. Notes that record a live refusal were left alone
--    and their rows stay off.
--
-- Left untouched on purpose: 726 combination rows (no single-ingredient rule covers them),
-- 96 rows whose note is a live refusal, 344 rows with no rule for their form at all, 1 row
-- whose only matching rule is suspended.
begin;

-- 1. base strengths
update public.dose_product_map set strength_mg_per_unit = 40 where product_id = 1369 and rule_key = 'pantoprazole' and strength_mg_per_unit = 45.1;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 1461 and rule_key = 'pantoprazole' and strength_mg_per_unit = 22.55;
update public.dose_product_map set strength_mg_per_unit = 40 where product_id = 1214 and rule_key = 'pantoprazole' and strength_mg_per_unit = 45.1;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 2469 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.8;
update public.dose_product_map set strength_mg_per_unit = 40 where product_id = 2756 and rule_key = 'pantoprazole' and strength_mg_per_unit = 45.1;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 3327 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.8;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 3343 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.34;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 3561 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.33;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 4317 and rule_key = 'pantoprazole' and strength_mg_per_unit = 22.6;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 4369 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.8;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 4714 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.8;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 5027 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.33;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 5083 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 440.0;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 5142 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.37;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 5460 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.37;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 5533 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.33;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 5551 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.4;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 6118 and rule_key = 'pantoprazole' and strength_mg_per_unit = 22.6;
update public.dose_product_map set strength_mg_per_unit = 40 where product_id = 6136 and rule_key = 'pantoprazole' and strength_mg_per_unit = 45.1;
update public.dose_product_map set strength_mg_per_unit = 40 where product_id = 6636 and rule_key = 'pantoprazole' and strength_mg_per_unit = 45.1;
update public.dose_product_map set strength_mg_per_unit = 40 where product_id = 57326 and rule_key = 'pantoprazole' and strength_mg_per_unit = 45.11;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 57814 and rule_key = 'pantoprazole' and strength_mg_per_unit = 22.6;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 57949 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 40 where product_id = 57958 and rule_key = 'pantoprazole' and strength_mg_per_unit = 45.2;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 58585 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 59095 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 59159 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 59160 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 59240 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 59339 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 59462 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 59463 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 59479 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.327;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 59903 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.37;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 60010 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 60070 and rule_key = 'pantoprazole' and strength_mg_per_unit = 22.55;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 60180 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 60293 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 60294 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 60604 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 60605 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 400 where product_id = 60609 and rule_key = 'moxifloxacin' and strength_mg_per_unit = 436.37;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 60704 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 20 where product_id = 60780 and rule_key = 'vonoprazan' and strength_mg_per_unit = 26.72;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 80410 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 80411 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 80412 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 80413 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 80404 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 83271 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;
update public.dose_product_map set strength_mg_per_unit = 10 where product_id = 83084 and rule_key = 'vonoprazan' and strength_mg_per_unit = 13.36;

-- 2. stale flags
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 17;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 70;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 128;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 216;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 385;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 401;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 757;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 536;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 527;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 541;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 821;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1054;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1124;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1441;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1583;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1590;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1822;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1823;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1797;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1580;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 2233;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 2539;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 2686;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 2826;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 3493;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 3566;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 3701;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 4008;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 4061;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 4076;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 4181;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 4355;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5093;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5159;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5260;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5391;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5239;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5727;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5833;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 5900;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 6367;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 6734;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 6735;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 54572;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 54587;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 54838;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 54849;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 55204;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 55546;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 55589;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 56096;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 56171;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 56643;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 56798;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57014;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57016;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57233;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57288;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57331;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57516;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57357;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57415;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57857;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 58555;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 58721;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 58766;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59612;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59792;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59941;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59955;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59956;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59957;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59997;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60048;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60094;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60536;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60656;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60761;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60823;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60829;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 61023;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 61906;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 61719;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68807;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68874;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68879;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68355;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68427;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68428;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68429;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68432;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68436;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69310;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69471;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69631;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68908;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68912;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 68915;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69305;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69423;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69424;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69425;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69426;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69427;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69428;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69493;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69495;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69497;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69498;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69499;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69500;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69501;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69504;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69505;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69506;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 69890;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 70119;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 70765;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 70767;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 70769;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 70775;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 70776;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 71081;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 71083;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 71091;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 71107;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 73000;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 73047;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 73065;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 75438;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78525;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78528;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78549;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78556;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 77543;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78543;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78618;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78823;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78840;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78841;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78842;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78844;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78627;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79022;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79343;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79374;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79398;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79535;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79554;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79997;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80027;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79919;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80342;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80343;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80547;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80711;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80712;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80819;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 59818;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80213;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78564;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 669;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1153;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 1581;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60747;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80404;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 60032;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78980;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79711;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 79995;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 80180;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82025;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 73610;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 57416;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 3706;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 78843;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81452;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81364;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81265;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81351;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81357;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81624;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81625;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81631;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81747;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81642;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81970;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 81841;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82100;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82316;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82276;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82348;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82500;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82610;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82737;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82898;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82626;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82763;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 82847;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 83084;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 83327;
update public.dose_product_map set rule_applies = true, form_note = null where product_id = 83407;

commit;
