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
            {"Qu'est-ce qu'une application mobile ?",
"""
Une application mobile est un programme installé sur le téléphone, comme WhatsApp, Facebook ou une application de paiement. Sur Android, une application est livrée dans un fichier qui se termine par .apk. Quand vous touchez ce fichier et que vous l'installez, l'application apparaît sur l'écran d'accueil de votre téléphone.

Une application est composée de trois choses : des écrans que l'utilisateur voit, du code qui décide de ce qui se passe quand on touche un bouton, et souvent une base de données en ligne qui garde les informations, comme une liste de produits ou de commandes.

Dans cette formation, vous allez apprendre à construire ces trois parties, avec uniquement votre téléphone et un accès à internet.""",
             ""},

            {"Les outils du développeur",
"""
Autrefois, il fallait un gros ordinateur et un logiciel appelé Android Studio. Aujourd'hui, vous pouvez travailler avec quatre outils simples.

Premier outil : Claude, l'assistant qui écrit le code à votre place, selon vos instructions. Deuxième outil : GitHub, qui range vos fichiers en ligne et qui compile votre application, c'est-à-dire qui transforme le code en fichier APK. Troisième outil : Supabase, qui fournit la base de données gratuite. Quatrième outil : votre téléphone, pour tester l'application.

Le chemin complet est toujours le même : vous demandez à Claude, Claude écrit les fichiers, vous les envoyez sur GitHub, GitHub fabrique l'APK, vous l'installez et vous testez. Si une erreur apparaît, vous la montrez à Claude, qui corrige.""",
             ""},

            {"Les mots à connaître",
"""
Avant d'aller plus loin, retenons quelques mots que vous entendrez tout au long de cette formation.

Un programme, ou code, est une suite d'instructions écrites pour que le téléphone sache quoi faire. Un langage de programmation est la langue dans laquelle on écrit ces instructions : ici, Java. Un développeur est la personne qui écrit ce code.

Une base de données est un grand classeur en ligne où l'on range les informations. Un serveur est un ordinateur toujours allumé, quelque part sur internet, qui garde ces informations et les envoie à votre application.

Enfin, compiler veut dire transformer le code en application installable. Le résultat est le fichier APK.

Si vous ne retenez qu'une chose : on écrit le code, on le range sur GitHub, GitHub le compile, et on obtient un APK à installer sur le téléphone.""",
             ""},

            {"Qu'est-ce que GitHub ?",
"""
GitHub est un site web gratuit où les développeurs rangent leurs projets. On peut le voir comme un disque dur en ligne, mais spécialisé pour le code : il garde aussi l'historique de chaque modification, ce qui permet de revenir en arrière si on se trompe.

Dans cette formation, GitHub joue deux rôles. Premier rôle : il conserve vos fichiers en sécurité, accessibles depuis n'importe quel téléphone ou ordinateur. Deuxième rôle : grâce à un outil intégré appelé GitHub Actions, il compile votre application à votre place. Vous n'avez donc besoin ni d'un gros ordinateur, ni d'Android Studio.

Des millions de développeurs dans le monde utilisent GitHub, des débutants comme des professionnels. Dans la prochaine section, vous allez organiser les fichiers Java du projet.""",
             ""},

            {"Organiser les fichiers Java du projet",
"""
Dans ce projet, les fichiers Java restent séparés pour que chaque partie soit facile à retrouver. MainActivity.java affiche le panneau avec les boutons des cours. ModuleActivity.java ouvre un cours. Cours.java contient les leçons et leurs exemples. Ui.java regroupe les styles et les boutons.

AndroidManifest.xml déclare les écrans de l'application, tandis que build.gradle décrit les réglages de compilation. Quand vous modifiez une leçon, vous travaillez dans Cours.java ; pour modifier le panneau, vous travaillez dans MainActivity.java.""",
             "MainActivity.java → panneau des cours\nModuleActivity.java → écran d'un cours\nCours.java → leçons et exemples\nUi.java → boutons et styles\nAndroidManifest.xml → écrans déclarés"},

            {"Qu'est-ce qu'un dépôt ?",
"""
Un dépôt, en anglais repository, ou repo en abrégé, est le dossier d'un projet sur GitHub. Il contient les fichiers du projet, et aussi tout l'historique des modifications. Une application correspond à un dépôt.

Un dépôt peut être public, visible par tout le monde, ou privé, visible seulement par vous et par les personnes que vous invitez. Pour une application commerciale, choisissez privé.

Chaque enregistrement de modification s'appelle un commit. Quand vous envoyez des fichiers, GitHub vous demande un petit message qui explique ce que vous avez changé, par exemple : ajout de l'écran d'accueil. Ce message vous aidera à retrouver une version plus tard.

Un dépôt a une adresse : github.com, suivi de votre nom d'utilisateur, puis du nom du dépôt. Gardez-la, c'est le lien de votre projet.""",
             ""},

            {"Créer votre premier dépôt",
"""
Un dépôt, en anglais repository, est un dossier en ligne qui contient tous les fichiers d'un projet. Chaque application que vous créez aura son propre dépôt.

Une fois connecté sur GitHub, touchez le signe plus en haut de l'écran, puis New repository. Donnez un nom au dépôt, par exemple MonAppli, sans espace. Choisissez Public ou Private : Private garde votre code secret, ce qui est préférable pour une application que vous voulez protéger. Touchez ensuite Create repository.

Si les menus sont difficiles à utiliser sur téléphone, activez dans votre navigateur l'option Version pour ordinateur. Les boutons seront plus petits, mais tout sera visible.""",
             ""},

            {"Importer les fichiers du projet",
"""
Dans votre dépôt vide, touchez Add file, puis Upload files. Choisissez les fichiers depuis votre téléphone et touchez Commit changes pour les enregistrer.

Attention : GitHub ne décompresse pas les fichiers zip. Si Claude vous a donné un zip, ouvrez-le d'abord avec votre gestionnaire de fichiers, extrayez son contenu, puis envoyez les fichiers extraits, et non le zip lui-même.

Dans ce cours, tous les fichiers du projet sont à la racine, c'est-à-dire au même niveau, sans sous-dossier. Le seul dossier est celui du fichier de compilation, dont le chemin complet est affiché ci-dessous. Si le téléphone refuse d'envoyer ce dossier caché, touchez Add file, puis Create new file, et tapez le chemin complet comme nom de fichier. Les barres obliques créent les dossiers automatiquement. Collez ensuite le contenu du fichier et enregistrez.""",
             ".github/workflows/build.yml"},
            {"Copier et coller le contenu d'un fichier",
"""
Il y a trois manières d'ajouter ou de remplacer un fichier dans votre dépôt.

La première est d'envoyer le fichier : touchez Add file, puis Upload files. La deuxième est de créer le fichier directement sur GitHub : touchez Add file, puis Create new file, tapez le nom du fichier en haut, collez le contenu dans la grande zone, puis touchez Commit changes.

La troisième manière sert à remplacer un fichier existant : quand Claude vous donne le code d'un fichier, copiez-le, ouvrez le fichier dans votre dépôt, touchez le crayon pour modifier, effacez l'ancien contenu, collez le nouveau et touchez Commit changes.

Attention : le nom du fichier doit être exactement le même, majuscules comprises. MainActivity.java n'est pas la même chose que mainactivity.java.""",
             ""},

            {"Exporter : télécharger votre dépôt",
"""
Exporter veut dire sortir vos fichiers de GitHub pour les garder sur votre téléphone ou les donner à quelqu'un. Sur la page principale du dépôt, touchez le bouton vert Code, puis Download ZIP. Vous obtenez un seul fichier zip qui contient tous les fichiers du projet.

C'est une excellente sauvegarde : faites-en une de temps en temps. Vous pouvez aussi la donner à Claude pour qu'il continue le travail là où vous vous êtes arrêté.

Pour récupérer un seul fichier, ouvrez-le dans le dépôt, puis copiez son contenu avec le bouton prévu à cet effet, souvent nommé Copy raw file.

Rappel : un zip ne se remet jamais tel quel dans un dépôt. Il faut d'abord l'extraire, puis envoyer les fichiers extraits.""",
             ""},

            {"Modifier ou supprimer un fichier",
"""
Pour modifier un fichier, ouvrez-le dans votre dépôt et touchez l'icône en forme de crayon. Changez le texte, puis touchez Commit changes. GitHub enregistre une nouvelle version, et l'ancienne reste dans l'historique.

Pour supprimer un fichier, ouvrez-le, touchez les trois points en haut à droite, puis Delete file, et validez par Commit changes.

Pour remplacer un fichier qui existe déjà, vous pouvez aussi le renvoyer avec Upload files, sous le même nom : il remplace l'ancien.

Chaque fois que vous validez, GitHub relance automatiquement la compilation. Si vous modifiez plusieurs fichiers, envoyez-les d'un seul coup quand c'est possible, pour éviter de lancer des compilations inutiles.""",
             ""},
        },

        // ───────────── MODULE 2 ─────────────
        {
            {"Le choix du langage : pourquoi Java",
"""
Pour créer une application Android, on peut utiliser deux langages principaux : Java et Kotlin. Dans cette formation, nous choisissons Java, pour trois raisons. Il existe énormément d'exemples en Java. Claude l'écrit très bien. Et sa structure est simple : un fichier correspond à une classe.

Ce choix est une instruction que vous donnez à Claude dès le début de chaque projet. Sans cette instruction, Claude pourrait choisir un autre langage ou une autre structure, et votre projet ne compilerait pas avec vos fichiers existants. Donnez donc toujours des consignes précises : le langage, l'emplacement des fichiers et la façon de construire l'interface.

Voici un exemple d'instruction complète, que vous pouvez copier au début de votre demande. Remplacez le nom du package par le vôtre.""",
"""
Crée une application Android en Java.
Pas de Kotlin, pas de XML pour les écrans :
construis l'interface en code Java.
Tous les fichiers sont à la racine du projet,
sans sous-dossier, sauf .github/workflows.
Package : bj.monappli
Compilation avec GitHub Actions (Gradle).
Donne-moi les fichiers complets, prêts à copier."""},

            {"Variables et types de données",
"""
Une variable est une boîte qui porte un nom et qui contient une valeur. En Java, il faut dire quel type de valeur la boîte contient. Le type String contient du texte. Le type int contient un nombre entier. Le type double contient un nombre à virgule. Le type boolean contient vrai ou faux.

Chaque instruction se termine par un point-virgule. Les accolades ouvrent et ferment les blocs de code. Java fait la différence entre majuscules et minuscules : Nom et nom sont deux choses différentes.""",
"""
String nom = "Koffi";
int age = 25;
double prix = 1500.5;
boolean inscrit = true;"""},

            {"Conditions et boucles",
"""
Une condition permet à l'application de prendre une décision. Le mot if signifie si, et le mot else signifie sinon. Par exemple : si l'âge est supérieur ou égal à dix-huit, afficher majeur, sinon afficher mineur.

Une boucle répète une action. La boucle for répète un nombre précis de fois. Elle sert par exemple à afficher une liste de dix clients, un par ligne. Dans notre application de formation, c'est une boucle for qui affiche les sept modules sur l'écran d'accueil.""",
"""
if (age >= 18) {
    message = "majeur";
} else {
    message = "mineur";
}

for (int i = 0; i < 10; i++) {
    // cette action se répète 10 fois
}"""},

            {"Méthodes et classes",
"""
Une méthode est un petit bloc de code qui porte un nom et qui fait un travail précis. On l'écrit une fois, puis on l'appelle autant de fois qu'on veut. Par exemple, une méthode qui calcule un total.

Une classe est un fichier qui regroupe des méthodes et des données autour d'un même sujet. Dans ce projet, la classe MainActivity gère l'écran d'accueil, la classe ModuleActivity gère l'écran d'un cours, et la classe Ui contient des outils pour dessiner des boutons et des cartes.

Exercice : demandez à Claude d'écrire une méthode qui calcule le prix total d'une commande, puis de vous l'expliquer ligne par ligne. Vous apprendrez en lisant le code que Claude vous donne.""",
"""
static int total(int prix, int quantite) {
    return prix * quantite;
}"""},
        },

        // ───────────── MODULE 3 ─────────────
        {
            {"Activités et écrans",
"""
Dans Android, chaque écran est une activité. Notre application a deux écrans : MainActivity, l'accueil, et ModuleActivity, qui affiche un cours. Chaque activité doit être déclarée dans le fichier AndroidManifest.xml, sinon l'application se ferme au démarrage. L'activité de départ porte une étiquette spéciale appelée LAUNCHER.

Quand l'écran s'ouvre, Android appelle la méthode onCreate. C'est là que l'on construit l'interface.""",
"""
<activity
    android:name=".ModuleActivity"
    android:exported="false" />"""},

            {"Boutons, textes et champs",
"""
Les éléments de base sont : TextView pour afficher du texte, Button pour un bouton, EditText pour un champ où l'utilisateur écrit, et LinearLayout pour les ranger l'un sous l'autre. ScrollView permet de faire défiler l'écran quand il y a beaucoup de contenu.

Dans ce projet, nous construisons l'interface directement en code Java, sans fichier de mise en page. L'avantage est que tout est visible dans un seul fichier, et Claude peut modifier un écran sans toucher au reste.""",
"""
EditText champ = new EditText(this);
champ.setHint("Votre nom");
Button b = new Button(this);
b.setText("Valider");
root.addView(champ);
root.addView(b);"""},

            {"Mise en page et couleurs",
"""
Les couleurs s'écrivent avec un code hexadécimal : un dièse suivi de six caractères. Pour garder une application cohérente, on range toutes les couleurs et tous les styles au même endroit. Ici, c'est le fichier Ui.java : il contient la couleur du fond, celle du texte, et des méthodes pour créer des cartes arrondies et des boutons.

Si vous voulez changer le look de toute l'application, demandez simplement à Claude : change la couleur principale en vert et arrondis davantage les cartes. Une seule modification dans Ui.java change tous les écrans.""",
""},

            {"Navigation entre les écrans",
"""
Pour passer d'un écran à un autre, on utilise un Intent. C'est un message qui dit à Android : ouvre cet écran. On peut y glisser une information, par exemple le numéro du module à afficher. C'est exactement ce que fait l'écran d'accueil quand vous touchez un module : il envoie le numéro, et l'écran du cours affiche le bon contenu.

Pour revenir en arrière, on appelle la méthode finish, qui ferme l'écran actuel.""",
"""
Intent it = new Intent(this, ModuleActivity.class);
it.putExtra("index", 2);
startActivity(it);"""},
        },

        // ───────────── MODULE 4 ─────────────
        {
            {"Qu'est-ce qu'une base de données ?",
"""
Une base de données est un grand classeur en ligne. Elle est organisée en tables. Une table ressemble à un tableau Excel : chaque colonne est une information, comme le nom ou le téléphone, et chaque ligne est un enregistrement, comme un client.

Sans base de données, une application oublie tout dès qu'on la ferme, et chaque téléphone a ses propres informations. Avec une base de données en ligne, tous les utilisateurs partagent les mêmes informations, et vous pouvez les consulter de n'importe où.""",
             ""},

            {"Démarrer un projet Supabase",
"""
Si vous disposez déjà d'un espace Supabase, ouvrez son tableau de bord et choisissez New project. Donnez un nom au projet et créez une base de données pour les informations de votre application.

Choisissez un mot de passe pour la base de données, gardez-le en lieu sûr et ne le mettez jamais dans le code de l'application. Choisissez la région la plus proche de vos utilisateurs, puis touchez Create. Attendez deux ou trois minutes que le projet démarre.

Cette étape prépare uniquement la base de données du projet. Les projets gratuits peuvent se mettre en pause après une période sans activité ; vous pouvez alors les réactiver depuis le tableau de bord.""",
             ""},

            {"Créer une table",
"""
Dans le menu de gauche, ouvrez Table Editor, puis touchez New table. Donnez-lui un nom, par exemple clients, en lettres minuscules et sans espace. Supabase ajoute déjà une colonne id, qui est le numéro unique de chaque ligne, et une colonne created_at, qui garde la date de création.

Ajoutez vos propres colonnes avec Add column : par exemple nom de type text, et telephone de type text. Gardez la sécurité par ligne, appelée Row Level Security, activée. Elle bloque tout accès tant qu'aucune règle n'est écrite. Configurez ces règles avec prudence avant de brancher l'application.

Vous pouvez aussi créer la table en une seule phrase, en la demandant à Claude une fois qu'il est connecté à Supabase, comme vous allez le voir maintenant.""",
             ""},

            {"Préparer une table Supabase avec Claude",
"""
Si un accès à Supabase est déjà configuré dans Claude, il peut aider à créer vos tables, écrire le code SQL, vérifier la sécurité et lire les données. Sinon, vous pouvez faire ces étapes dans le tableau de bord Supabase et demander à Claude de préparer le code à copier.

Relisez toujours ce que Claude veut modifier avant d'accepter, surtout si l'action supprime ou change des données. Pour apprendre, travaillez sur un projet de test plutôt que sur une base qui contient de vraies données de clients.""",
"""
Dans mon projet Supabase, crée une table
clients avec les colonnes nom et telephone.
Active la sécurité par ligne, propose des
règles simples et explique-moi chacune."""},
        },

        // ───────────── MODULE 5 ─────────────
        {
            {"Gérer les clics",
"""
Un bouton ne fait rien tant qu'on ne lui dit pas quoi faire. On lui attache un écouteur de clic, qui contient le code à exécuter quand l'utilisateur touche le bouton. Cela s'appelle un événement. Le clic, la saisie dans un champ et l'ouverture d'un écran sont tous des événements.""",
"""
bouton.setOnClickListener(v -> {
    texte.setText("Bonjour " + champ.getText());
});"""},

            {"Listes et formulaires",
"""
Un formulaire est un ensemble de champs avec un bouton Enregistrer. Une liste affiche plusieurs éléments du même type, comme des clients ou des produits. La façon la plus simple de faire une liste est de répéter une carte dans une boucle for, comme le fait notre écran d'accueil avec les modules.

Quand vous construisez un formulaire, pensez toujours à vérifier que les champs ne sont pas vides avant d'enregistrer, et à afficher un message clair si quelque chose manque.""",
"""
String nom = champ.getText().toString().trim();
if (nom.isEmpty()) {
    champ.setError("Entrez un nom");
    return;
}"""},

            {"Garder des données dans l'application",
"""
Pour garder une petite information même après la fermeture de l'application, comme un nom ou une option choisie, on utilise SharedPreferences. C'est un petit carnet privé à l'intérieur du téléphone. Notre application s'en sert pour retenir quels modules vous avez terminés.

Pour les informations importantes, ou partagées entre plusieurs personnes, on utilise la base de données Supabase.""",
"""
SharedPreferences sp =
    getSharedPreferences("app", MODE_PRIVATE);
sp.edit().putString("nom", "Koffi").apply();
String nom = sp.getString("nom", "");"""},

            {"Coder l'application avec Claude : la méthode",
"""
Voici la méthode qui fonctionne le mieux. Étape un : décrivez l'application en une ou deux phrases, avec son but et ses écrans. Étape deux : donnez les instructions techniques, en particulier le langage Java et la structure des fichiers, comme vous l'avez vu dans le module deux. Étape trois : demandez les fichiers complets, pas seulement des morceaux, pour éviter les erreurs de copier-coller.

Étape quatre : envoyez les fichiers sur GitHub. Étape cinq : lancez la compilation. Étape six : si une erreur rouge apparaît, copiez les dernières lignes d'erreur et envoyez-les à Claude avec la phrase : voici l'erreur de compilation, corrige-la. Ensuite, remplacez les fichiers modifiés et recommencez.

Pour modifier une application existante, envoyez à Claude le zip du projet, ou les fichiers concernés, et dites précisément ce que vous voulez changer. Un seul changement à la fois donne de meilleurs résultats. Gardez toujours une copie de la dernière version qui fonctionne. Voici un exemple de demande.""",
"""
Voici mon projet Android en Java (zip joint).
Ajoute un écran "Contact" avec un champ nom,
un champ message et un bouton Envoyer.
Garde la même structure : fichiers à la racine,
interface en code Java, même style (Ui.java).
Donne-moi uniquement les fichiers modifiés,
complets."""},
        },

        // ───────────── MODULE 6 ─────────────
        {
            {"Qu'est-ce que la compilation ?",
"""
Le téléphone ne comprend pas directement le code Java que vous écrivez. Il faut le traduire dans une forme qu'il sait exécuter : c'est la compilation. Le compilateur est le traducteur.

Sur un ordinateur, on utilise Android Studio pour cela. Dans cette formation, c'est GitHub qui s'en charge, sur ses propres machines, grâce à un robot appelé GitHub Actions. Vous lui laissez le travail, et il vous rend un fichier APK.

Si votre code contient une erreur, le robot s'arrête et vous montre où elle se trouve. C'est normal et fréquent : même les professionnels reçoivent des erreurs de compilation tous les jours. Nous verrons comment les lire et les corriger.""",
             ""},

            {"Le fichier de compilation GitHub Actions",
"""
GitHub Actions est un robot de GitHub qui compile votre application gratuitement. Il lit le fichier build.yml, installe Java et Gradle, puis fabrique l'APK. Vous n'avez besoin d'aucun ordinateur.

Pour que le robot réussisse, quatre fichiers doivent être présents à la racine : build.gradle, settings.gradle, gradle.properties et AndroidManifest.xml, en plus de vos fichiers Java. Si l'un d'eux manque, la compilation échoue.""",
             ""},

            {"Générer le fichier APK",
"""
Dans votre dépôt GitHub, ouvrez l'onglet Actions. Choisissez le workflow Build APK, touchez Run workflow, puis le bouton vert. Il démarre aussi tout seul chaque fois que vous enregistrez des fichiers.

Attendez quelques minutes. Une pastille jaune veut dire en cours, une pastille verte veut dire réussi, une pastille rouge veut dire échec. Quand c'est vert, ouvrez l'exécution et descendez en bas de la page, jusqu'à la section Artifacts. Touchez le nom indiqué dans le fichier build.yml pour télécharger un zip qui contient votre APK. GitHub vous demande d'être connecté pour ce téléchargement.""",
             ""},

            {"Installer et tester sur le téléphone",
"""
Extrayez le zip, puis touchez le fichier APK. Android vous demandera d'autoriser l'installation d'applications provenant de cette source : acceptez pour votre navigateur ou votre gestionnaire de fichiers. Le nom de ce réglage varie selon les téléphones, souvent Installer des applications inconnues.

Il s'agit d'un APK de test, appelé debug. Il est parfait pour essayer l'application et la partager avec quelques personnes. Testez chaque bouton et chaque écran, avec et sans internet. Notez ce qui ne va pas : vous le direz à Claude.

Pour une publication sur le Play Store, il faudra un APK signé en mode release, que Claude peut aussi vous aider à préparer.""",
             ""},

            {"Lire le journal de compilation",
"""
Chaque compilation laisse un journal, appelé log, qui raconte tout ce que le robot a fait, étape par étape.

Dans votre dépôt, touchez l'onglet Actions, puis la dernière exécution. Une pastille verte avec une coche veut dire que tout s'est bien passé. Une pastille rouge avec une croix veut dire qu'il y a eu une erreur. Une pastille jaune qui tourne veut dire que la compilation est encore en cours.

Touchez l'étape en rouge pour la déplier. Cherchez les lignes qui contiennent le mot error : elles indiquent le nom du fichier, le numéro de la ligne et la cause. Copiez ces lignes pour les envoyer à Claude dans la prochaine section.""",
             ""},

            {"Corriger les erreurs",
"""
Les erreurs font partie du métier, même pour les professionnels. Quand la pastille est rouge, ouvrez l'exécution, touchez l'étape qui a échoué, nommée Compiler l'APK, et regardez les dernières lignes. Les mots importants sont error, suivi du nom du fichier et du numéro de ligne.

Copiez ces lignes et envoyez-les à Claude. Les erreurs les plus fréquentes sont : un point-virgule oublié, un fichier qui n'a pas été envoyé sur GitHub, un nom de classe qui ne correspond pas au nom du fichier, ou une activité non déclarée dans le manifeste. Claude identifie la cause et vous donne le fichier corrigé.""",
             ""},
        },

        // ───────────── MODULE 7 ─────────────
        {
            {"Adresse et clé publique Supabase",
"""
Pour parler à Supabase, votre application a besoin de deux informations : l'adresse du projet, appelée Project URL, et une clé publique, appelée clé publishable ou clé anon selon l'âge du projet. Vous les trouvez dans Supabase, dans les paramètres du projet, section API. Si Claude est connecté à Supabase, vous pouvez aussi lui demander de vous les donner.

Règle de sécurité très importante : seule la clé publique peut être mise dans l'application. La clé secrète, appelée service role ou secret key, donne tous les pouvoirs sur votre base. Ne la mettez jamais dans l'application, ni sur GitHub, ni dans une conversation. N'importe qui peut ouvrir un APK et lire ce qu'il contient.

Pour que la protection reste solide, c'est la sécurité par ligne qui décide qui a le droit de lire ou d'écrire. Demandez à Claude de vérifier vos règles.""",
"""
static final String SUPABASE_URL =
    "https://xxxx.supabase.co";
static final String CLE =
    "sb_publishable_...";"""},

            {"Autoriser internet",
"""
Une application ne peut pas utiliser internet sans permission. Dans le manifeste, il faut la ligne INTERNET, qui est déjà présente dans ce projet.

De plus, tout appel réseau doit se faire dans un thread séparé : si on le fait dans l'écran principal, l'application se fige et Android la ferme. Une fois la réponse reçue, on revient sur l'écran avec runOnUiThread pour afficher le résultat.""",
"""
<uses-permission
    android:name="android.permission.INTERNET" />"""},

            {"Envoyer et lire des données",
"""
Supabase offre une adresse pour chaque table : l'adresse du projet, suivie de rest, v1, puis le nom de la table. Pour lire, on envoie une requête GET. Pour ajouter une ligne, on envoie une requête POST avec les données au format JSON. Dans les deux cas, on joint la clé publique dans deux en-têtes.

Vous n'avez pas à écrire ce code vous-même. Demandez à Claude : ajoute un formulaire qui enregistre le nom et le téléphone dans ma table clients, puis une liste qui affiche tous les clients. Il utilisera la méthode ci-dessous ou une variante.""",
"""
new Thread(() -> {
  try {
    URL u = new URL(SUPABASE_URL
        + "/rest/v1/clients?select=*");
    HttpURLConnection c =
        (HttpURLConnection) u.openConnection();
    c.setRequestProperty("apikey", CLE);
    c.setRequestProperty("Authorization",
        "Bearer " + CLE);
    BufferedReader r = new BufferedReader(
        new InputStreamReader(c.getInputStream()));
    StringBuilder sb = new StringBuilder();
    String l;
    while ((l = r.readLine()) != null) sb.append(l);
    String json = sb.toString();
    runOnUiThread(() -> afficher(json));
  } catch (Exception e) {
    runOnUiThread(() -> erreur(e.getMessage()));
  }
}).start();"""},

            {"Finaliser et publier",
"""
Avant de partager l'application, faites cette liste de contrôle. Toutes les fonctions marchent avec internet et sans internet. Aucune clé secrète n'est dans le code. Les règles de sécurité sont actives sur toutes les tables. L'icône et le nom de l'application sont bons. Le numéro de version est augmenté dans le fichier build.gradle.

Ensuite, compilez l'APK final, envoyez-le à vos premiers utilisateurs par WhatsApp ou par un lien de téléchargement, récoltez leurs retours, puis améliorez. Cette formation se concentre sur la création et le test de l'APK.

Félicitations : vous savez maintenant imaginer, coder, compiler, connecter et publier une application Android.""",
             ""},
        },
    };

    /**
     * COURS WEB : créer un site web et le publier gratuitement avec GitHub Pages.
     * Même format que BASE : { titre, texte lu en audio, exemple affiché }.
     */
    static final String[][] BONUS = {

        {"Qu'est-ce qu'un site web ?",
"""
Un site web est un ensemble de pages que l'on ouvre avec le navigateur du téléphone ou de l'ordinateur, comme Chrome. Contrairement à une application, il n'y a rien à installer : il suffit de connaître l'adresse du site.

Un site est composé de fichiers rangés sur un serveur, c'est-à-dire un ordinateur toujours allumé. Quand quelqu'un tape votre adresse, le serveur envoie vos fichiers à son navigateur, qui les affiche. Mettre ses fichiers sur ce serveur, pour que tout le monde puisse les voir, s'appelle déployer, ou publier, le site.

Bonne nouvelle : GitHub, que vous connaissez déjà, offre un service gratuit pour cela. Il s'appelle GitHub Pages. Dans ce cours, vous allez créer une page pour votre activité, puis la publier avec une adresse que vous pourrez partager sur WhatsApp.""",
         ""},

        {"HTML, CSS et JavaScript",
"""
Toutes les pages web reposent sur trois langages, qui travaillent ensemble.

Le premier est HTML. Il construit la structure de la page : les titres, les paragraphes, les images, les liens. On peut le comparer aux murs d'une maison.

Le deuxième est CSS. Il s'occupe de l'apparence : les couleurs, les tailles, les espaces. C'est la peinture et la décoration de la maison.

Le troisième est JavaScript. Il rend la page vivante : un menu qui s'ouvre, un calcul, un message qui apparaît quand on touche un bouton. C'est l'électricité de la maison.

Pour un premier site, HTML et un peu de CSS suffisent largement. Et comme pour l'application, vous pouvez demander à Claude d'écrire ces fichiers pour vous.""",
         "HTML  → la structure   (titres, textes, images)\nCSS   → l'apparence    (couleurs, tailles)\nJS    → le comportement (clics, calculs)"},

        {"Créer votre première page",
"""
Une page web est un simple fichier texte. La page d'accueil de votre site doit s'appeler index.html, en minuscules et sans espace. C'est ce nom précis que GitHub Pages cherche et affiche en premier.

Le code est écrit avec des balises, entre les signes plus petit que et plus grand que. La plupart des balises s'ouvrent et se ferment. La balise h1 donne le grand titre. La balise p écrit un paragraphe. Tout ce qui doit être visible se trouve entre body et la fermeture de body. Le titre de l'onglet se règle avec la balise title. Et la ligne meta charset UTF-8 permet d'afficher correctement les accents.

L'exemple affiché à l'écran est une page complète. Vous pouvez la copier telle quelle dans un fichier index.html, en remplaçant le nom et le texte par les vôtres.""",
         """
<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8">
  <title>Ma boutique</title>
</head>
<body>
  <h1>Bienvenue à Ma boutique</h1>
  <p>Vente de vêtements à Cotonou.</p>
</body>
</html>"""},

        {"Mettre en forme avec CSS",
"""
Une page sans mise en forme est blanche et austère. Avec CSS, vous choisissez les couleurs et la présentation.

Une règle CSS a toujours la même forme : le nom de l'élément à décorer, puis des accolades, et dans les accolades une liste de réglages. Chaque réglage donne un nom, deux points, une valeur, et se termine par un point-virgule, exactement comme en Java. Les couleurs s'écrivent comme dans l'application : un dièse suivi de six caractères.

Pour un petit site, on place ces règles dans une balise style, à l'intérieur de la balise head. L'exemple affiché colore le fond, change la couleur du titre et crée un bouton vert aux coins arrondis.""",
         """
<style>
  body {
    font-family: Arial, sans-serif;
    background: #FFF8E1;
    color: #2B2A26;
    margin: 0;
    padding: 20px;
  }
  h1 { color: #2F6B4B; }
  .bouton {
    display: inline-block;
    background: #3E9B5F;
    color: white;
    padding: 12px 20px;
    border-radius: 12px;
    text-decoration: none;
  }
</style>"""},

        {"Liens, images et adaptation au téléphone",
"""
Presque tous vos visiteurs viendront depuis un téléphone. Il faut donc ajouter dans la balise head une ligne spéciale, appelée meta viewport, qui dit au navigateur d'adapter la page à la largeur de l'écran. Sans elle, le site paraît minuscule.

Un lien se crée avec la balise a, et son adresse se met dans le réglage href. Pour inviter les visiteurs à vous écrire, créez un lien WhatsApp qui commence par wa.me, suivi de l'indicatif du pays et de votre numéro, sans espace et sans le signe plus. Pour le Bénin, cela donne deux deux neuf, suivi du numéro.

Pour afficher une photo, utilisez la balise img. Attention : la photo doit être envoyée dans le même dépôt que la page, avec exactement le même nom de fichier. Et si une photo est trop large, le réglage max-width à cent pour cent la garde dans l'écran.""",
         """
<meta name="viewport" content="width=device-width, initial-scale=1">

<img src="photo.jpg" alt="Nos produits" style="max-width:100%">

<a class="bouton" href="https://wa.me/229XXXXXXXX">
  Commander sur WhatsApp
</a>"""},

        {"Créer le dépôt de votre site",
"""
Votre site a besoin de son propre dépôt, différent de celui de l'application. Dans GitHub, touchez le signe plus, puis New repository. Donnez un nom sans espace, par exemple ma-boutique-site.

Une règle très importante : avec l'offre gratuite de GitHub Pages, le dépôt du site doit être public. Choisissez donc Public, et non Private comme pour l'application. Cochez aussi Add a README file, puis touchez Create repository.

Comme tout le monde peut lire un dépôt public, n'y mettez jamais de clé secrète, ni de mot de passe, ni d'information privée. Un site ne contient que ce que vous acceptez de montrer à tout le monde.

Ensuite, touchez Add file, puis Create new file. Écrivez le nom index.html, collez le code de votre page, et touchez Commit changes. Pour envoyer une photo, utilisez Add file, puis Upload files, comme au jour 3.""",
         "Nom du dépôt : ma-boutique-site\nType : Public\n☑ Add a README file\n\nFichiers à la racine :\n  index.html\n  photo.jpg"},

        {"Publier avec GitHub Pages",
"""
Voici le moment de publier. Ouvrez votre dépôt, puis touchez Settings. Dans le menu, cherchez Pages. Si vous ne voyez pas ce menu sur votre téléphone, passez votre navigateur en mode ordinateur.

Dans la partie Build and deployment, à la ligne Source, choisissez Deploy from a branch. Plus bas, choisissez la branche main et le dossier slash root, puis touchez Save.

Attendez une à deux minutes, puis rechargez la page. Un message apparaît en haut : Your site is live at, suivi de l'adresse de votre site. Elle ressemble à votre nom d'utilisateur, point github point io, puis slash, puis le nom du dépôt. Vous pouvez aussi suivre la publication dans l'onglet Actions : une pastille verte veut dire que c'est en ligne.

Touchez l'adresse : votre site s'ouvre. Envoyez-la à un ami par WhatsApp pour vérifier qu'il la voit aussi.""",
         "Settings → Pages\nSource : Deploy from a branch\nBranch : main    Dossier : / (root)\n→ Save\n\nAdresse du site :\nhttps://kofi2026.github.io/ma-boutique-site/"},

        {"Modifier le site et le faire créer par Claude",
"""
Un site n'est jamais fini. Pour le modifier, ouvrez le fichier index.html dans votre dépôt, touchez le crayon, changez le texte, puis touchez Commit changes. GitHub Pages republie tout seul, en général après une à deux minutes. Si vous voyez encore l'ancienne version, rechargez la page.

Vous pouvez aussi demander à Claude de créer un site complet : une page d'accueil, une page de contact, des couleurs, plusieurs sections. Utilisez la même méthode que pour l'application : décrivez votre activité, demandez les fichiers complets, envoyez-les sur GitHub, vérifiez, puis corrigez avec Claude si besoin.

Dernier conseil : demandez toujours à Claude une page qui s'adapte au téléphone, et ne lui donnez jamais de clé secrète.""",
         "Crée un site d'une page pour mon activité : [décris ton activité].\nCouleurs : vert et jaune.\nLe site doit s'adapter au téléphone.\nAjoute un bouton WhatsApp vers le numéro 229XXXXXXXX.\nDonne-moi le fichier index.html complet."},

        {"Exemple du bonus",
"Voici une liste de contrôle pour votre site. Cochez chaque ligne seulement si vous l'avez testée vous-même, puis envoyez l'adresse du site à vos proches.",
         "✔ index.html est à la racine du dépôt\n✔ Le dépôt est Public\n✔ Pages : Deploy from a branch, main, / (root)\n✔ Le site s'ouvre sur un deuxième téléphone\n✔ Le bouton WhatsApp fonctionne\n✔ Aucune clé secrète dans les fichiers"},

        {"Félicitations, développeur web 🌐",
"""
Bravo ! Vous avez terminé le cours de création de site web. Vous savez maintenant créer une page web avec HTML et CSS, la rendre agréable sur téléphone, créer un dépôt public, l'activer avec GitHub Pages et partager l'adresse de votre site.

Avec la formation principale, vous pouvez à la fois construire une application Android et lui offrir un site vitrine, gratuitement. Passez maintenant le quiz facultatif de cinq questions pour vérifier vos connaissances. Ensuite, continuez à pratiquer avec vos propres idées. À bientôt !""",
         ""},
    };

    /** Cours des 15 jours (+ examen, + bonus) : sections du jour + exemple du jour + « À demain ». */
    static final String[][][] COURS = construire();

    private static String[][][] construire() {
        int n = Programme.TITRES.length;
        // 15 jours + index 15 (examen final : pas de cours) + index 16 (cours web)
        String[][][] r = new String[n + 2][][];
        for (int j = 0; j < n; j++) {
            int[] idx = Programme.JOUR_SECTIONS[j];
            String[][] mod = BASE[Programme.JOUR_MODULE[j]];
            String[][] jour = new String[idx.length + 2][];
            for (int k = 0; k < idx.length; k++) jour[k] = mod[idx[k]];
            jour[idx.length] = new String[]{"Exemple du jour",
                    Programme.EXEMPLES[j][0], Programme.EXEMPLES[j][1]};
            jour[idx.length + 1] = new String[]{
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
