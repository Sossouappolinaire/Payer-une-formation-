-- Captures d'écran des cours, ajoutées par l'administrateur depuis l'app (avec un titre).
-- À exécuter une fois dans Supabase (SQL Editor). Suppose que sebpay_photo_is_admin() existe
-- (créée par migration-photos-inscription.sql).

create table if not exists public.formation_captures (
  id bigint generated always as identity primary key,
  section text not null check (length(section) between 1 and 200),
  titre text not null default '' check (length(titre) <= 200),
  photo text not null check (length(photo) between 100 and 1500000),
  created_at timestamptz not null default now()
);
create index if not exists formation_captures_section_idx on public.formation_captures (section, created_at);
alter table public.formation_captures enable row level security;

-- Tout utilisateur connecté peut voir les captures.
create policy captures_lecture on public.formation_captures for select to authenticated
  using (true);

-- Seul l'administrateur peut ajouter ou retirer.
create policy captures_ajout_admin on public.formation_captures for insert to authenticated
  with check ((select public.sebpay_photo_is_admin()));
create policy captures_suppression_admin on public.formation_captures for delete to authenticated
  using ((select public.sebpay_photo_is_admin()));
