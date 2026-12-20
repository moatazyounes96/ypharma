-- dose-0335: withhold the dose on the seven extended-release levetiracetam products at 500 and 1000 mg.
--
-- dose-0334 wrote the immediate-release twice-daily regimen at 250, 500 and 1000 mg. The extended-release tablets carry the
-- same mg strengths but are dosed once daily, so api.product_dose, which has no form filter, would hand them the
-- twice-daily words. Kepilepsy XR, Kepradil XR and Liptitam Xr at 500 mg, Kepilepsy XR and Kepradil XR at 1000 mg, and the
-- Kepradil XR 1000/1500 entry: seven products. They keep their profile and now say why they show no dose, rather than
-- showing the wrong one.
--
-- The 750 mg XR products are untouched: rule 395 already sits at 750 mg and describes a once-daily regimen.
-- Idempotent: keyed by product_id.
begin;
update clinical.product_dose_profile d
set dose_withheld = true,
    dose_withheld_reason = 'Extended-release levetiracetam: dosed once daily. The approved rules at this strength describe the immediate-release twice-daily regimen, so no card is shown.'
where d.rule_key = 'levetiracetam'
  and d.product_id in (
    'ddd9bd37-6c78-464f-a620-f03eaefbb25e', -- Kepilepsy XR 500
    '53954582-92b7-457a-a284-d4d34745584b', -- Kepradil XR 500
    'e3d5b20b-5322-479c-afc2-5eb09090a84c', -- Liptitam Xr 500
    '38b35377-b6e5-4c72-aaa1-a0abec8e0a07', -- Tiratam XR 500
    'b012e575-ab8d-46b0-bef1-8a09875bc563', -- Kepilepsy XR 1000
    'b77b93ca-a741-438f-8923-9bc14307b3eb', -- Kepradil XR 1000
    '6651865e-2104-4572-b6b5-2ab73dc0b0c7'  -- Kepradil XR 1000 + 1500
  );
select count(*) as withheld from clinical.product_dose_profile
where rule_key='levetiracetam' and dose_withheld;
commit;
