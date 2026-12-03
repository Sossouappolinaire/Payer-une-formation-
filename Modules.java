package bj.sebpay.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.TimeZone;

final class Modules {

    static final String[] TITRES = Programme.TITRES;
    static final String[] DETAILS = Programme.DETAILS;
    static final String[] ICONES = Programme.ICONES;

    // ---- Progression de l'apprenant (gardée dans le téléphone) ----
    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("formation", Context.MODE_PRIVATE);
    }

    /** Note minimale (sur 20) pour réussir l'évaluation et passer au jour suivant. */
    static final int MOYENNE = Programme.MOYENNE;

    /** Meilleure note obtenue à l'évaluation du jour (sur 20), ou -1 si jamais passée. */
    static int note(Context c, int jour) {
        return sp(c).getInt("note_" + jour, -1);
    }

    /** Questions posées lors de la dernière tentative validée (indices dans le lot de questions), ou "". */
    static String derniereSerie(Context c, int jour) {
        return sp(c).getString("qserie_" + jour, "");
    }

    static void memoriserSerie(Context c, int jour, String serie) {
        sp(c).edit().putString("qserie_" + jour, serie).apply();
    }

    static void enregistrerNote(Context c, int jour, int note) {
        if (note > note(c, jour)) sp(c).edit().putInt("note_" + jour, note).apply();
    }

    // ---- Examen final (index 15) et cours web (index 16) ----
    static final int EXAMEN = Programme.EXAMEN;
    static final int BONUS = Programme.BONUS;
    /** Nombre total d'index : 15 jours + examen + bonus. */
    static final int NB_TOTAL = Programme.TITRES.length + 2;

    /** Note minimale d'une évaluation : 17/20 pour l'examen final, 18/20 sinon. */
    static int seuil(int i) {
        return i == EXAMEN ? Programme.MOYENNE_EXAMEN : MOYENNE;
    }

    static String titre(int i) {
        return i == EXAMEN ? Programme.TITRE_EXAMEN : i == BONUS ? Programme.TITRE_BONUS : TITRES[i];
    }

    static String details(int i) {
        return i == EXAMEN ? Programme.DETAILS_EXAMEN : i == BONUS ? Programme.DETAILS_BONUS : DETAILS[i];
    }

    static String icone(int i) {
        return i == EXAMEN ? Programme.ICONE_EXAMEN : i == BONUS ? Programme.ICONE_BONUS : ICONES[i];
    }

    static boolean reussi(Context c, int jour) {
        return note(c, jour) >= seuil(jour);
    }

    static boolean examenReussi(Context c) {
        return reussi(c, EXAMEN);
    }

    /** Le bonus compte comme validé quand son quiz est réussi (18/20). */
    static boolean bonusValide(Context c) {
        return reussi(c, BONUS);
    }

    /**
     * Les cours et le bonus sont consultables directement ; l'examen suit le parcours.
     */
    static boolean debloque(Context c, int jour) {
        if (jour == BONUS) return true;
        return jour <= 0 || reussi(c, jour - 1);
    }

    /** Un jour est terminé quand son évaluation est réussie. */
    static boolean estFini(Context c, int i) {
        return reussi(c, i);
    }

    static int nbFinis(Context c) {
        int n = 0;
        for (int i = 0; i < TITRES.length; i++) if (estFini(c, i)) n++;
        return n;
    }

    static int nbSections(int m) {
        return m < Cours.COURS.length ? Cours.COURS[m].length : 0;
    }

    static boolean sectionFaite(Context c, int m, int s) {
        return sp(c).getBoolean("sec_" + m + "_" + s, false);
    }

    static void marquerSection(Context c, int m, int s, boolean fait) {
        sp(c).edit().putBoolean("sec_" + m + "_" + s, fait).apply();
    }

    static int sectionsFaites(Context c, int m) {
        int n = 0;
        for (int s = 0; s < nbSections(m); s++) if (sectionFaite(c, m, s)) n++;
        return n;
    }

    /** Progression globale, de 0 à 100 (toutes sections de tous modules). */
    static int pourcentGlobal(Context c) {
        int total = 0, faits = 0;
        for (int m = 0; m < TITRES.length; m++) {
            total += nbSections(m);
            faits += sectionsFaites(c, m);
        }
        return total == 0 ? 0 : faits * 100 / total;
    }

    // ---- Vocabulaire ----
    static boolean termeAppris(Context c, int m, int t) {
        return sp(c).getBoolean("mot_" + m + "_" + t, false);
    }

    static void marquerTerme(Context c, int m, int t, boolean appris) {
        sp(c).edit().putBoolean("mot_" + m + "_" + t, appris).apply();
    }

    static int nbTermes(int m) {
        return m < Glossaire.TERMES.length ? Glossaire.TERMES[m].length : 0;
    }

    static int nbTermesAppris(Context c, int m) {
        int n = 0;
        for (int t = 0; t < nbTermes(m); t++) if (termeAppris(c, m, t)) n++;
        return n;
    }

    static int totalAppris(Context c) {
        int n = 0;
        for (int m = 0; m < TITRES.length; m++) n += nbTermesAppris(c, m);
        return n;
    }

    // ---- Série de jours (🔥) ----
    static long jour() {
        long now = System.currentTimeMillis();
        return (now + TimeZone.getDefault().getOffset(now)) / 86400000L;
    }

    static int serie(Context c) {
        return sp(c).getInt("serie", 0);
    }

    /** À appeler à l'ouverture de l'appli : compte les jours consécutifs. */
    static void toucherSerie(Context c) {
        long aujourdhui = jour();
        long dernier = sp(c).getLong("dernier_jour", -1L);
        if (dernier == aujourdhui) return;
        int serie = (dernier == aujourdhui - 1) ? serie(c) + 1 : 1;
        sp(c).edit().putLong("dernier_jour", aujourdhui).putInt("serie", serie).apply();
    }

    static void reinitialiser(Context c) {
        sp(c).edit().clear().apply();
    }

    private Modules() {}
}
