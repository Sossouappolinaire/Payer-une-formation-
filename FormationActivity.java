package bj.sebpay.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Accueil de la formation Android ; l'accès est contrôlé côté serveur à chaque ouverture. */
public class FormationActivity extends Activity {
    private boolean accessReady;
    private boolean checkingAccess;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        verifierAcces();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accessReady) verifierAcces();
    }

    private void verifierAcces() {
        if (checkingAccess) return;
        checkingAccess = true;
        TextView attente = Ui.text(this, "Vérification de votre paiement…", 16, Ui.GRIS, true);
        attente.setGravity(Gravity.CENTER);
        setContentView(attente);
        new Thread(() -> {
            boolean payee = false;
            String erreur = null;
            try {
                payee = new Api(this).hasTrainingAccess("android_programming");
            } catch (Exception e) {
                erreur = "Impossible de vérifier l'accès. Vérifiez votre connexion puis réessayez.";
            }
            final boolean autorisee = payee;
            final String message = erreur;
            runOnUiThread(() -> {
                checkingAccess = false;
                if (!autorisee) {
                    accessReady = false;
                    Toast.makeText(this, message != null ? message
                            : "Formation verrouillée : le paiement n'est pas confirmé.",
                            Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                if (!accessReady) Modules.toucherSerie(this);
                accessReady = true;
                afficherAccueil();
            });
        }).start();
    }

    private void afficherAccueil() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.FOND);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 18);
        root.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 28));
        scroll.addView(root);

        root.addView(Ui.pastille(this, "🎓", 64, Ui.JAUNE, 0), marge(0, 12));
        root.addView(Ui.text(this, "Formation Android", 28, Ui.TEXTE, true), marge(0, 4));
        TextView sousTitre = Ui.text(this,
                "Programmez en Java, créez des écrans et apprenez à générer votre APK.",
                15, Ui.GRIS, false);
        sousTitre.setLineSpacing(0, 1.2f);
        root.addView(sousTitre, marge(0, 16));

        LinearLayout progression = Ui.card(this, Color.WHITE);
        progression.addView(Ui.text(this, "Votre progression", 14, Ui.GRIS, false));
        progression.addView(Ui.text(this,
                Modules.nbFinis(this) + " cours terminés sur " + Modules.TITRES.length,
                18, Ui.TEXTE, true));
        progression.addView(Ui.barre(this, Modules.pourcentGlobal(this), Ui.VERT, Ui.BORDURE));
        root.addView(progression, marge(0, 16));

        root.addView(Ui.text(this, "Choisissez un cours", 20, Ui.TEXTE, true), marge(0, 6));
        root.addView(Ui.text(this,
                "Chaque bouton ouvre directement le cours correspondant.",
                14, Ui.GRIS, false), marge(0, 8));

        for (int i = 0; i < Modules.TITRES.length; i++) {
            ajouterBoutonCours(root, i);
        }

        root.addView(Ui.text(this, "Web, Telegram et paiements", 20, Ui.TEXTE, true), marge(12, 4));
        root.addView(Ui.button(this, "🌐  Créer et publier un site web", Ui.VERT_FONCE,
                v -> ouvrirModule(Modules.BONUS)), marge(0, 4));
        root.addView(Ui.button(this, "🤖  Déployer un site ou un bot Telegram", Ui.OLIVE,
                v -> ouvrirCoursAvance(0)), marge(0, 4));
        root.addView(Ui.button(this, "🔗  Créer un lien de paiement", Ui.ORANGE,
                v -> ouvrirCoursAvance(1)), marge(0, 4));
        root.addView(Ui.button(this, "💳  Intégrer un paiement par API", Ui.VERT,
                v -> ouvrirCoursAvance(2)), marge(0, 4));

        root.addView(Ui.text(this, "Évaluations", 20, Ui.TEXTE, true), marge(12, 4));
        root.addView(Ui.button(this, "🎓  Examen final", Ui.VERT_FONCE,
                v -> ouvrirModule(Modules.EXAMEN)), marge(0, 4));

        setContentView(scroll);
    }

    private void ajouterBoutonCours(LinearLayout root, final int index) {
        Button bouton = new Button(this);
        String etat = Modules.estFini(this, index) ? "✓ Terminé" : "Ouvrir le cours";
        bouton.setText(Modules.ICONES[index] + "  Cours " + (index + 1) + " · "
                + Modules.TITRES[index] + "\n" + etat);
        bouton.setAllCaps(false);
        bouton.setSingleLine(false);
        bouton.setMaxLines(3);
        bouton.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        bouton.setTextSize(15);
        bouton.setTextColor(Ui.TEXTE);
        bouton.setTypeface(Typeface.DEFAULT_BOLD);
        bouton.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 8));
        bouton.setMinHeight(Ui.dp(this, 78));
        bouton.setBackground(Ui.forme(this, Color.WHITE, Ui.BORDURE, 18));
        bouton.setOnClickListener(v -> ouvrirModule(index));
        root.addView(bouton, marge(0, 8));
    }

    private void ouvrirModule(int module) {
        if (module == Modules.EXAMEN && !Modules.debloque(this, module)) {
            String message = "Terminez les cours et réussissez l'évaluation du dernier jour pour ouvrir l'examen.";
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            return;
        }

        Intent it = new Intent(this,
                module == Modules.EXAMEN ? EvaluationActivity.class : ModuleActivity.class);
        it.putExtra("index", module);
        startActivity(it);
    }

    private void ouvrirCoursAvance(int index) {
        Intent it = new Intent(this, CoursAvanceActivity.class);
        it.putExtra("index", index);
        startActivity(it);
    }

    private LinearLayout.LayoutParams marge(int haut, int bas) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, haut), 0, Ui.dp(this, bas));
        return lp;
    }
}
