package bj.sebpay.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.WindowManager;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Écran d'un jour de formation : cours détaillé + lecteur audio en français (synthèse vocale du téléphone). */
public class ModuleActivity extends Activity {

    private static final float[] VITESSES = {0.8f, 1.0f, 1.25f};
    private static final String[] VITESSES_TXT = {"Lent", "Normal", "Rapide"};
    private static final String MSG_VOIX =
            "La voix française n'est pas installée. Ouvrez Paramètres › Synthèse vocale "
                    + "(ou Langue et saisie) › Moteur Google › Installer les données vocales, "
                    + "puis choisissez le français.";

    private int module;
    private String[][] sections;
    private ScrollView scroll;
    private LinearLayout[] cartes;
    private TextView etat;
    private Button btnLire;
    private Button btnVitesse;
    private Button btnFin;
    private Button btnSuivant;
    private TextView[] cercles;
    private TextView compteur;
    private LinearLayout pointsBox;
    private int couleurUnite;
    private int texteUnite;

    private TextToSpeech tts;
    private boolean ttsPret = false;
    private boolean lecture = false;
    private int courant = 0;
    private int generation = 0;
    private int iVitesse = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int i = getIntent().getIntExtra("index", 0);
        // 0..14 = les 15 jours, 16 = cours web (l'index 15 est l'examen : il n'a pas de cours)
        if (i < 0 || i >= Modules.NB_TOTAL || i == Modules.EXAMEN) i = 0;
        if (i == Modules.BONUS) {
            // « Créer et publier un site web » est une formation payante à part.
            AccesPayant.verifier(this, AccesPayant.WEB, () -> construire(Modules.BONUS));
            return;
        }
        if (!Modules.debloque(this, i)) {
            Toast.makeText(this, "Jour verrouillé : réussissez d'abord l'évaluation du jour " + i + ".",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        // Le texte des leçons n'est pas dans l'application : on le charge d'abord auprès du serveur.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        chargerPuisConstruire(i);
    }

    private void chargerPuisConstruire(final int i) {
        if (CoursEnLigne.dejaCharge(i)) {
            construire(i);
            return;
        }
        TextView attente = Ui.text(this, "📡 Chargement du cours…", 16, Ui.TEXTE, true);
        attente.setGravity(Gravity.CENTER);
        attente.setPadding(0, Ui.dp(this, 80), 0, 0);
        setContentView(attente);
        new Thread(() -> {
            try {
                CoursEnLigne.charger(this, i);
                runOnUiThread(() -> construire(i));
            } catch (Exception e) {
                final String msg = e.getMessage();
                runOnUiThread(() -> {
                    Toast.makeText(this, "Impossible de charger ce cours : " + msg
                            + ". Vérifiez votre connexion puis réessayez.", Toast.LENGTH_LONG).show();
                    attente.setText("⚠️ Échec du chargement. Touchez pour réessayer.");
                    attente.setOnClickListener(v -> chargerPuisConstruire(i));
                });
            }
        }).start();
    }

    private void construire(int i) {
        module = i;
        sections = module < Cours.COURS.length ? Cours.COURS[module] : new String[0][];

        // Écran = contenu qui défile + barre audio fixe en bas
        LinearLayout ecran = new LinearLayout(this);
        ecran.setOrientation(LinearLayout.VERTICAL);
        ecran.setBackgroundColor(Ui.FOND);

        scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 32), p, p);
        scroll.addView(root);

        couleurUnite = Ui.UNITES[module % Ui.UNITES.length];
        texteUnite = Ui.texteSur(couleurUnite);

