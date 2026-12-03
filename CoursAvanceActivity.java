package bj.sebpay.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Affiche un cours complémentaire choisi dans le panneau de formation. */
public class CoursAvanceActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final int index = getIntent().getIntExtra("index", -1);
        if (index < 0 || index >= CoursAvances.TITRES.length) {
            finish();
            return;
        }
        // Formation payante : l'accès est contrôlé côté serveur à chaque ouverture.
        AccesPayant.verifier(this, CoursAvances.IDS[index], () -> afficher(index));
    }

    private void afficher(int index) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.FOND);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int padding = Ui.dp(this, 18);
        root.setPadding(padding, Ui.dp(this, 28), padding, Ui.dp(this, 28));
        scroll.addView(root);

        TextView retour = Ui.text(this, "←  Retour", 15, Ui.TEXTE, true);
        retour.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 8), Ui.dp(this, 18));
        retour.setOnClickListener(v -> finish());
        root.addView(retour);

        LinearLayout entete = Ui.card(this, Ui.JAUNE);
        TextView icone = Ui.text(this, CoursAvances.ICONES[index], 30, Ui.TEXTE, false);
        icone.setGravity(Gravity.CENTER_VERTICAL);
        entete.addView(icone);
        entete.addView(Ui.text(this, CoursAvances.TITRES[index], 23, Ui.TEXTE, true));
        TextView intro = Ui.text(this, CoursAvances.INTRODUCTIONS[index], 15, Ui.TEXTE, false);
        intro.setLineSpacing(0, 1.2f);
        intro.setPadding(0, Ui.dp(this, 8), 0, 0);
        entete.addView(intro);
        root.addView(entete);

        for (String[] section : CoursAvances.SECTIONS[index]) {
            LinearLayout carte = Ui.card(this, Color.WHITE);
            carte.addView(Ui.text(this, section[0], 17, Ui.TEXTE, true));

            TextView explication = Ui.text(this, section[1], 15, Ui.TEXTE, false);
            explication.setLineSpacing(0, 1.2f);
            explication.setPadding(0, Ui.dp(this, 8), 0, 0);
            carte.addView(explication);

            if (section[2] != null && !section[2].isEmpty()) {
                TextView exemple = Ui.text(this, section[2], 14, Ui.TEXTE, false);
                exemple.setTypeface(Typeface.MONOSPACE);
                exemple.setPadding(Ui.dp(this, 12), Ui.dp(this, 10),
                        Ui.dp(this, 12), Ui.dp(this, 10));
                exemple.setBackground(Ui.forme(this, Ui.JAUNE_CLAIR, Ui.BORDURE, 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, Ui.dp(this, 10), 0, 0);
                carte.addView(exemple, lp);
            }
            root.addView(carte);
        }

        root.addView(Ui.button(this, "Retour", Ui.VERT_FONCE,
                v -> finish()));
        setContentView(scroll);
    }
}
