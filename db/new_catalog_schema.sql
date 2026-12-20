-- pharmadex-drugs: new catalog schema (lean build from the Drive SQLite) + compatibility views for the existing app queries
create extension if not exists pg_trgm;
create table public.products (
  seq integer primary key, id text not null, eg_id integer, record_type text not null, match_status text not null,
  strength_note text, data_origin text, category text not null,
  trade_name_en text, trade_name_ar text, standard text,
  strength_text_en text, strength_text_ar text, composition_text_en text, composition_text_ar text,
  dosage_form_en text, dosage_form_ar text, applicant_en text, applicant_ar text, manufacturer_en text, manufacturer_ar text,
  description_en text, description_ar text, registration_no text, registration_type text, marketing_type text,
  license_status text, pricing_status text,
  indications_en jsonb, indications_ar jsonb, contraindications_en jsonb, contraindications_ar jsonb,
  driving_machines_en jsonb, driving_machines_ar jsonb, claims_en jsonb, claims_ar jsonb,
  storage_condition_en text, storage_condition_ar text, shelf_life_months integer,
  atc_code text, atc_group_en text, atc_group_ar text, atc_text_en text, atc_text_ar text,
  active_ingredients_en text, active_ingredients_ar text, price_egp numeric, route_en text, route_ar text
);
create table public.product_ingredients (
  product_id integer references public.products(seq), position integer, ingredient_en text, ingredient_ar text,
  strength_value text, strength_unit text, per_amount text, origin text);
create table public.product_packs (
  product_id integer references public.products(seq), price_egp numeric, price_all jsonb,
  pack_description_en text, pack_description_ar text, price_date text);
create table public.meta (key text primary key, value text);