        // Retour
        TextView retour = Ui.text(this, "←  Accueil", 15, Ui.TEXTE, true);
        retour.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 12), Ui.dp(this, 12));
        retour.setOnClickListener(v -> finish());
        root.addView(retour);

        // Administrateur : ajouter une capture avec son titre ; l'app la range dans la bonne section
        Button captureAdmin = Ui.pill(this, "📷 Ajouter une capture (administrateur)", Ui.VERT_FONCE,
                Color.WHITE, v -> ajouterCapture());
        Schema.adminVisible(captureAdmin);
        root.addView(captureAdmin);

        // En-tête coloré de l'unité
        LinearLayout head = Ui.card(this, couleurUnite);
        LinearLayout rangee = new LinearLayout(this);
        rangee.setOrientation(LinearLayout.HORIZONTAL);
        rangee.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(Ui.text(this, module == Modules.BONUS ? "🌐 Cours web"
                        : "Jour " + (module + 1) + " / " + Modules.TITRES.length,
                12, texteUnite, true));
        TextView titre = Ui.text(this, Modules.titre(module), 22, texteUnite, true);
        titre.setPadding(0, Ui.dp(this, 4), 0, 0);
        col.addView(titre);
        compteur = Ui.text(this, "", 13, texteUnite, true);
        compteur.setPadding(0, Ui.dp(this, 8), 0, 0);
        col.addView(compteur);
        pointsBox = new LinearLayout(this);
        pointsBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(pointsBox);
        rangee.addView(col);
        rangee.addView(Ui.pastille(this, Modules.icone(module), 76, Ui.alpha(Color.WHITE, 90), 12));
        head.addView(rangee);
        root.addView(head);

        // Au programme
        LinearLayout prog = Ui.card(this, Color.WHITE);
        prog.addView(Ui.text(this, "📋 Au programme", 15, Ui.VERT_FONCE, true));
        TextView pt = Ui.text(this, Modules.details(module), 15, Ui.TEXTE, false);
        pt.setLineSpacing(0, 1.3f);
        pt.setPadding(0, Ui.dp(this, 6), 0, 0);
        prog.addView(pt);
        root.addView(prog);

        TextView astuce = Ui.text(this,
                "🔊 Touchez ▶ Écouter en bas, ou touchez une section pour l'écouter à partir de là. "
                        + "Le rond à gauche devient ✓ quand la section est terminée.",
                13, Ui.GRIS, false);
        astuce.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 10));
        root.addView(astuce);

        // Sections du cours
        cartes = new LinearLayout[sections.length];
        cercles = new TextView[sections.length];
        for (int s = 0; s < sections.length; s++) {
            final int index = s;
            LinearLayout c = Ui.card(this, Color.WHITE);
            LinearLayout ligne = new LinearLayout(this);
            ligne.setOrientation(LinearLayout.HORIZONTAL);

            TextView cer = Ui.text(this, "", 14, Ui.TEXTE, true);
            cer.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34));
            clp.setMargins(0, 0, Ui.dp(this, 12), 0);
            cer.setLayoutParams(clp);
            cer.setOnClickListener(v -> {
                Modules.marquerSection(this, module, index, !Modules.sectionFaite(this, module, index));
                majCercle(index);
                majEntete();
                verifierModule();
            });
            cercles[s] = cer;
            ligne.addView(cer);

            LinearLayout corps = new LinearLayout(this);
            corps.setOrientation(LinearLayout.VERTICAL);
            corps.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            corps.addView(Ui.text(this, sections[s][0], 17, Ui.VERT_FONCE, true));

            TextView t = Ui.text(this, sections[s][1], 16, Ui.TEXTE, false);
            t.setLineSpacing(0, 1.4f);
            t.setPadding(0, Ui.dp(this, 8), 0, 0);
            corps.addView(t);

            // Illustration animée + vidéo
            LinearLayout sch = Schema.creer(this, sections[s][0], couleurUnite);
            if (sch != null) corps.addView(sch);

            if (!sections[s][2].isEmpty()) {
                TextView k = Ui.text(this, sections[s][2], 13, Color.parseColor("#263238"), false);
                k.setTypeface(Typeface.MONOSPACE);
                k.setTextIsSelectable(true);
                int q = Ui.dp(this, 12);
                k.setPadding(q, q, q, q);
                k.setBackground(Ui.forme(this, Color.parseColor("#F4EFE0"), 0, 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, Ui.dp(this, 10), 0, 0);
                k.setLayoutParams(lp);
                corps.addView(k);
            }
            ligne.addView(corps);
            c.addView(ligne);
            c.setOnClickListener(v -> lire(index));
            cartes[s] = c;
            root.addView(c);
            majCercle(s);
        }
        majEntete();

        // Évaluation de fin de jour
        String regle = module == Modules.BONUS
                ? "🌐 Quiz du cours web (facultatif) : au moins " + Modules.seuil(module) + "/20 pour le valider."
                : module + 1 >= Modules.TITRES.length
                ? "📝 Évaluation du jour : il faut au moins " + Modules.MOYENNE + "/20 pour débloquer l'examen final."
                : "📝 Évaluation du jour : il faut au moins " + Modules.MOYENNE + "/20 pour débloquer le jour suivant.";
        TextView info = Ui.text(this, regle, 13, Ui.GRIS, false);
        info.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), 0, Ui.dp(this, 4));
        root.addView(info);

        btnFin = Ui.button(this, texteFin(), Ui.VERT, v -> ouvrirEvaluation());
        root.addView(btnFin);

        if (module < Modules.TITRES.length) {
            btnSuivant = Ui.button(this, texteSuivant(), Ui.VERT_FONCE, v -> {
                if (!Modules.reussi(this, module)) {
                    Toast.makeText(this, "Réussissez d'abord l'évaluation (" + Modules.MOYENNE
                            + "/20 minimum).", Toast.LENGTH_LONG).show();
                    return;
                }
                if (module + 1 >= Modules.TITRES.length) {
                    // Jour 15 réussi : on passe à l'examen final
                    Intent ex = new Intent(this, EvaluationActivity.class);
                    ex.putExtra("index", Modules.EXAMEN);
                    startActivity(ex);
                    return;
                }
                Intent it = new Intent(this, ModuleActivity.class);
                it.putExtra("index", module + 1);
                startActivity(it);
                finish();
            });
            root.addView(btnSuivant);
        }
        root.addView(Ui.button(this, "Contacter le formateur", Ui.OLIVE,
                v -> Toast.makeText(this, "Lien de contact non configuré.", Toast.LENGTH_LONG).show()));

        ecran.addView(scroll);
        ecran.addView(creerBarreAudio());
        setContentView(ecran);

        initVoix();
    }

    // ───────────────────────── Barre audio ─────────────────────────

    private LinearLayout creerBarreAudio() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(Color.WHITE);
        bar.setElevation(Ui.dp(this, 8));
        int p = Ui.dp(this, 10);
        bar.setPadding(p, p, p, p);

        etat = Ui.text(this, "🎧 Cours audio en français", 13, Ui.GRIS, false);
        etat.setGravity(Gravity.CENTER);
        bar.addView(etat);

        LinearLayout ligne = new LinearLayout(this);
        ligne.setOrientation(LinearLayout.HORIZONTAL);

        Button prec = bouton("⏮", Ui.OLIVE, 1f, v -> aller(-1));
        btnLire = bouton("▶ Écouter", Ui.VERT_FONCE, 2.4f, v -> basculer());
        Button suiv = bouton("⏭", Ui.OLIVE, 1f, v -> aller(1));
        btnVitesse = bouton(VITESSES_TXT[iVitesse], Ui.ORANGE, 1.6f, v -> changerVitesse());

        ligne.addView(prec);
        ligne.addView(btnLire);
        ligne.addView(suiv);
        ligne.addView(btnVitesse);
        bar.addView(ligne);
        return bar;
    }

    private Button bouton(String label, int couleur, float poids, View.OnClickListener l) {
        Button b = Ui.button(this, label, couleur, l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), poids);
        lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3), 0);
        b.setLayoutParams(lp);
        b.setTextSize(14);
        b.setPadding(0, 0, 0, 0);
        return b;
    }

    private void majCercle(int s) {
        boolean fait = Modules.sectionFaite(this, module, s);
        cercles[s].setText(fait ? "✓" : String.valueOf(s + 1));
        cercles[s].setTextColor(fait ? Color.WHITE : Ui.TEXTE);
        Ui.rond(cercles[s], fait ? Ui.VERT : Ui.JAUNE_CLAIR);
    }

    private void majEntete() {
        int total = sections.length;
        int faits = Modules.sectionsFaites(this, module);
        compteur.setText("Sections " + faits + "/" + total);
        pointsBox.removeAllViews();
        pointsBox.addView(Ui.points(this, faits, total, texteUnite, Ui.alpha(texteUnite, 80)));
    }

    /** Quand toutes les sections sont faites, le module est marqué terminé. */
    private void verifierModule() {
        majBas();
    }

    private void ouvrirEvaluation() {
        Intent it = new Intent(this, EvaluationActivity.class);
        it.putExtra("index", module);
        startActivity(it);
    }

    private void majBas() {
        if (btnFin != null) btnFin.setText(texteFin());
        if (btnSuivant != null) btnSuivant.setText(texteSuivant());
    }

    private String texteSuivant() {
        boolean versExamen = module + 1 >= Modules.TITRES.length;
        if (Modules.reussi(this, module)) return versExamen ? "🎓 Passer l'examen final →" : "Jour suivant →";
        return versExamen ? "🔒 Examen final (évaluation à réussir)" : "🔒 Jour suivant (évaluation à réussir)";
    }

    @Override
    protected void onResume() {
        super.onResume();
        majBas();
        verifierAdmin();
    }

    // ── Captures d'écran : l'administrateur ajoute des images aux sections ──
    private static final int REQ_IMAGE = 4201;
    private static boolean verifAdmin = false;
    private Consumer<Uri> imageChoisie;

    /** Demande au serveur si le compte est administrateur (une seule fois), puis montre les boutons d'ajout. */
    private void verifierAdmin() {
        if (Schema.estAdmin != null || verifAdmin) return;
        verifAdmin = true;
        new Thread(() -> {
            boolean admin = false;
            try {
                admin = "admin".equals(new Api(this).me());
            } catch (Exception ignore) {
                // pas connecté : simple lecteur
            }
            final boolean a = admin;
            verifAdmin = false;
            runOnUiThread(() -> Schema.afficherAdmin(a));
        }).start();
    }

    /** 1) l'administrateur écrit le titre, 2) choisit l'image, 3) l'app trouve la section et l'y ajoute. */
    private void ajouterCapture() {
        final EditText champ = new EditText(this);
        champ.setHint("Ex : Créer un dépôt GitHub");
        champ.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("Titre de la capture")
                .setMessage("L'application cherche la partie du cours qui correspond à ce titre et y place la capture.")
                .setView(champ)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Choisir l'image", (d, w) -> {
                    final String t = champ.getText().toString().trim();
                    if (t.length() < 3) {
                        Toast.makeText(this, "Écrivez un titre (3 lettres au moins).", Toast.LENGTH_LONG).show();
                        return;
                    }
                    choisirImage(uri -> traiterCapture(t, uri));
                })
                .show();
    }

    private void traiterCapture(final String titreCapture, final Uri uri) {
        Toast.makeText(this, "Préparation de la capture…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                final String b64 = Photo.encoder(getContentResolver(), uri);
                final List<Classeur.Choix> choix = Classeur.chercher(titreCapture);
                runOnUiThread(() -> decider(titreCapture, b64, choix));
            } catch (Exception e) {
                final String msg = e.getMessage();
                runOnUiThread(() -> Toast.makeText(this, "Échec : " + msg, Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void decider(final String titreCapture, final String b64, final List<Classeur.Choix> choix) {
        if (choix.isEmpty()) {
            Toast.makeText(this, "Aucune partie du cours ne correspond à ce titre. Essayez avec d'autres mots.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (Classeur.sur(choix)) {
            envoyerCapture(titreCapture, b64, choix.get(0));
            return;
        }
        // Plusieurs possibilités : l'administrateur choisit
        String[] noms = new String[choix.size()];
        for (int i = 0; i < noms.length; i++) noms[i] = choix.get(i).libelle();
        new AlertDialog.Builder(this)
                .setTitle("Où placer cette capture ?")
                .setItems(noms, (d, w) -> envoyerCapture(titreCapture, b64, choix.get(w)))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void envoyerCapture(final String titreCapture, final String b64, final Classeur.Choix ch) {
        new Thread(() -> {
            try {
                new Api(this).addFormationCapture(ch.titreSection, titreCapture, b64);
                runOnUiThread(() -> {
                    Schema.rafraichir(this, ch.titreSection);
                    Toast.makeText(this, "Capture ajoutée dans : " + ch.libelle(), Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                final String msg = e.getMessage();
                runOnUiThread(() -> Toast.makeText(this, "Échec : " + msg, Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    void choisirImage(Consumer<Uri> cb) {
        imageChoisie = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "Choisir la capture d'écran"), REQ_IMAGE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Aucune application pour choisir une image.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMAGE && res == RESULT_OK && data != null && data.getData() != null && imageChoisie != null) {
            Consumer<Uri> cb = imageChoisie;
            imageChoisie = null;
            cb.accept(data.getData());
        }
    }

    private void terminerSection(int s) {
        Modules.marquerSection(this, module, s, true);
        majCercle(s);
        majEntete();
        verifierModule();
    }

    private String texteFin() {
        int note = Modules.note(this, module);
        if (module == Modules.BONUS) {
            if (Modules.reussi(this, module)) return "🏅 Quiz du cours web validé : " + note + "/20 (refaire)";
            if (note >= 0) return "📝 Repasser le quiz web (meilleure note : " + note + "/20)";
            return "📝 Passer le quiz web (facultatif)";
        }
        if (Modules.reussi(this, module)) return "✅ Évaluation réussie : " + note + "/20 (refaire)";
        if (note >= 0) return "📝 Repasser l'évaluation (meilleure note : " + note + "/20)";
        return "📝 Passer l'évaluation du jour";
    }

    // ───────────────────────── Synthèse vocale ─────────────────────────

    private void initVoix() {
        tts = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS) {
                etat.setText("Voix indisponible sur ce téléphone");
                return;
            }
            int r = tts.setLanguage(Locale.FRENCH);
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                etat.setText("⚠️ Voix française à installer");
                return;
            }
            tts.setSpeechRate(VITESSES[iVitesse]);
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String id) {
                }

                @Override
                public void onDone(String id) {
                    // Seul le dernier morceau d'une section s'appelle "fin<génération>_<section>"
                    if (id == null || !id.startsWith("fin")) return;
                    try {
                        String[] part = id.substring(3).split("_");
                        final int g = Integer.parseInt(part[0]);
                        final int s = Integer.parseInt(part[1]);
                        runOnUiThread(() -> sectionSuivante(g, s));
                    } catch (Exception ignored) {
                    }
                }

                @Override
                public void onError(String id) {
                    runOnUiThread(() -> {
                        if (lecture) pause("⚠️ Erreur de lecture audio");
                    });
                }
            });
            ttsPret = true;
        });
    }

    private void basculer() {
        if (lecture) pause("⏸ Pause — la lecture reprendra au début de la section");
        else lire(courant);
    }

    private void lire(int debut) {
        if (sections.length == 0) return;
        if (!ttsPret) {
            etat.setText(MSG_VOIX);
            Toast.makeText(this, "Voix française non prête", Toast.LENGTH_SHORT).show();
            try {
                startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA));
            } catch (Exception ignored) {
            }
            return;
        }
        tts.stop();
        generation++;
        lecture = true;
        btnLire.setText("⏸ Pause");
        parler(debut);
    }

    private void pause(String message) {
        lecture = false;
        generation++;
        if (tts != null) tts.stop();
        btnLire.setText("▶ Écouter");
        etat.setText(message);
    }

    private void parler(int s) {
        courant = s;
        surligner(s);
        etat.setText("🔊 " + (s + 1) + "/" + sections.length + " — " + sections[s][0]);

        String texte = sections[s][0] + ".\n\n" + sections[s][1];
        if (!sections[s][2].isEmpty()) {
            texte += "\n\nUn exemple de code est affiché à l'écran.";
        }
        List<String> morceaux = decouper(prononcer(texte));
        for (int k = 0; k < morceaux.size(); k++) {
            boolean dernier = (k == morceaux.size() - 1);
            String id = dernier ? "fin" + generation + "_" + s
                    : "p" + generation + "_" + s + "_" + k;
            tts.speak(morceaux.get(k), TextToSpeech.QUEUE_ADD, null, id);
        }
    }

    private void sectionSuivante(int g, int s) {
        if (g != generation || !lecture) return;
        terminerSection(s);
        if (s + 1 < sections.length) {
            parler(s + 1);
        } else {
            lecture = false;
            btnLire.setText("▶ Écouter");
            courant = 0;
            etat.setText(module == Modules.BONUS ? "✅ Fin du cours web — bravo !"
                    : "✅ Fin du cours du jour — à demain !");
        }
    }

    private void aller(int delta) {
        int n = courant + delta;
        if (n < 0 || n >= sections.length) return;
        if (lecture) {
            lire(n);
        } else {
            courant = n;
            surligner(n);
            etat.setText("Section " + (n + 1) + "/" + sections.length + " prête — touchez ▶ Écouter");
        }
    }

    private void changerVitesse() {
        iVitesse = (iVitesse + 1) % VITESSES.length;
        btnVitesse.setText(VITESSES_TXT[iVitesse]);
        if (tts != null) tts.setSpeechRate(VITESSES[iVitesse]);
        if (lecture) lire(courant);
    }

    private void surligner(int s) {
        for (int i = 0; i < cartes.length; i++) {
            if (i == s) Ui.fond(cartes[i], Ui.JAUNE_CLAIR, Ui.ORANGE);
            else Ui.fond(cartes[i], Color.WHITE, Ui.BORDURE);
        }
        final int y = Math.max(0, cartes[s].getTop() - Ui.dp(this, 8));
        scroll.post(() -> scroll.smoothScrollTo(0, y));
    }

    /** Adapte le texte pour que la voix le lise naturellement en français. */
    private static String prononcer(String t) {
        t = t.replace("Supabase", "Soupabèze")
                .replace("GitHub", "Guitheub")
                .replace("_", " ");
        // "github.com", "Ui.java", ".apk" → "… point …"
        t = t.replaceAll("(?<=[\\p{L}\\p{N}])\\.(?=\\p{Ll})", " point ");
        t = t.replaceAll("(^|\\s)\\.(?=\\p{Ll})", "$1point ");
        return t;
    }

    /** Un morceau par paragraphe (pauses naturelles), coupé si trop long. */
    private static List<String> decouper(String t) {
        List<String> res = new ArrayList<>();
        for (String para : t.split("\n\n")) {
            String rest = para.trim();
            while (rest.length() > 1500) {
                int cut = rest.lastIndexOf(". ", 1500);
                if (cut < 0) cut = rest.lastIndexOf(' ', 1500);
                if (cut < 0) cut = 1499;
                res.add(rest.substring(0, cut + 1).trim());
                rest = rest.substring(cut + 1).trim();
            }
            if (!rest.isEmpty()) res.add(rest);
        }
        return res;
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (lecture) pause("⏸ Pause");
    }

    @Override
    protected void onDestroy() {
        Schema.reset();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
