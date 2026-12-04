-- DÉJÀ APPLIQUÉ sur la base « accords-flat » (conservé ici pour mémoire / pour une autre base).
-- Photo de profil envoyée UNE fois pour la validation de l'inscription, puis supprimée automatiquement.

create table if not exists public.sebpay_signup_photos (
  user_id uuid primary key references auth.users(id) on delete cascade,
  photo text not null check (length(photo) between 100 and 250000),
  created_at timestamptz not null default now()
);
alter table public.sebpay_signup_photos enable row level security;

create or replace function public.sebpay_photo_is_admin() returns boolean
language sql stable security definer set search_path = '' as $$
  select exists (select 1 from public.sebpay_users u where u.user_id = auth.uid() and u.role = 'admin');
$$;
revoke all on function public.sebpay_photo_is_admin() from public, anon;
grant execute on function public.sebpay_photo_is_admin() to authenticated;

create or replace function public.sebpay_photo_is_pending() returns boolean
language sql stable security definer set search_path = '' as $$
  select exists (select 1 from public.sebpay_users u where u.user_id = auth.uid() and u.approved = false);
$$;
revoke all on function public.sebpay_photo_is_pending() from public, anon;
grant execute on function public.sebpay_photo_is_pending() to authenticated;

create policy photo_envoi_en_attente on public.sebpay_signup_photos for insert to authenticated
  with check (user_id = (select auth.uid()) and (select public.sebpay_photo_is_pending()));
create policy photo_remplacement_en_attente on public.sebpay_signup_photos for update to authenticated
  using (user_id = (select auth.uid()) and (select public.sebpay_photo_is_pending()))
  with check (user_id = (select auth.uid()) and (select public.sebpay_photo_is_pending()));
create policy photo_lecture_admin on public.sebpay_signup_photos for select to authenticated
  using ((select public.sebpay_photo_is_admin()));
create policy photo_lecture_propre on public.sebpay_signup_photos for select to authenticated
  using (user_id = (select auth.uid()));
create policy photo_suppression_admin on public.sebpay_signup_photos for delete to authenticated
  using ((select public.sebpay_photo_is_admin()));

-- Suppression automatique : inscription validée OU refusée (ligne sebpay_users supprimée).
create or replace function public.sebpay_photo_purger() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  if tg_op = 'DELETE' then
    delete from public.sebpay_signup_photos where user_id = old.user_id;
    return old;
  end if;
  if new.approved is true then
    delete from public.sebpay_signup_photos where user_id = new.user_id;
  end if;
  return new;
end;
$$;
revoke all on function public.sebpay_photo_purger() from public, anon, authenticated;

create trigger sebpay_photo_purge_maj after update of approved on public.sebpay_users
  for each row when (new.approved is true) execute function public.sebpay_photo_purger();
create trigger sebpay_photo_purge_suppr after delete on public.sebpay_users
  for each row execute function public.sebpay_photo_purger();
