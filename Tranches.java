package bj.sebpay.app;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Paiement d'une formation par tranches.
 *
 * Côté serveur, chaque tranche est une ligne du catalogue : « android_programming__t1 », « __t2 », « __t3 »
 * (prix recalculés automatiquement quand l'administrateur change le prix de la formation) :
 *   tranche 1 = 2/4 du prix, tranche 2 = la moitié du reste, tranche 3 = le reste.
 *
 * Niveau d'accès (0 à 3) :
 *   0 = rien payé, 1 = tranche 1 payée, 2 = tranches 1 et 2 payées, 3 = tout payé (ou payé en une fois).
 * Cours débloqués : niveau 1 = 1/3 des cours, niveau 2 = + la moitié des cours restants, niveau 3 = tous.
 */
final class Tranches {

    static final String BASE_ID = "android_programming";
    static final int COUNT = 3;

    private Tranches() {
    }

    static String idOf(int k) {
        return BASE_ID + "__t" + k;
    }

    static boolean isTrancheId(String id) {
        return id != null && id.startsWith(BASE_ID + "__t");
    }

    /** Numéro (1 à 3) d'un identifiant de tranche, 0 si ce n'en est pas un. */
    static int numberOf(String id) {
        if (!isTrancheId(id)) return 0;
        char c = id.charAt(id.length() - 1);
        return c >= '1' && c <= '3' ? c - '0' : 0;
    }

    /** Niveau d'accès de la formation principale, d'après la liste du catalogue (training_list). */
    static int level(JSONArray rows) {
        boolean main = false, p1 = false, p2 = false, p3 = false;
        for (int i = 0; rows != null && i < rows.length(); i++) {
            JSONObject r = rows.optJSONObject(i);
            if (r == null) continue;
            String id = r.optString("id", "");
            boolean paid = r.optBoolean("paid", false);
            if (BASE_ID.equals(id)) main = paid;
            else if (idOf(1).equals(id)) p1 = paid;
            else if (idOf(2).equals(id)) p2 = paid;
            else if (idOf(3).equals(id)) p3 = paid;
        }
        // Le serveur marque aussi la formation « payée » dès la tranche 1 (accès ouvert) : sans tranche 1, c'est un paiement complet.
        if (!p1) return main ? 3 : 0;
        if (!p2) return 1;
        return p3 ? 3 : 2;
    }

    /** Nombre de cours accessibles sur « total » cours, pour un niveau d'accès donné. */
    static int unlockedCourses(int total, int level) {
        if (total <= 0 || level <= 0) return 0;
        if (level >= COUNT) return total;
        int first = Math.min(total, Math.max(1, total / 3));
        if (level == 1) return first;
        return first + (total - first + 1) / 2;
    }
}
