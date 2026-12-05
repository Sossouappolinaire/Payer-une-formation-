package bj.sebpay.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/**
 * Le texte et les exemples de code des leçons ne sont plus dans l'application : ils sont demandés
 * au serveur (table formation_cours), qui ne les donne qu'aux comptes dont la tranche payée couvre
 * ce jour (voir la fonction sebpay_formation_unlocked_days côté Supabase). Une personne qui
 * décompile l'APK ne trouve donc que les titres des sections, pas leur contenu.
 */
final class CoursEnLigne {

    private static final Set<Integer> CHARGES = new HashSet<>();

    /** true si le contenu de ce jour est déjà en mémoire (inutile de le redemander). */
    static boolean dejaCharge(int jour) {
        return CHARGES.contains(jour);
    }

    /**
     * Demande le contenu du jour au serveur et le fusionne dans Cours.COURS[jour] (textes et codes).
     * Doit être appelé hors du fil principal. Jette une exception si le serveur refuse (payez d'abord
     * la tranche nécessaire) ou si la connexion échoue.
     */
    static void charger(Context c, int jour) throws Exception {
        if (jour < 0 || jour >= Cours.COURS.length) return;
        JSONArray rows = new Api(c).formationCoursJour(jour);
        String[][] sections = Cours.COURS[jour];
        for (int k = 0; k < rows.length(); k++) {
            JSONObject o = rows.optJSONObject(k);
            if (o == null) continue;
            int s = o.optInt("section", -1);
            if (s < 0 || s >= sections.length) continue;
            sections[s][1] = o.optString("texte", "");
            sections[s][2] = o.optString("code", "");
        }
        CHARGES.add(jour);
    }

    private CoursEnLigne() {}
}
