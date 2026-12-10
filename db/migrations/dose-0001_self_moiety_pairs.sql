-- 0001: reject the nine self-moiety pairs (same active moiety under two salt or ester spellings) so they can never render as an interaction. Idempotent.

update public.interaction_pair
   set status = 'rejected_self_moiety',
       status_reason = 'Same active moiety under two salt or ester spellings; excluded from every read.'
 where id in (871, 1275, 1476, 1477, 2064, 2202, 2231, 2387, 2463)
   and status is distinct from 'rejected_self_moiety';

-- Row 871 in words: Clopidogrel + Clopidogrel bisulfate.
-- 1275 Estradiol + Estradiol valerate; 1476 Fluticasone + Fluticasone furoate;
-- 1477 Fluticasone furoate + Fluticasone propionate; 2064 Mometasone + Mometasone furoate;
-- 2202 Paliperidone + Paliperidone palmitate; 2231 Perindopril + Perindopril erbumine;
-- 2387 Rizatriptan + Rizatriptan benzoate; 2463 Triamcinolone + Triamcinolone acetonide.

-- Verification (run after, expect 9 rows and no row left with status 'ok'):
--   select id, ingredient_a, ingredient_b, status from public.interaction_pair
--    where id in (871,1275,1476,1477,2064,2202,2231,2387,2463) order by id;
