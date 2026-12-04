package bj.sebpay.app;

import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

/**
 * Illustrations et vidéos des sections.
 * - ETAPES : le schéma animé de chaque section (« emoji|texte » séparés par des points-virgules).
 * - VIDEOS : lien direct vers VOTRE vidéo pour une section (titre de la section → lien).
 *   Tant qu'il n'y a pas de lien direct, le bouton vidéo ouvre une recherche YouTube sur le sujet.
 */
final class Visuels {

    private static final Map<String, String> ETAPES = new HashMap<>();
    private static final Map<String, String> VIDEOS = new HashMap<>();
    private static final Map<String, String> RECHERCHES = new HashMap<>();
    private static final Map<String, String> IMAGES = new HashMap<>();

    static {
        // ── Jour 1 à 3 : introduction, GitHub, dépôt ──
        e("Qu'est-ce qu'une application mobile ?", "📱|Une application sur le téléphone;🖼️|Des écrans que l'on voit;⚙️|Du code qui réagit;☁️|Une base de données en ligne");
        e("Les outils du développeur", "💬|Vous demandez à Claude;📄|Claude écrit les fichiers;🐙|Vous les envoyez sur GitHub;🤖|GitHub fabrique l'APK;📲|Vous installez et testez");
        e("Les mots à connaître", "👨‍💻|Code et langage de programmation;🗄️|Base de données et serveur;🔨|Compiler le code;📦|Obtenir le fichier APK");
        e("Qu'est-ce que GitHub ?", "🐙|GitHub : un disque dur en ligne;🕘|Il garde l'historique des modifications;🤖|GitHub Actions compile l'application;📦|Vous recevez l'APK");
        e("Organiser les fichiers Java du projet", "📱|MainActivity.java : panneau;📖|ModuleActivity.java : cours;🗃️|Cours.java : leçons;🎨|Ui.java : boutons et styles");
        e("Qu'est-ce qu'un dépôt ?", "📁|Un dépôt = le dossier du projet;📄|Il contient vos fichiers;🕘|Il garde l'historique : les commits;🔒|Il est public ou privé");
        e("Créer votre premier dépôt", "➕|Toucher le signe plus;🆕|New repository;✍️|Donner un nom sans espace;🔒|Choisir Private;✅|Create repository");
        e("Importer les fichiers du projet", "🗜️|Extraire le zip;➕|Add file;⬆️|Upload files;💾|Commit changes");
        e("Copier et coller le contenu d'un fichier", "📋|Copier le code donné par Claude;📄|Ouvrir le fichier du dépôt;✏️|Toucher le crayon;📥|Coller le nouveau code;💾|Commit changes");
        e("Exporter : télécharger votre dépôt", "📁|Page principale du dépôt;🟩|Bouton vert Code;⬇️|Download ZIP;🗜️|Un zip de sauvegarde");
        e("Modifier ou supprimer un fichier", "📄|Ouvrir le fichier;✏️|Crayon : modifier;🗑️|Trois points : Delete file;💾|Commit changes");

        // ── Jour 4 et 5 : Java ──
        e("Le choix du langage : pourquoi Java", "☕|Java : beaucoup d'exemples;🤖|Claude l'écrit très bien;📄|Un fichier = une classe;📝|Donner des consignes précises");
        e("Variables et types de données", "📦|Variable = une boîte avec un nom;🔤|String : du texte;🔢|int : un nombre entier;✔️|boolean : vrai ou faux");
        e("Conditions et boucles", "❓|if : si la condition est vraie;↔️|else : sinon;🔁|for : répéter plusieurs fois");
        e("Méthodes et classes", "🧩|Une méthode = un petit travail;📞|On l'appelle quand on veut;🗂️|Une classe regroupe les méthodes");

        // ── Jour 6 et 7 : interfaces ──
        e("Activités et écrans", "📱|Un écran = une activité;📜|Déclarée dans le manifeste;🚀|onCreate construit l'écran");
        e("Boutons, textes et champs", "🔤|TextView : afficher du texte;🔘|Button : un bouton;⌨️|EditText : un champ de saisie;📚|LinearLayout : tout ranger");
        e("Mise en page et couleurs", "🎨|Couleur = un dièse et six caractères;📄|Tout est rangé dans Ui.java;✨|Une modification change tous les écrans");
        e("Navigation entre les écrans", "👆|L'utilisateur touche;✉️|Intent : ouvre cet écran;📱|Le nouvel écran s'affiche;↩️|finish : retour");

        // ── Jour 8 et 9 : Supabase ──
        e("Qu'est-ce qu'une base de données ?", "🗄️|Un grand classeur en ligne;📊|Des tables : colonnes et lignes;👥|Tous les utilisateurs partagent les données");
        e("Démarrer un projet Supabase", "🗄️|Ouvrir le tableau de bord;🆕|New project;🔐|Protéger le mot de passe de la base;⏳|Attendre le démarrage");
        e("Créer une table", "📋|Table Editor;➕|New table : clients;🧱|Colonnes : nom, telephone;🛡️|Garder la sécurité par ligne");
        e("Préparer une table Supabase avec Claude", "🗄️|Choisir les colonnes;💬|Demander le code SQL;🛡️|Vérifier les règles;🧪|Tester sur un projet vide");

        // ── Jour 10 et 11 : logique de l'application ──
        e("Gérer les clics", "👆|L'utilisateur touche le bouton;👂|L'écouteur de clic réagit;⚡|Le code s'exécute;🔤|Le texte change");
        e("Listes et formulaires", "⌨️|Remplir les champs;🔎|Vérifier qu'ils ne sont pas vides;💾|Enregistrer;📃|Afficher la liste");
        e("Garder des données dans l'application", "📓|SharedPreferences : un petit carnet;✍️|On écrit une valeur;📱|Elle reste après la fermeture;☁️|Supabase pour l'important");
        e("Coder l'application avec Claude : la méthode", "💡|Décrire l'application;🧾|Donner les consignes techniques;📄|Demander les fichiers complets;🐙|Envoyer sur GitHub;🔁|Compiler, corriger, recommencer");

        // ── Jour 12 et 13 : compilation sur GitHub ──
        e("Qu'est-ce que la compilation ?", "☕|Votre code Java;🔨|Le compilateur le traduit;📦|Le fichier APK;📱|Le téléphone peut l'exécuter");
        e("Le fichier de compilation GitHub Actions", "📜|build.yml : la recette du robot;🤖|Il installe Java et Gradle;📁|Quatre fichiers à la racine;📦|Il fabrique l'APK");
        e("Générer le fichier APK", "🐙|Onglet Actions;▶️|Run workflow;🟢|Pastille verte : réussi;⬇️|Artifacts : télécharger l'APK");
        e("Installer et tester sur le téléphone", "🗜️|Extraire le zip;📲|Toucher le fichier APK;✅|Autoriser l'installation;🧪|Tester chaque bouton");
        e("Lire le journal de compilation", "🐙|Actions : dernière exécution;🔴|Ouvrir l'étape en rouge;🔎|Chercher le mot error;📋|Copier les lignes pour Claude");
        e("Corriger les erreurs", "🔴|Pastille rouge;📋|Copier les lignes d'erreur;💬|Envoyer à Claude;📄|Remplacer le fichier corrigé;🔁|Recompiler");

        // ── Jour 14 et 15 : données en ligne et publication ──
        e("Adresse et clé publique Supabase", "🌍|Project URL : l'adresse;🔑|La clé publique;🚫|Jamais la clé secrète;🛡️|La sécurité par ligne protège");
        e("Autoriser internet", "📜|Permission INTERNET;🧵|Appel réseau dans un Thread;🖥️|runOnUiThread affiche le résultat");
        e("Envoyer et lire des données", "📤|POST : ajouter une ligne;📥|GET : lire les lignes;🔑|Clé publique dans les en-têtes;📃|Afficher la liste");
        e("Finaliser et publier", "✅|Liste de contrôle;📦|Compiler l'APK final;💬|Partager par WhatsApp;📈|Récolter les retours");

        // ── Sections communes à tous les jours ──
        e("Exemple du jour", "👀|Lisez l'exemple;📋|Copiez-le;🧪|Essayez-le;✅|Comparez avec le cours");
        e("À demain 👋", "🎉|Jour terminé;📝|Passez l'évaluation;🌙|Reposez-vous;📅|À demain");
        e("Prêt pour l'examen 🎓", "🏁|Dernier jour;📝|Évaluation du jour 15;🎓|Examen final : 20 questions;🌐|Les cours web restent accessibles depuis l'accueil");

        // ── Cours web : site et GitHub Pages ──
        e("Qu'est-ce qu'un site web ?", "🌐|Des pages ouvertes dans le navigateur;🖥️|Des fichiers sur un serveur;🔗|Une adresse à partager;🐙|GitHub Pages le publie gratuitement");
        e("HTML, CSS et JavaScript", "🧱|HTML : la structure;🎨|CSS : l'apparence;⚡|JavaScript : le comportement");
        e("Créer votre première page", "📄|Un fichier nommé index.html;🏷️|Des balises : h1, p, body;🔤|Meta charset pour les accents;👀|Ouvrir le fichier pour vérifier");
        e("Mettre en forme avec CSS", "🎨|Règles CSS entre accolades;🖌️|Couleur = dièse et six caractères;📦|La balise style dans head;🔘|Un bouton arrondi");
        e("Liens, images et adaptation au téléphone", "📱|Meta viewport : adapter à l'écran;🔗|Balise a : un lien;💬|wa.me : lien WhatsApp;🖼️|Balise img : une photo");
        e("Créer le dépôt de votre site", "➕|New repository;🔓|Choisir Public;📄|Create new file : index.html;💾|Commit changes");
        e("Publier avec GitHub Pages", "⚙️|Settings puis Pages;🌿|Deploy from a branch;✅|Branche main, dossier root, Save;⏳|Attendre une à deux minutes;🌍|Votre site est en ligne");
        e("Modifier le site et le faire créer par Claude", "✏️|Le crayon : modifier index.html;💾|Commit changes;🔄|Le site se met à jour tout seul;💬|Claude peut créer un site complet");
        e("Exemple du bonus", "👀|Relisez la liste;📋|Cochez ce que vous avez testé;📲|Essayez sur un autre téléphone;✅|Partagez l'adresse");
        e("Félicitations, développeur web 🌐", "🏁|Cours web terminé;📝|Quiz facultatif;🌐|Site en ligne;🚀|À vous de créer");

        // ── Recherches vidéo plus précises (sinon : titre + « tutoriel débutant ») ──
        r("Qu'est-ce que GitHub ?", "c'est quoi GitHub débutant");
        r("Organiser les fichiers Java du projet", "organiser les fichiers Java d'une application Android");
        r("Qu'est-ce qu'un dépôt ?", "GitHub dépôt repository expliqué débutant");
        r("Créer votre premier dépôt", "GitHub créer un dépôt repository tutoriel");
        r("Importer les fichiers du projet", "GitHub Upload files envoyer des fichiers tutoriel");
        r("Copier et coller le contenu d'un fichier", "GitHub modifier un fichier commit changes tutoriel");
        r("Exporter : télécharger votre dépôt", "GitHub Download ZIP télécharger un dépôt");
        r("Modifier ou supprimer un fichier", "GitHub supprimer ou modifier un fichier tutoriel");
        r("Qu'est-ce que la compilation ?", "c'est quoi la compilation expliqué simplement");
        r("Le fichier de compilation GitHub Actions", "GitHub Actions compiler une application Android apk");
        r("Générer le fichier APK", "GitHub Actions télécharger artifact apk android");
        r("Lire le journal de compilation", "GitHub Actions lire les logs erreur de build");
        r("Qu'est-ce qu'un site web ?", "c'est quoi un site web expliqué simplement");
        r("HTML, CSS et JavaScript", "HTML CSS JavaScript expliqué débutant");
        r("Créer votre première page", "créer une page HTML index.html débutant");
        r("Mettre en forme avec CSS", "CSS débutant couleurs et boutons tutoriel");
        r("Publier avec GitHub Pages", "GitHub Pages publier un site gratuit tutoriel français");
        r("Préparer une table Supabase avec Claude", "créer une table Supabase avec Claude SQL");
        r("Démarrer un projet Supabase", "Supabase créer une base de données projet");

        // ── Vos propres images : i("Titre de la section", "https://raw.githubusercontent.com/VOUS/DEPOT/main/capture.png"); ──
        // ── Vos propres vidéos : ajoutez des lignes de ce genre ──
    }

