-- pharmadex: drug-drug interaction tables (DDInter 2.0, CC BY-NC-SA 4.0)
create table if not exists public.interaction_drugs (
  ddinter_id bigint primary key,
  name text not null,
  source text not null default 'DDInter 2.0',
  source_version text not null default '2.0',
  license text not null default 'CC BY-NC-SA 4.0',
  attribution text not null default 'DDInter 2.0 (https://ddinter2.scbdd.com)'
);
create table if not exists public.interaction_pairs (
  a_id bigint not null references public.interaction_drugs(ddinter_id),
  b_id bigint not null references public.interaction_drugs(ddinter_id),
  level text not null,
  source text not null default 'DDInter 2.0',
  source_version text not null default '2.0',
  primary key (a_id,b_id),
  constraint interaction_pairs_ordered check (a_id < b_id)
);
create index if not exists interaction_pairs_b_idx on public.interaction_pairs (b_id);
create table if not exists public.interaction_aliases (
  source_name text primary key,
  ddinter_id bigint references public.interaction_drugs(ddinter_id),
  confidence text not null check (confidence in ('exact','auto_fuzzy','needs_review','unmapped')),
  reviewed boolean not null default false,
  updated_at timestamptz not null default now()
);
create table if not exists public.package_interaction_map (
  category text not null,
  row_no integer not null,
  ddinter_id bigint not null references public.interaction_drugs(ddinter_id),
  match_type text not null default 'exact',
  primary key (category,row_no,ddinter_id)
);
alter table public.interaction_drugs enable row level security;
alter table public.interaction_pairs enable row level security;
alter table public.interaction_aliases enable row level security;
alter table public.package_interaction_map enable row level security;
revoke all on public.interaction_drugs, public.interaction_pairs, public.interaction_aliases, public.package_interaction_map from anon, authenticated;
