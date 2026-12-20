-- Additive pharmadex-users profile contract for the talk API.
-- Requested professional role is not a verified credential.
begin;
create table if not exists public.profiles (
 id uuid primary key references auth.users(id) on delete cascade,
 first_name text not null default '',
 role text not null default 'patient' check (role in ('patient','pharmacist','doctor','dentist'))
);
create table if not exists public.professional_profiles (
 user_id uuid primary key references auth.users(id) on delete cascade,
 verification_status text not null default 'pending' check (verification_status in ('pending','approved','rejected'))
);
alter table public.profiles enable row level security;
alter table public.professional_profiles enable row level security;
revoke all on public.profiles,public.professional_profiles from anon,authenticated;
grant select on public.profiles,public.professional_profiles to authenticated;
create policy profiles_read_self on public.profiles for select to authenticated using (auth.uid()=id);
create policy professional_profiles_read_self on public.professional_profiles for select to authenticated using (auth.uid()=user_id);
create or replace function public.create_user_profile() returns trigger language plpgsql security definer set search_path='' as $$
begin
 insert into public.profiles(id,first_name,role) values(new.id,coalesce(nullif(new.raw_user_meta_data->>'name_en',''),nullif(new.raw_user_meta_data->>'name_ar',''),'User'),case when new.raw_user_meta_data->>'requested_role' in ('pharmacist','doctor','dentist') then new.raw_user_meta_data->>'requested_role' else 'patient' end) on conflict (id) do nothing;
 return new;
end; $$;
revoke all on function public.create_user_profile() from public,anon,authenticated;
create trigger create_user_profile after insert on auth.users for each row execute function public.create_user_profile();
insert into public.profiles(id,first_name,role)
select id,coalesce(nullif(raw_user_meta_data->>'name_en',''),nullif(raw_user_meta_data->>'name_ar',''),'User'),case when raw_user_meta_data->>'requested_role' in ('pharmacist','doctor','dentist') then raw_user_meta_data->>'requested_role' else 'patient' end from auth.users on conflict (id) do nothing;
commit;
