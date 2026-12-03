package bj.sebpay.app;

import android.app.Activity;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

/** Vérifie côté serveur qu'une formation payante est bien payée avant d'ouvrir son contenu. */
final class AccesPayant {

    static final String ANDROID = "android_programming";
    static final String WEB = "web_publish";

    static void verifier(Activity a, String trainingId, Runnable ouvrir) {
        TextView attente = Ui.text(a, "Vérification de votre paiement…", 16, Ui.GRIS, true);
        attente.setGravity(Gravity.CENTER);
        a.setContentView(attente);
        new Thread(() -> {
            boolean payee = false;
            String erreur = null;
            try {
                payee = new Api(a).hasTrainingAccess(trainingId);
            } catch (Exception e) {
                erreur = "Impossible de vérifier l'accès. Vérifiez votre connexion puis réessayez.";
            }
            final boolean ok = payee;
            final String message = erreur;
            a.runOnUiThread(() -> {
                if (a.isFinishing()) return;
                if (!ok) {
                    Toast.makeText(a, message != null ? message
                            : "Cours verrouillé : le paiement n'est pas confirmé.", Toast.LENGTH_LONG).show();
                    a.finish();
                    return;
                }
                ouvrir.run();
            });
        }).start();
    }

    private AccesPayant() {}
}
