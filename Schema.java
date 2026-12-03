package bj.sebpay.app;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Illustration animée d'une section : les étapes s'allument une à une, + bouton vidéo. */
final class Schema {

    private static final long PAUSE = 1500L;

    /** Renvoie l'illustration de la section, ou null si elle n'en a pas. */
    static LinearLayout creer(final Context c, String titre, int couleur) {
        final String[][] etapes = Visuels.etapes(titre);
        if (etapes == null) return null;
        final int n = etapes.length;

        LinearLayout boite = new LinearLayout(c);
        boite.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lpb = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpb.setMargins(0, Ui.dp(c, 12), 0, 0);
        boite.setLayoutParams(lpb);
        int p = Ui.dp(c, 10);
        boite.setPadding(p, p, p, p);
        boite.setBackground(Ui.forme(c, Color.parseColor("#F6F1DF"), Ui.BORDURE, 16));

        boite.addView(Ui.text(c, "🖼️ Illustration", 12, Ui.GRIS, true));

        final LinearLayout[] lignes = new LinearLayout[n];
        for (int i = 0; i < n; i++) {
            LinearLayout l = new LinearLayout(c);
            l.setOrientation(LinearLayout.HORIZONTAL);
            l.setGravity(Gravity.CENTER_VERTICAL);
            int q = Ui.dp(c, 8);
            l.setPadding(q, q, q, q);
            Ui.fond(l, Color.WHITE, Ui.BORDURE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(c, 8), 0, 0);
            l.setLayoutParams(lp);

            l.addView(Ui.pastille(c, etapes[i][0], 44, Ui.JAUNE_CLAIR, 0));
            TextView t = Ui.text(c, (i + 1) + ". " + etapes[i][1], 15, Ui.TEXTE, true);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tp.setMargins(Ui.dp(c, 12), 0, 0, 0);
            t.setLayoutParams(tp);
            l.addView(t);

            lignes[i] = l;
            boite.addView(l);
        }

        final Handler h = new Handler(Looper.getMainLooper());
        final int[] pos = {-1};
        final boolean[] marche = {false};
        final Button[] btn = new Button[1];

        final Runnable tache = new Runnable() {
            @Override
            public void run() {
                if (!marche[0]) return;
                pos[0]++;
                if (pos[0] >= n) {
                    marche[0] = false;
                    pos[0] = -1;
                    allumer(lignes, n);
                    btn[0].setText("▶ Revoir l'animation");
                    return;
                }
                allumer(lignes, pos[0]);
                h.postDelayed(this, PAUSE);
            }
        };

        btn[0] = Ui.pill(c, "▶ Voir l'animation", Ui.VERT_FONCE, Color.WHITE, v -> {
            if (marche[0]) {
                marche[0] = false;
                h.removeCallbacks(tache);
                allumer(lignes, n);
                btn[0].setText("▶ Voir l'animation");
            } else {
                marche[0] = true;
                pos[0] = -1;
                h.removeCallbacks(tache);
                btn[0].setText("⏹ Arrêter");
                h.post(tache);
            }
        });

        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.addView(btn[0]);

        final String lien = Visuels.video(titre);
        if (lien != null) {
            Button vid = Ui.pill(c, "🎬 Voir une vidéo", Ui.ORANGE, Color.WHITE, v -> Ui.ouvrir(c, lien));
            ((LinearLayout.LayoutParams) vid.getLayoutParams()).setMargins(Ui.dp(c, 10), Ui.dp(c, 12), 0, 0);
            actions.addView(vid);
        }
        boite.addView(actions);

        boite.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                marche[0] = false;
                h.removeCallbacks(tache);
            }
        });
        return boite;
    }

    /** Étape k en surbrillance ; les précédentes en jaune clair ; les suivantes en blanc. */
    private static void allumer(LinearLayout[] lignes, int k) {
        for (int i = 0; i < lignes.length; i++) {
            if (i == k) Ui.fond(lignes[i], Ui.JAUNE, Ui.ORANGE);
            else if (i < k) Ui.fond(lignes[i], Ui.JAUNE_CLAIR, Ui.BORDURE);
            else Ui.fond(lignes[i], Color.WHITE, Ui.BORDURE);
        }
    }

    private Schema() {}
}
