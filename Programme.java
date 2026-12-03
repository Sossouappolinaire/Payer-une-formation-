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
            "• Ce qu'est une application mobile\n• Les outils du développeur\n• Les mots à connaître\n• Exemple du jour",
            "• Qu'est-ce que GitHub ?\n• Organiser les fichiers Java\n• Qu'est-ce qu'un dépôt ?\n• Créer votre premier dépôt\n• Exemple du jour",
            "• Importer les fichiers du projet\n• Copier et coller un fichier\n• Exporter : télécharger le dépôt\n• Modifier ou supprimer un fichier\n• Exemple du jour",
            "• Pourquoi choisir Java\n• Variables et types de données\n• Exemple du jour",
            "• Conditions et boucles\n• Méthodes et classes\n• Exemple du jour",
            "• Activités et écrans\n• Boutons, textes et champs\n• Exemple du jour",
            "• Mise en page et couleurs\n• Navigation entre les écrans\n• Exemple du jour",
            "• Qu'est-ce qu'une base de données ?\n• Démarrer un projet Supabase\n• Exemple du jour",
            "• Créer une table\n• Préparer les données avec Claude\n• Exemple du jour",
            "• Gérer les clics\n• Listes et formulaires\n• Exemple du jour",
            "• Garder des données dans l'application\n• La méthode pour coder avec Claude\n• Exemple du jour",
            "• Qu'est-ce que la compilation ?\n• Le fichier de compilation GitHub Actions\n• Générer le fichier APK\n• Exemple du jour",
            "• Installer et tester sur le téléphone\n• Lire le journal de compilation\n• Corriger les erreurs\n• Exemple du jour",
            "• Adresse et clé publique Supabase\n• Autoriser internet\n• Envoyer et lire des données\n• Exemple du jour",
            "• Vérifier l'application\n• Générer et partager l'APK\n• Exemple du jour"
    };

    static final String[] ICONES = {
            "🧭", "🛠️", "📥", "☕", "🔁", "🎨", "🧩", "🗄️", "📋", "👆", "💾", "📦", "📲", "🔗", "🚀"
    };

    /** Exemple du jour : { texte lu en audio, code ou modèle affiché }. */
    static final String[][] EXEMPLES = {
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Imaginez une application appelée Ma boutique. Elle a des écrans que l'on voit, du code qui calcule, et une base de données qui garde les informations. Avant de construire une application, écrivez toujours ce plan, même sur un simple papier.",
                    "Application : Ma boutique\nÉcrans : Accueil, Liste des produits, Panier\nCode : ajouter au panier, calculer le total\nBase de données : produits, commandes"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Chaque fichier Java a un rôle précis. Le menu ouvre les cours, l'écran de module affiche leur contenu et le fichier Cours.java garde les leçons.",
                    "MainActivity.java → panneau des cours\nModuleActivity.java → écran du cours\nCours.java → leçons et exemples\nUi.java → boutons et styles"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Voici la liste des fichiers que vous devez retrouver à la racine de votre dépôt, après l'envoi. Vérifiez-les un par un.",
                    "build.gradle\nsettings.gradle\ngradle.properties\nAndroidManifest.xml\nMainActivity.java\nModuleActivity.java\n.github/workflows/build.yml"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Ce petit code calcule ce qu'un client doit payer. Chaque ligne crée une variable, c'est-à-dire une boîte qui contient une valeur.",
                    "String nom = \"Awa\";\nint prix = 500;\nint quantite = 3;\nint total = prix * quantite;\nString message = nom + \" doit payer \" + total + \" francs\";"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. La méthode reduction prend un total et décide, avec une condition, si le client a une réduction. La boucle essaie ensuite trois quantités.",
                    "static String reduction(int total) {\n    if (total >= 1000) {\n        return \"Réduction de 10 %\";\n    } else {\n        return \"Pas de réduction\";\n    }\n}\n\nfor (int i = 1; i <= 3; i++) {\n    int t = 500 * i;\n    String r = reduction(t);\n}"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Dans une activité, on crée un texte et un bouton directement en code Java, puis on les règle avec leurs méthodes.",
                    "TextView titre = new TextView(this);\ntitre.setText(\"Bienvenue\");\n\nButton bouton = new Button(this);\nbouton.setText(\"Commencer\");"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. On range le titre et le bouton dans une page verticale colorée, puis le bouton ouvre un deuxième écran grâce à un Intent.",
                    "LinearLayout page = new LinearLayout(this);\npage.setOrientation(LinearLayout.VERTICAL);\npage.setBackgroundColor(Color.parseColor(\"#FFF8E1\"));\npage.addView(titre);\npage.addView(bouton);\nsetContentView(page);\n\nbouton.setOnClickListener(v ->\n    startActivity(new Intent(this, ListeActivity.class)));"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Une table ressemble à un tableau : chaque colonne est une information, et chaque ligne est un client. Voici la table clients, avec deux enregistrements.",
                    "Table : clients\n\nid | nom   | telephone\n1  | Awa   | 0197000000\n2  | Koffi | 0196000000"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Voici un modèle de message à envoyer à Claude pour lire la table clients. Remplacez les mots entre crochets par vos vraies informations, et n'envoyez jamais la clé secrète : seulement la clé publique.",
                    "Voici l'adresse [URL] et la clé publique [CLÉ] de mon projet Supabase.\nAjoute à mon application la lecture de la table clients\n(colonnes id, nom, telephone).\nDonne-moi les fichiers complets, en Java,\nà la racine du projet."},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Un champ de texte, un bouton, et une liste : quand on touche le bouton, la valeur écrite est ajoutée à la liste.",
                    "EditText nom = new EditText(this);\nButton ajouter = new Button(this);\n\najouter.setOnClickListener(v -> {\n    String valeur = nom.getText().toString();\n    liste.add(valeur);\n});"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Les préférences permettent de garder une petite information dans le téléphone, même après la fermeture de l'application.",
                    "SharedPreferences sp =\n    getSharedPreferences(\"appli\", MODE_PRIVATE);\n\nsp.edit().putString(\"nom\", \"Awa\").apply();\nString nom = sp.getString(\"nom\", \"\");"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Voici le chemin à suivre pour récupérer votre fichier APK après la compilation. Suivez les étapes dans l'ordre.",
                    "1. Ouvrez votre dépôt sur GitHub\n2. Touchez l'onglet Actions\n3. Touchez la dernière exécution\n4. Descendez jusqu'à Artifacts\n5. Téléchargez le fichier APK"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Quand la compilation échoue, copiez le message d'erreur et envoyez-le à Claude avec une consigne claire. Voici un exemple.",
                    "Erreur : cannot find symbol\n  symbol: class ListeActivity\n\nMessage à Claude :\nVoici l'erreur de compilation.\nCorrige-la et donne-moi le fichier complet."},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Voici l'adresse du projet Supabase et sa clé publique, ainsi que la permission internet du manifeste. N'utilisez jamais la clé secrète dans l'application.",
                    "static final String SUPABASE_URL =\n    \"https://VOTRE-PROJET.supabase.co\";\nstatic final String CLE = \"VOTRE_CLE_PUBLIQUE\";\n\n<uses-permission\n    android:name=\"android.permission.INTERNET\" />"},
            {"Voici un exemple pour fixer ce que vous venez d'apprendre. Avant de partager votre application, passez cette liste de contrôle. Cochez chaque ligne seulement si vous l'avez testée vous-même.",
                    "✔ Les boutons ouvrent les bons cours\n✔ Les écrans s'affichent correctement\n✔ L'APK s'installe sur un deuxième téléphone\n✔ Les erreurs ont été corrigées"}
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
