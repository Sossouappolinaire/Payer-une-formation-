-- Les 4 cours « Web, Telegram et paiements » deviennent des formations payantes à part,
-- avec chacune son prix. À exécuter une fois dans le SQL Editor Supabase.
-- Le prix de départ est 0 : l'administrateur le fixe ensuite dans l'appli (Formation > cours).
-- Tant que le prix est 0, le cours affiche « Tarif bientôt disponible » et ne peut pas être payé.

insert into public.sebpay_training_catalog (id, title, amount, currency, enabled) values
  ('web_publish',     'Créer et publier un site web',          0, 'XOF', true),
  ('deploy_telegram', 'Déployer un site ou un bot Telegram',   0, 'XOF', true),
  ('payment_link',    'Créer un lien de paiement',             0, 'XOF', true),
  ('payment_api',     'Intégrer un paiement par API',          0, 'XOF', true)
on conflict (id) do nothing;
