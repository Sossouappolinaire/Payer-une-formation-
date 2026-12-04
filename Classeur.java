package bj.sebpay.app;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Range une capture dans le cours : compare le titre donné par l'administrateur
 * au titre et au texte de chaque section illustrée, et propose les meilleures correspondances.
 */
final class Classeur {

    static final class Choix {
        int module;
        int section;
        String titreSection;
        int score;

        String libelle() {
            String lieu = module == Modules.BONUS ? "Cours web" : "Jour " + (module + 1);
            return lieu + " · " + titreSection;
        }
    }

    private static final Set<String> MOTS_VIDES = new HashSet<>(Arrays.asList(
            "les", "des", "une", "aux", "pour", "sur", "dans", "par", "avec", "sans", "votre", "vos",
            "notre", "nos", "cette", "ces", "est", "sont", "que", "qui", "quoi", "comment", "mon", "mes",
            "ton", "tes", "son", "ses", "leur", "leurs", "elle", "nous", "vous", "ils", "elles", "pas",
            "plus", "tout", "tous", "the", "and"));

    private static String normaliser(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    /** Mots utiles réduits à leur début (« dépôts » et « dépôt » se retrouvent). */
    private static Set<String> mots(String s) {
        Set<String> r = new HashSet<>();
        for (String m : normaliser(s).split(" ")) {
            if (m.length() < 3 || MOTS_VIDES.contains(m)) continue;
            r.add(m.length() > 5 ? m.substring(0, 5) : m);
        }
        return r;
    }

    private static boolean generique(String titre) {
        return titre.startsWith("Exemple") || titre.startsWith("À demain")
                || titre.startsWith("Prêt") || titre.startsWith("Félicitations");
    }

    /** Les meilleures sections (3 au plus), de la plus proche à la moins proche. Vide si rien ne correspond. */
    static List<Choix> chercher(String titreCapture) {
        Set<String> voulus = mots(titreCapture);
        String phrase = normaliser(titreCapture);
        Map<String, Choix> parTitre = new LinkedHashMap<>();
        if (voulus.isEmpty()) return new ArrayList<>();

        for (int m = 0; m < Cours.COURS.length; m++) {
            if (m == Modules.EXAMEN) continue;
            String[][] secs = Cours.COURS[m];
            for (int s = 0; s < secs.length; s++) {
                String t = secs[s][0];
                if (Visuels.etapes(t) == null || generique(t) || parTitre.containsKey(t)) continue;
                Set<String> dansTitre = mots(t);
                Set<String> dansTexte = mots(secs[s][1]);
                int score = 0;
                for (String v : voulus) {
                    if (dansTitre.contains(v)) score += 4;
                    else if (dansTexte.contains(v)) score += 1;
                }
                String tn = normaliser(t);
                if (phrase.length() >= 4 && (tn.contains(phrase) || phrase.contains(tn))) score += 6;
                if (score <= 0) continue;
                Choix c = new Choix();
                c.module = m;
                c.section = s;
                c.titreSection = t;
                c.score = score;
                parTitre.put(t, c);
            }
        }
        List<Choix> liste = new ArrayList<>(parTitre.values());
        Collections.sort(liste, (a, b) -> b.score - a.score);
        return liste.size() > 3 ? new ArrayList<>(liste.subList(0, 3)) : liste;
    }

    /** true : une correspondance nette, la capture peut être placée sans demander. */
    static boolean sur(List<Choix> choix) {
        if (choix.isEmpty()) return false;
        if (choix.get(0).score < 5) return false;
        return choix.size() == 1 || choix.get(0).score - choix.get(1).score >= 3;
    }

    private Classeur() {}
}