    private static void e(String titre, String etapes) {
        ETAPES.put(titre, etapes);
    }

    private static void v(String titre, String lien) {
        VIDEOS.put(titre, lien);
    }

    private static void i(String titre, String url) {
        IMAGES.put(titre, url);
    }

    /** Adresse d'une image réelle pour la section, ou null. */
    static String image(String titre) {
        String u = IMAGES.get(titre);
        return (u == null || u.isEmpty()) ? null : u;
    }

    private static void r(String titre, String recherche) {
        RECHERCHES.put(titre, recherche);
    }

    /** Étapes {emoji, texte} du schéma d'une section, ou null s'il n'y en a pas. */
    static String[][] etapes(String titre) {
        String s = ETAPES.get(titre);
        if (s == null) return null;
        String[] parts = s.split(";");
        String[][] r = new String[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            int k = parts[i].indexOf('|');
            r[i] = new String[]{parts[i].substring(0, k), parts[i].substring(k + 1)};
        }
        return r;
    }

    /** Lien de la vidéo de la section : votre lien direct, sinon une recherche YouTube. Null = pas de vidéo. */
    static String video(String titre) {
        String direct = VIDEOS.get(titre);
        if (direct != null && !direct.isEmpty()) return direct;
        if (!ETAPES.containsKey(titre) || titre.startsWith("Exemple") || titre.startsWith("À demain")
                || titre.startsWith("Félicitations")) return null;
        String q = RECHERCHES.get(titre);
        if (q == null) q = titre + " tutoriel débutant";
        try {
            return "https://www.youtube.com/results?search_query=" + URLEncoder.encode(q, "UTF-8");
        } catch (Exception ex) {
            return null;
        }
    }

    private Visuels() {}
}
