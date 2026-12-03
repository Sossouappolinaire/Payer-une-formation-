package bj.sebpay.app;

/** Vocabulaire du cours : pour chaque module, des paquets de {terme, définition}. */
final class Glossaire {

    static final String[][][] BASE = {
        { // Module 1
            {"Application mobile", "Programme installé sur le téléphone, comme WhatsApp ou une application de paiement."},
            {"APK", "Fichier d'installation d'une application Android."},
            {"GitHub", "Site qui range vos fichiers en ligne et qui compile votre application."},
            {"Dépôt", "Dossier en ligne (repository) qui contient tous les fichiers d'un projet."},
            {"Compilation", "Transformation du code en application installable."},
        },
        { // Module 2
            {"Java", "Langage de programmation choisi dans cette formation pour créer l'application Android."},
            {"Variable", "Boîte qui porte un nom et qui contient une valeur."},
            {"Condition", "Instruction if / else qui permet à l'application de prendre une décision."},
            {"Boucle", "Instruction for qui répète une action plusieurs fois."},
            {"Méthode", "Petit bloc de code nommé qui fait un travail précis."},
            {"Classe", "Fichier qui regroupe des méthodes et des données sur un même sujet."},
        },
        { // Module 3
            {"Activité", "Un écran de l'application Android."},
            {"Intent", "Message qui demande à Android d'ouvrir un écran."},
            {"TextView", "Élément qui affiche du texte."},
            {"LinearLayout", "Conteneur qui range ses éléments en ligne ou en colonne."},
            {"Manifeste", "Fichier AndroidManifest.xml qui déclare les écrans et les permissions."},
        },
        { // Module 4
            {"Base de données", "Grand classeur en ligne qui garde les informations."},
            {"Table", "Tableau de la base : les colonnes sont les informations, les lignes sont les enregistrements."},
            {"Supabase", "Service qui fournit une base de données gratuite en ligne."},
            {"Sécurité par ligne", "Row Level Security : règles qui décident qui peut lire ou écrire."},
            {"Connecteur", "Lien qui permet à Claude d'agir directement dans un service comme Supabase."},
        },
        { // Module 5
            {"Événement", "Action de l'utilisateur : un clic, une saisie, l'ouverture d'un écran."},
            {"Formulaire", "Ensemble de champs avec un bouton Enregistrer."},
            {"SharedPreferences", "Petit carnet privé pour garder une information dans le téléphone."},
            {"Instruction", "Demande précise donnée à Claude (en anglais : prompt)."},
        },
        { // Module 6
            {"GitHub Actions", "Robot de GitHub qui compile l'application gratuitement."},
            {"Workflow", "Fichier build.yml qui décrit les étapes de la compilation."},
            {"APK debug", "APK de test, parfait pour essayer l'application et la partager."},
            {"Artifact", "Fichier produit par la compilation, à télécharger depuis GitHub."},
        },
        { // Module 7
            {"Project URL", "Adresse de votre projet Supabase."},
            {"Clé publique", "Clé que l'on peut mettre dans l'application."},
            {"Clé secrète", "Clé tout-puissante : à ne jamais mettre dans l'application ni sur GitHub."},
            {"Thread", "Tâche séparée, obligatoire pour les appels réseau."},
            {"JSON", "Format de texte pour échanger des données."},
            {"Requête POST", "Demande HTTP utilisée pour ajouter ou envoyer des données."},
        },
    };

    /** Paquets de vocabulaire des 15 jours (chaque paquet de module est partagé entre ses jours). */
    static final String[][][] TERMES = decouper();

    private static String[][][] decouper() {
        int n = Programme.JOUR_MODULE.length;
        String[][][] r = new String[n][][];
        for (int j = 0; j < n; j++) {
            int m = Programme.JOUR_MODULE[j];
            int parts = 0, rang = 0;
            for (int k = 0; k < n; k++) {
                if (Programme.JOUR_MODULE[k] == m) {
                    if (k < j) rang++;
                    parts++;
                }
            }
            int len = BASE[m].length;
            r[j] = java.util.Arrays.copyOfRange(BASE[m], len * rang / parts, len * (rang + 1) / parts);
        }
        return r;
    }

    static int total() {
        int n = 0;
        for (String[][] m : TERMES) n += m.length;
        return n;
    }

    /** Mot du jour : renvoie {module, terme}, change chaque jour. */
    static int[] motDuJour(long jour) {
        int k = (int) (jour % total());
        for (int m = 0; m < TERMES.length; m++) {
            if (k < TERMES[m].length) return new int[]{m, k};
            k -= TERMES[m].length;
        }
        return new int[]{0, 0};
    }

    private Glossaire() {}
}
