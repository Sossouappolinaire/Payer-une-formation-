package bj.sebpay.app;

/**
 * Programme sur 15 jours. Les 7 modules d'origine (Cours.BASE) sont découpés en 15 jours.
 * Chaque jour = sections du cours + « Exemple du jour » + « À demain » (annonce du lendemain).
 */
final class Programme {

    /** Module d'origine de chaque jour. */
    static final int[] JOUR_MODULE = {0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6};

    /** Sections (du module d'origine) lues chaque jour. */
    static final int[][] JOUR_SECTIONS = {
            {0, 1, 2},
            {3, 4, 5, 6},
            {7, 8, 9, 10},
            {0, 1}, {2, 3},
            {0, 1}, {2, 3},
            {0, 1}, {2, 3},
            {0, 1}, {2, 3},
            {0, 1, 2}, {3, 4, 5},
            {0, 1, 2}, {3}
    };

    static final String[] TITRES = {
            "Comprendre les applications et les outils",
            "Organiser les fichiers du projet Android",
            "Importer les fichiers du projet",
            "Java : le langage et les variables",
            "Java : conditions, boucles, méthodes et classes",
            "Interfaces : écrans, boutons et champs",
            "Interfaces : mise en page et navigation",
            "Bases de données : comprendre et créer Supabase",
            "Supabase : créer une table et préparer les données avec Claude",
            "Gérer les clics, les listes et les formulaires",
            "Garder des données et coder avec Claude",
            "Compiler avec GitHub Actions et générer l'APK",
            "Installer, tester et corriger les erreurs",
            "Envoyer et lire des données en ligne",
            "Finaliser et publier son APK"
    };

    static final String[] DETAILS = {
            "• Ce qu'est une application mobile\n• Les outils du développeur\n• Les mots à connaître\n• Exemple du jour\n• Atelier pratique",
            "• Qu'est-ce que GitHub ?\n• Organiser les fichiers Java\n• Qu'est-ce qu'un dépôt ?\n• Créer votre premier dépôt\n• Exemple du jour\n• Atelier pratique",
            "• Importer les fichiers du projet\n• Copier et coller un fichier\n• Exporter : télécharger le dépôt\n• Modifier ou supprimer un fichier\n• Exemple du jour\n• Atelier pratique",
            "• Pourquoi choisir Java\n• Variables et types de données\n• Exemple du jour\n• Atelier pratique",
            "• Conditions et boucles\n• Méthodes et classes\n• Exemple du jour\n• Atelier pratique",
            "• Activités et écrans\n• Boutons, textes et champs\n• Exemple du jour\n• Atelier pratique",
            "• Mise en page et couleurs\n• Navigation entre les écrans\n• Exemple du jour\n• Atelier pratique",
            "• Qu'est-ce qu'une base de données ?\n• Démarrer un projet Supabase\n• Exemple du jour\n• Atelier pratique",
            "• Créer une table\n• Préparer les données avec Claude\n• Exemple du jour\n• Atelier pratique",
            "• Gérer les clics\n• Listes et formulaires\n• Exemple du jour\n• Atelier pratique",
            "• Garder des données dans l'application\n• La méthode pour coder avec Claude\n• Exemple du jour\n• Atelier pratique",
            "• Qu'est-ce que la compilation ?\n• Le fichier de compilation GitHub Actions\n• Générer le fichier APK\n• Exemple du jour\n• Atelier pratique",
            "• Installer et tester sur le téléphone\n• Lire le journal de compilation\n• Corriger les erreurs\n• Exemple du jour\n• Atelier pratique",
            "• Adresse et clé publique Supabase\n• Autoriser internet\n• Envoyer et lire des données\n• Exemple du jour\n• Atelier pratique",
            "• Vérifier l'application\n• Générer et partager l'APK\n• Exemple du jour\n• Atelier pratique\n• Projet final : créer une application Android avec Java compilée sur GitHub"
    };

    static final String[] ICONES = {
            "🧭", "🛠️", "📥", "☕", "🔁", "🎨", "🧩", "🗄️", "📋", "👆", "💾", "📦", "📲", "🔗", "🚀"
    };

    /** Exemple du jour : texte et code chargés depuis le serveur (voir CoursEnLigne). */
    static final String[][] EXEMPLES = {
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
            {"", ""},
    };

    /** Note minimale (sur 20) pour réussir l'évaluation et passer au jour suivant. */
    static final int MOYENNE = 18;

    /** Note minimale (sur 20) pour réussir l'examen final. */
    static final int MOYENNE_EXAMEN = 17;

    // ---- Après les 15 jours : examen final et cours web accessible depuis le panneau ----
    /** Index de l'examen final (évaluation n° 16, sans cours). */
    static final int EXAMEN = 15;
    /** Index du cours web « site web sur GitHub Pages » et de son quiz. */
    static final int BONUS = 16;

    static final String TITRE_EXAMEN = "Examen final";
    static final String DETAILS_EXAMEN = "• 20 questions sur les 15 jours\n• Note sur 20, minimum " + MOYENNE_EXAMEN + "/20";
    static final String ICONE_EXAMEN = "🎓";

    static final String TITRE_BONUS = "Créer un site web et le publier sur GitHub";
    static final String DETAILS_BONUS = "• Qu'est-ce qu'un site web ?\n• HTML et CSS\n• Créer le dépôt du site\n• Publier avec GitHub Pages\n• Quiz facultatif";
    static final String ICONE_BONUS = "🌐";

    /** Texte de la dernière section de la journée : évaluation puis annonce du lendemain. */
    static String aDemain(int jour) {
        if (jour + 1 >= TITRES.length) {
            return "C'est la fin du dernier jour. Passez l'évaluation du jour 15 : avec au moins " + MOYENNE
                    + " sur 20, vous débloquez l'examen final. L'examen compte vingt questions sur toute la formation, "
                    + "et il faut au moins " + MOYENNE_EXAMEN + " sur 20 pour le réussir. Le cours de création de site web "
                    + "et les cours avancés sont accessibles depuis le panneau de formation.";
        }
        return "Le cours du jour " + (jour + 1) + " est terminé. Relisez l'exemple si besoin, puis passez "
                + "l'évaluation : il faut au moins " + MOYENNE + " sur 20 pour débloquer le jour suivant. "
                + "Demain, pour le jour " + (jour + 2) + ", nous verrons : " + TITRES[jour + 1] + ". "
                + "À demain !";
    }

    private Programme() {}
}
