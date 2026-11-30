create or replace view public.package_details with (security_invoker=false) as
select s.product_id as row_no,
 (select txt from public.leaflet_text where id=s.dosage_en) as dosage_en, (select txt from public.leaflet_text where id=s.dosage_ar) as dosage_ar,
 (select txt from public.leaflet_text where id=s.warnings_en) as warnings_en, (select txt from public.leaflet_text where id=s.warnings_ar) as warnings_ar,
 (select txt from public.leaflet_text where id=s.adverse_effects_en) as adverse_effects_en, (select txt from public.leaflet_text where id=s.adverse_effects_ar) as adverse_effects_ar,
 (select txt from public.leaflet_text where id=s.interactions_en) as interactions_en, (select txt from public.leaflet_text where id=s.interactions_ar) as interactions_ar,
 (select txt from public.leaflet_text where id=s.pregnancy_lactation_en) as pregnancy_lactation_en, (select txt from public.leaflet_text where id=s.pregnancy_lactation_ar) as pregnancy_lactation_ar,
 (select txt from public.leaflet_text where id=s.overdose_en) as overdose_en, (select txt from public.leaflet_text where id=s.overdose_ar) as overdose_ar,
 (select txt from public.leaflet_text where id=s.pharmacology_en) as pharmacology_en, (select txt from public.leaflet_text where id=s.pharmacology_ar) as pharmacology_ar
from public.product_sections s;
alter table public.leaflet_text enable row level security; alter table public.product_sections enable row level security;
revoke all on public.leaflet_text, public.product_sections from anon, authenticated;
revoke all on public.package_details from anon, authenticated;
grant select on public.package_details to anon, authenticated;
