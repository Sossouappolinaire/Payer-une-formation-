package bj.sebpay.app;

/**
 * Contenu détaillé du cours. Pour chaque module : une liste de sections.
 * Chaque section = { titre, texte lu en audio, exemple de code affiché (peut être vide) }.
 * Le code n'est pas lu à voix haute : l'audio annonce simplement qu'un exemple est affiché.
 */
final class Cours {

        static final String[][][] BASE = {

        // ───────────── MODULE 1 ─────────────
        {
            {"Qu'est-ce qu'une application mobile ?", "", ""},
            {"Les outils du développeur", "", ""},
            {"Les mots à connaître", "", ""},
            {"Qu'est-ce que GitHub ?", "", ""},
            {"Organiser les fichiers Java du projet", "", ""},
            {"Qu'est-ce qu'un dépôt ?", "", ""},
            {"Créer votre premier dépôt", "", ""},
            {"Importer les fichiers du projet", "", ""},
            {"Copier et coller le contenu d'un fichier", "", ""},
            {"Exporter : télécharger votre dépôt", "", ""},
            {"Modifier ou supprimer un fichier", "", ""},
        },

        // ───────────── MODULE 2 ─────────────
        {
            {"Le choix du langage : pourquoi Java", "", ""},
            {"Variables et types de données", "", ""},
            {"Conditions et boucles", "", ""},
            {"Méthodes et classes", "", ""},
        },

        // ───────────── MODULE 3 ─────────────
        {
            {"Activités et écrans", "", ""},
            {"Boutons, textes et champs", "", ""},
            {"Mise en page et couleurs", "", ""},
            {"Navigation entre les écrans", "", ""},
        },

        // ───────────── MODULE 4 ─────────────
        {
            {"Qu'est-ce qu'une base de données ?", "", ""},
            {"Démarrer un projet Supabase", "", ""},
            {"Créer une table", "", ""},
            {"Préparer une table Supabase avec Claude", "", ""},
        },

        // ───────────── MODULE 5 ─────────────
        {
            {"Gérer les clics", "", ""},
            {"Listes et formulaires", "", ""},
            {"Garder des données dans l'application", "", ""},
            {"Coder l'application avec Claude : la méthode", "", ""},
        },

        // ───────────── MODULE 6 ─────────────
        {
            {"Qu'est-ce que la compilation ?", "", ""},
            {"Le fichier de compilation GitHub Actions", "", ""},
            {"Générer le fichier APK", "", ""},
            {"Installer et tester sur le téléphone", "", ""},
            {"Lire le journal de compilation", "", ""},
            {"Corriger les erreurs", "", ""},
        },

        // ───────────── MODULE 7 ─────────────
        {
            {"Adresse et clé publique Supabase", "", ""},
            {"Autoriser internet", "", ""},
            {"Envoyer et lire des données", "", ""},
            {"Finaliser et publier", "", ""},
        },
    };

    static final String[][] BONUS = {
            {"Qu'est-ce qu'un site web ?", "", ""},
            {"HTML, CSS et JavaScript", "", ""},
            {"Créer votre première page", "", ""},
            {"Mettre en forme avec CSS", "", ""},
            {"Liens, images et adaptation au téléphone", "", ""},
            {"Créer le dépôt de votre site", "", ""},
            {"Publier avec GitHub Pages", "", ""},
            {"Modifier le site et le faire créer par Claude", "", ""},
            {"Exemple du bonus", "", ""},
            {"Félicitations, développeur web 🌐", "", ""},
    };

static final String[][][] COURS = construire();

    private static String[][][] construire() {
        int n = Programme.TITRES.length;
        // 15 jours + index 15 (examen final : pas de cours) + index 16 (cours web)
        String[][][] r = new String[n + 2][][];
        for (int j = 0; j < n; j++) {
            int[] idx = Programme.JOUR_SECTIONS[j];
            String[][] mod = BASE[Programme.JOUR_MODULE[j]];
            // sections du jour + Exemple du jour + Atelier pratique (+ Projet final le dernier jour) + À demain
            String[][] projet = j == n - 1 ? CoursPratique.PROJET : new String[0][];
            String[][] jour = new String[idx.length + 3 + projet.length][];
            for (int k = 0; k < idx.length; k++) jour[k] = mod[idx[k]];
            jour[idx.length] = new String[]{"Exemple du jour",
                    Programme.EXEMPLES[j][0], Programme.EXEMPLES[j][1]};
            jour[idx.length + 1] = CoursPratique.ATELIERS[j];
            for (int k = 0; k < projet.length; k++) jour[idx.length + 2 + k] = projet[k];
            jour[jour.length - 1] = new String[]{
                    j + 1 < n ? "À demain 👋" : "Prêt pour l'examen 🎓",
                    Programme.aDemain(j), ""};
            r[j] = jour;
        }
        r[n] = new String[0][];
        r[n + 1] = BONUS;
        return r;
    }

    private Cours() {}
}
