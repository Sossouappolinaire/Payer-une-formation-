package bj.sebpay.app;

/** Cours pratiques complémentaires sur le Web, Telegram et les paiements. */
final class CoursAvances {

    static final String[] TITRES = {
            "Déployer un site ou un bot Telegram",
            "Créer un lien de paiement",
            "Intégrer un paiement par API"
    };

    static final String[] ICONES = {"🤖", "🔗", "💳"};

    /** Identifiants des formations payantes (table sebpay_training_catalog). */
    static final String[] IDS = {"deploy_telegram", "payment_link", "payment_api"};

    static final String[] INTRODUCTIONS = {
            "Un site statique et un bot Telegram ne se déploient pas de la même façon : choisissez l'hébergement adapté au type de programme.",
            "Un lien de paiement ouvre la page sécurisée du prestataire. C'est une façon simple de commencer à accepter des paiements sans collecter les données de carte dans votre site.",
            "Une intégration par API relie votre application ou votre site à un prestataire de paiement. Le serveur crée le paiement et confirme le résultat de façon sécurisée."
    };

    /** Section : titre, explication, exemple facultatif. */
    static final String[][][] SECTIONS = {
            {
                    {"1. Distinguer site et bot",
                            "Un site vitrine composé de fichiers HTML, CSS et JavaScript peut être publié sur un hébergement statique. Un bot Telegram doit exécuter du code côté serveur pour recevoir les messages et répondre : un simple hébergement de fichiers ne suffit pas.",
                            "SITE WEB → hébergement statique\nBOT TELEGRAM → service serveur actif"},
                    {"2. Préparer et publier le site",
                            "Vérifiez que la page d'accueil s'appelle index.html, testez les liens et contrôlez l'affichage sur téléphone. Envoyez ensuite les fichiers vers l'hébergement choisi et vérifiez l'adresse publique en navigation privée.",
                            "Fichiers : index.html, style.css, images/\nÀ vérifier : page d'accueil, liens, affichage mobile"},
                    {"3. Préparer le bot Telegram",
                            "Créez le bot avec BotFather dans Telegram et gardez son jeton privé. Ajoutez ce jeton dans les secrets de l'hébergement sous le nom TELEGRAM_BOT_TOKEN : ne l'écrivez jamais dans le code, dans GitHub ou dans une application Android distribuée.",
                            "Secret côté serveur : TELEGRAM_BOT_TOKEN\nCommande de départ : /start"},
                    {"4. Déployer et vérifier",
                            "Déployez le bot comme un service serveur, configurez son URL HTTPS si vous utilisez un webhook, puis envoyez /start pour le tester. Vérifiez les journaux du serveur et redémarrez le service après une modification.",
                            ""},
                    {"Atelier pratique",
                            "Publiez une page index.html avec un titre, une courte présentation et un bouton de contact. Ensuite, déployez un bot qui répond à /start. Gardez son jeton dans les secrets du serveur. Vérifiez la page sur un téléphone et testez le bot dans Telegram.",
                            "Page : index.html → hébergement web\nBot : /start → réponse de bienvenue\nSecret : TELEGRAM_BOT_TOKEN"}
            },
            {
                    {"1. Choisir le prestataire",
                            "Choisissez un prestataire de paiement disponible dans votre pays et vérifiez les devises, frais, délais de versement et règles de remboursement. Utilisez d'abord son mode test et ses informations de test.",
                            "À comparer : pays, devise, frais, versements, remboursements"},
                    {"2. Créer le lien",
                            "Dans le tableau de bord du prestataire, créez un lien avec le produit, le montant et la devise. Configurez les pages de succès et d'annulation si cette option existe. Le prestataire héberge la page où le client effectue le paiement.",
                            "Produit : Formation Android\nMontant : défini côté prestataire\nDevise : celle acceptée par votre activité"},
                    {"3. Ajouter le lien au site ou au bot",
                            "Placez le lien sur un bouton du site ou dans une réponse du bot. Ne demandez jamais au client d'envoyer le numéro complet de sa carte dans un formulaire ou un message.",
                            "<a href=\"LIEN_DE_PAIEMENT\">Payer</a>"},
                    {"4. Confirmer le paiement",
                            "La page de succès seule ne prouve pas qu'un paiement a été reçu : le client peut fermer la fenêtre ou revenir sans payer. Vérifiez l'état dans le prestataire ou recevez une notification serveur officielle avant de marquer la commande comme payée.",
                            "En attente → confirmation prestataire → commande payée"},
                    {"Atelier pratique en mode test",
                            "Dans le tableau de bord de test du prestataire, créez un produit fictif et générez un lien de paiement test. Placez ce lien derrière le bouton Payer de votre site. Utilisez uniquement les moyens de paiement de test documentés par ce prestataire, puis vérifiez les états payé, annulé et refusé. Aucun paiement réel ne doit être activé pour cet exercice.",
                            "<a href=\"LIEN_DE_TEST\">Payer en mode test</a>"}
            },
            {
                    {"1. Garder la clé secrète sur le serveur",
                            "L'application Android ou le navigateur ne doit jamais contenir la clé secrète du prestataire. Conservez-la dans les secrets du serveur et faites passer les demandes de paiement par votre backend.",
                            "Android / navigateur → votre serveur → prestataire"},
                    {"2. Créer une session de paiement",
                            "Le client demande le paiement d'un produit. Votre serveur retrouve le prix enregistré, crée une session chez le prestataire avec sa clé secrète, puis renvoie uniquement l'adresse de paiement au client. Ne faites pas confiance à un prix envoyé par l'application.",
                            "POST /api/checkout\n{\"productId\":\"cours-android\"}\n\nRéponse serveur : {\"checkoutUrl\":\"...\"}"},
                    {"3. Confirmer avec un webhook",
                            "Configurez le webhook documenté par le prestataire. Vérifiez sa signature avec la clé secrète côté serveur, contrôlez l'identifiant de commande, le montant et la devise, puis traitez l'événement une seule fois. N'activez jamais un achat sur la seule base d'une réponse affichée par l'application.",
                            "Webhook signé → vérifier → enregistrer le paiement"},
                    {"4. Tester avant la mise en ligne",
                            "Testez les paiements réussis, refusés, annulés et les notifications reçues deux fois. Utilisez le mode test jusqu'à ce que les commandes et les remboursements soient correctement traités. Consultez la documentation officielle du prestataire choisi avant la mise en production.",
                            "Vérifier : succès · refus · annulation · remboursement"},
                    {"Atelier pratique en mode test",
                            "Créez une route backend /api/checkout qui accepte un identifiant de produit, retrouve son prix côté serveur et ouvre une session de test chez le prestataire. Renvoyez l'adresse de paiement à l'application. Configurez ensuite un webhook de test, vérifiez sa signature côté serveur et ne marquez la commande payée qu'après cette confirmation.",
                            "Application → POST /api/checkout\nServeur → session de paiement test\nPrestataire → webhook signé\nServeur → commande confirmée"}
            }
    };

    private CoursAvances() {}
}
