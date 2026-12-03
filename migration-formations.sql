-- Paiement et déblocage serveur des formations dans Kouamépay.
-- À exécuter dans le SQL Editor Supabase avant de déployer les fonctions Edge mises à jour.

create table if not exists public.sebpay_training_catalog (
  id text primary key,
  title text not null,
  amount numeric(14,2) not null default 0 check (amount >= 0),
  currency text not null default 'XOF' check (currency ~ '^[A-Z]{3}$'),
  enabled boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

insert into public.sebpay_training_catalog (id, title, amount, currency, enabled)
values ('android_programming', 'Programmation Android', 0, 'XOF', true)
on conflict (id) do nothing;

create table if not exists public.sebpay_training_access (
  user_id uuid not null references auth.users(id) on delete cascade,
  training_id text not null references public.sebpay_training_catalog(id) on delete cascade,
  paid boolean not null default false,
  paid_at timestamptz,
  transaction_reference text,
  updated_at timestamptz not null default now(),
  primary key (user_id, training_id)
);

-- Champ de compatibilité demandé pour le cours Programmation Android.
-- La table d'accès ci-dessus reste la source extensible pour les autres formations.
alter table public.sebpay_users
  add column if not exists formation_paid boolean not null default false;

alter table public.sebpay_training_catalog enable row level security;
alter table public.sebpay_training_access enable row level security;

-- Les tables restent accessibles uniquement aux fonctions Edge utilisant la service role.
-- Aucun accès direct depuis les applications Android.

alter table public.sebpay_transactions
  add column if not exists purpose text,
  add column if not exists training_id text;

create index if not exists sebpay_transactions_training_idx
  on public.sebpay_transactions (purpose, training_id, created_by, created_at desc);

create index if not exists sebpay_training_access_user_idx
  on public.sebpay_training_access (user_id, paid);

-- Blocage d'un compte par l'administrateur (l'utilisateur ne peut plus utiliser Kouamépay).
alter table public.sebpay_users
  add column if not exists blocked boolean not null default false;
