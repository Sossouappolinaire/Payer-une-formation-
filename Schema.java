package bj.sebpay.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

        // Image réelle (capture d'écran, photo) si une adresse est donnée dans Visuels
        final LinearLayout captures = new LinearLayout(c);
        captures.setOrientation(LinearLayout.VERTICAL);
        captures.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        boite.addView(captures);
        BOITES.put(titre, captures);
        chargerCaptures(c, captures, titre);

        // Scène dessinée : montre en grand l'étape en cours
        final Scene scene = new Scene(c, titre, etapes);
        LinearLayout.LayoutParams lps = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lps.setMargins(0, Ui.dp(c, 8), 0, 0);
        scene.setLayoutParams(lps);
        boite.addView(scene);
        scene.montrer(-1);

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
                    maj(lignes, scene, -1);
                    btn[0].setText("▶ Revoir l'animation");
                    return;
                }
                maj(lignes, scene, pos[0]);
                h.postDelayed(this, PAUSE);
            }
        };

        btn[0] = Ui.pill(c, "▶ Voir l'animation", Ui.VERT_FONCE, Color.WHITE, v -> {
            if (marche[0]) {
                marche[0] = false;
                h.removeCallbacks(tache);
                maj(lignes, scene, -1);
                btn[0].setText("▶ Voir l'animation");
            } else {
                marche[0] = true;
                pos[0] = -1;
                h.removeCallbacks(tache);
                btn[0].setText("⏹ Arrêter");
                h.post(tache);
            }
        });

        // Toucher une étape : la scène la montre en grand
        for (int i = 0; i < n; i++) {
            final int idx = i;
            lignes[i].setOnClickListener(v -> {
                marche[0] = false;
                h.removeCallbacks(tache);
                btn[0].setText("▶ Voir l'animation");
                maj(lignes, scene, idx);
            });
        }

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

    /** Met à jour la liste et la scène : k = étape en cours, -1 = vue d'ensemble. */
    private static void maj(LinearLayout[] lignes, Scene scene, int k) {
        allumer(lignes, k < 0 ? lignes.length : k);
        scene.montrer(k);
    }

    // ---------------------------------------------------------------- Captures ajoutées par l'administrateur

    private static final List<View> ADMIN = new ArrayList<>();
    private static final Map<String, LinearLayout> BOITES = new HashMap<>();
    private static final Map<String, JSONArray> CACHE = new ConcurrentHashMap<>();
    /** null = pas encore su ; true = administrateur. */
    static Boolean estAdmin = null;

    /** À appeler quand l'écran du cours se ferme. */
    static void reset() {
        ADMIN.clear();
        BOITES.clear();
    }

    /** Enregistre une vue réservée à l'administrateur (visible seulement pour lui). */
    static void adminVisible(View v) {
        ADMIN.add(v);
        v.setVisibility(Boolean.TRUE.equals(estAdmin) ? View.VISIBLE : View.GONE);
    }

    /** Montre ou cache les boutons de l'administrateur (à appeler sur le fil principal). */
    static void afficherAdmin(boolean admin) {
        estAdmin = admin;
        for (View v : ADMIN) v.setVisibility(admin ? View.VISIBLE : View.GONE);
    }

    /** Recharge les captures d'une section si elle est affichée à l'écran. */
    static void rafraichir(Context c, String section) {
        CACHE.remove(section);
        LinearLayout box = BOITES.get(section);
        if (box != null) chargerCaptures(c, box, section);
    }

    private static void message(final Context c, final String t) {
        if (c instanceof Activity) {
            ((Activity) c).runOnUiThread(() -> Toast.makeText(c, t, Toast.LENGTH_LONG).show());
        }
    }

    private static ImageView creerImage(Context c, Bitmap bmp) {
        ImageView iv = new ImageView(c);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(c, 8), 0, 0);
        iv.setLayoutParams(lp);
        iv.setImageBitmap(bmp);
        return iv;
    }

    /** Image à une adresse internet (ancienne méthode : adresse donnée dans Visuels), ou null. */
    private static Bitmap telecharger(String url) {
        if (url == null) return null;
        try {
            HttpURLConnection cx = (HttpURLConnection) new URL(url).openConnection();
            cx.setConnectTimeout(8000);
            cx.setReadTimeout(12000);
            InputStream in = cx.getInputStream();
            Bitmap b = BitmapFactory.decodeStream(in);
            in.close();
            return b;
        } catch (Exception e) {
            return null;
        }
    }

    /** Charge (hors fil principal) les captures de la section puis les affiche, avec leur titre. */
    private static void chargerCaptures(final Context c, final LinearLayout box, final String section) {
        new Thread(() -> {
            JSONArray liste = CACHE.get(section);
            if (liste == null) {
                try {
                    liste = new Api(c).formationCaptures(section);
                    CACHE.put(section, liste);
                } catch (Exception ignore) {
                    liste = new JSONArray();
                }
            }
            final JSONArray js = liste;
            final Bitmap[] bm = new Bitmap[js.length()];
            for (int i = 0; i < bm.length; i++) {
                JSONObject o = js.optJSONObject(i);
                bm[i] = o == null ? null : Photo.decoder(o.optString("photo", ""));
            }
            final Bitmap ancienne = js.length() == 0 ? telecharger(Visuels.image(section)) : null;
            new Handler(Looper.getMainLooper()).post(() -> afficher(c, box, section, js, bm, ancienne));
        }).start();
    }

    private static void afficher(final Context c, LinearLayout box, final String section,
                                 JSONArray js, Bitmap[] bm, Bitmap ancienne) {
        box.removeAllViews();
        if (ancienne != null) box.addView(creerImage(c, ancienne));
        for (int i = 0; i < bm.length; i++) {
            if (bm[i] == null) continue;
            JSONObject o = js.optJSONObject(i);
            if (o == null) continue;
            final long id = o.optLong("id");
            String legende = o.optString("titre", "");
            if (!legende.isEmpty()) {
                TextView t = Ui.text(c, "📷 " + legende, 13, Ui.VERT_FONCE, true);
                t.setPadding(0, Ui.dp(c, 8), 0, 0);
                box.addView(t);
            }
            box.addView(creerImage(c, bm[i]));
            Button retrait = Ui.pill(c, "🗑 Retirer cette capture", Ui.GRIS, Color.WHITE, v -> retirer(c, section, id));
            adminVisible(retrait);
            box.addView(retrait);
        }
    }

    /** Administrateur : retirer une capture. */
    private static void retirer(final Context c, final String section, final long id) {
        new Thread(() -> {
            try {
                new Api(c).deleteFormationCapture(id);
                CACHE.remove(section);
                if (c instanceof Activity) {
                    ((Activity) c).runOnUiThread(() -> rafraichir(c, section));
                }
                message(c, "Capture retirée.");
            } catch (Exception e) {
                message(c, "Échec : " + e.getMessage());
            }
        }).start();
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
