package bj.sebpay.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Évaluation de fin de jour (index 0 à 14), examen final (15) ou quiz du cours web (16).
 * Les évaluations quotidiennes suivent le parcours ; le cours web reste accessible depuis l'accueil.
 */
public class EvaluationActivity extends Activity {

    private int jour;
    private String[][] questions;
    private int[] serie;            // indices (dans le lot) des questions posées à cette tentative
    private int[][] ordre;          // ordre d'affichage des options de chaque question
    private int[] choix;            // option choisie (position affichée), -1 = aucune
    private boolean valide = false;

    private ScrollView scroll;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int j = getIntent().getIntExtra("index", 0);
        if (j < 0 || j >= Evaluations.QUESTIONS.length) j = 0;
        jour = j;
        if (!Modules.debloque(this, jour)) {
            Toast.makeText(this, jour == Modules.EXAMEN
                    ? "Examen verrouillé : réussissez d'abord le jour 15" : "Jour verrouillé",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        nouvelleTentative();
    }

    /**
     * Choisit les questions de la tentative. La première fois : les questions d'origine.
     * Ensuite, on pioche d'abord des questions qui n'ont PAS été posées à la tentative précédente,
     * pour qu'un échec ne se rejoue jamais avec les mêmes questions.
     */
    private void choisirQuestions() {
        String[][] base = Evaluations.QUESTIONS[jour];
        String[][] alt = jour < EvaluationsAlt.ALT.length ? EvaluationsAlt.ALT[jour] : new String[0][];
        List<String[]> lot = new ArrayList<>();
        Collections.addAll(lot, base);
        Collections.addAll(lot, alt);
        int n = base.length;

        Set<Integer> precedentes = new HashSet<>();
        String m = Modules.derniereSerie(this, jour);
        if (!m.isEmpty()) {
            for (String part : m.split(",")) {
                try { precedentes.add(Integer.parseInt(part.trim())); } catch (NumberFormatException ignored) { }
            }
        }

        List<Integer> choisies = new ArrayList<>();
        if (precedentes.isEmpty() || lot.size() <= n) {
            for (int i = 0; i < n; i++) choisies.add(i);
        } else {
            List<Integer> neuves = new ArrayList<>();
            List<Integer> anciennes = new ArrayList<>();
            for (int i = 0; i < lot.size(); i++) (precedentes.contains(i) ? anciennes : neuves).add(i);
            Collections.shuffle(neuves);
            Collections.shuffle(anciennes);
            for (int i : neuves) if (choisies.size() < n) choisies.add(i);
            for (int i : anciennes) if (choisies.size() < n) choisies.add(i);
            Collections.sort(choisies);
        }
        serie = new int[choisies.size()];
        questions = new String[choisies.size()][];
        for (int i = 0; i < choisies.size(); i++) {
            serie[i] = choisies.get(i);
            questions[i] = lot.get(serie[i]);
        }
    }

    private void nouvelleTentative() {
        choisirQuestions();
        valide = false;
        choix = new int[questions.length];
        ordre = new int[questions.length][];
        for (int i = 0; i < questions.length; i++) {
            choix[i] = -1;
            int nb = questions[i].length - 3;
            List<Integer> l = new ArrayList<>();
            for (int k = 0; k < nb; k++) l.add(k);
            Collections.shuffle(l);
            ordre[i] = new int[nb];
            for (int k = 0; k < nb; k++) ordre[i][k] = l.get(k);
        }
        afficher();
    }

    private void afficher() {
        final int y = scroll == null ? 0 : scroll.getScrollY();
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.FOND);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 32), p, Ui.dp(this, 24));
        scroll.addView(root);

        TextView retour = Ui.text(this, jour == Modules.EXAMEN ? "←  Accueil" : "←  Retour au cours", 15, Ui.TEXTE, true);
        retour.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 12), Ui.dp(this, 12));
        retour.setOnClickListener(v -> finish());
        root.addView(retour);

        int couleur = Ui.UNITES[jour % Ui.UNITES.length];
        int fg = Ui.texteSur(couleur);
        LinearLayout head = Ui.card(this, couleur);
        head.addView(Ui.text(this, jour == Modules.EXAMEN ? "🎓 EXAMEN FINAL"
                : jour == Modules.BONUS ? "🌐 Quiz du cours web"
                : "📝 Évaluation · Jour " + (jour + 1), 12, fg, true));
        TextView titre = Ui.text(this, Modules.titre(jour), 20, fg, true);
        titre.setPadding(0, Ui.dp(this, 4), 0, 0);
        head.addView(titre);
        String suite = jour == Modules.EXAMEN ? "pour valider l'examen final."
                : jour == Modules.BONUS ? "pour valider le cours web (facultatif)."
                : jour + 1 >= Modules.TITRES.length ? "pour débloquer l'examen final."
                : "pour passer au jour suivant.";
        TextView regle = Ui.text(this, questions.length + " questions · note sur 20 · il faut au moins "
                + Modules.seuil(jour) + "/20 " + suite, 13, fg, false);
        regle.setPadding(0, Ui.dp(this, 8), 0, 0);
        head.addView(regle);
        if (Modules.note(this, jour) >= 0) {
            TextView best = Ui.text(this, "Meilleure note : " + Modules.note(this, jour) + "/20", 13, fg, true);
            best.setPadding(0, Ui.dp(this, 6), 0, 0);
            head.addView(best);
        }
        root.addView(head);

        for (int i = 0; i < questions.length; i++) carteQuestion(i);

        if (!valide) {
            root.addView(Ui.button(this, "✔ Valider mes réponses", Ui.VERT_FONCE, v -> valider()));
        } else {
            resultat();
        }
        setContentView(scroll);
        final ScrollView courant = scroll;
        courant.post(() -> courant.scrollTo(0, y));
    }

    private void carteQuestion(final int i) {
        String[] q = questions[i];
        int bonne = Integer.parseInt(q[1]);
        LinearLayout c = Ui.card(this, Color.WHITE);
        c.addView(Ui.text(this, "Question " + (i + 1) + " / " + questions.length, 12, Ui.GRIS, true));
        TextView t = Ui.text(this, q[0], 17, Ui.VERT_FONCE, true);
        t.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        c.addView(t);

        for (int pos = 0; pos < ordre[i].length; pos++) {
            final int position = pos;
            int option = ordre[i][pos];
            String lettre = String.valueOf((char) ('A' + pos));
            TextView o = Ui.text(this, lettre + ".  " + q[3 + option], 15, Ui.TEXTE, false);
            int pad = Ui.dp(this, 12);
            o.setPadding(pad, pad, pad, pad);
            o.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 6), 0, 0);
            o.setLayoutParams(lp);

            boolean choisie = choix[i] == pos;
            if (!valide) {
                if (choisie) Ui.fond(o, Ui.JAUNE_CLAIR, Ui.ORANGE);
                else Ui.fond(o, Color.WHITE, Ui.BORDURE);
                o.setOnClickListener(v -> {
                    choix[i] = position;
                    afficher();
                });
            } else {
                boolean estBonne = option == bonne;
                if (estBonne) {
                    Ui.fond(o, Color.parseColor("#DDF1E3"), Ui.VERT);
                } else if (choisie) {
                    Ui.fond(o, Color.parseColor("#F8DAD5"), Color.parseColor("#B3402F"));
                } else {
                    Ui.fond(o, Color.WHITE, Ui.BORDURE);
                }
            }
            c.addView(o);
        }

        if (valide) {
            boolean ok = choix[i] >= 0 && ordre[i][choix[i]] == bonne;
            TextView e = Ui.text(this, (ok ? "✅ Bonne réponse. " : "❌ Mauvaise réponse. ") + q[2],
                    14, Ui.TEXTE, false);
            e.setPadding(0, Ui.dp(this, 10), 0, 0);
            c.addView(e);
        }
        root.addView(c);
    }

    private int bonnesReponses() {
        int n = 0;
        for (int i = 0; i < questions.length; i++) {
            if (choix[i] >= 0 && ordre[i][choix[i]] == Integer.parseInt(questions[i][1])) n++;
        }
        return n;
    }

    private void valider() {
        for (int i = 0; i < questions.length; i++) {
            if (choix[i] < 0) {
                Toast.makeText(this, "Répondez à toutes les questions (il manque la question "
                        + (i + 1) + ")", Toast.LENGTH_LONG).show();
                return;
            }
        }
        valide = true;
        int note = Math.round(20f * bonnesReponses() / questions.length);
        Modules.enregistrerNote(this, jour, note);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < serie.length; i++) sb.append(i == 0 ? "" : ",").append(serie[i]);
        Modules.memoriserSerie(this, jour, sb.toString());
        afficher();
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void resultat() {
        int bonnes = bonnesReponses();
        int note = Math.round(20f * bonnes / questions.length);
        int seuil = Modules.seuil(jour);
        boolean passe = note >= seuil;
        boolean examen = jour == Modules.EXAMEN;
        boolean bonus = jour == Modules.BONUS;
        boolean dernierJour = jour + 1 == Modules.TITRES.length;

        String verdict;
        if (examen) {
            verdict = passe ? "🎓 Bravo : vous avez réussi l'examen final !"
                    : "Il faut au moins " + seuil + "/20. Revoyez les cours des 15 jours, puis refaites l'examen : "
                    + "de nouvelles questions vous seront posées.";
        } else if (bonus) {
            verdict = passe ? "🏅 Cours web validé : vous savez publier un site avec GitHub Pages !"
                    : "Cours web pas encore validé (" + seuil + "/20 minimum). Revoyez le cours, puis refaites le quiz.";
        } else if (passe) {
            verdict = dernierJour ? "🎉 Moyenne atteinte : l'examen final est débloqué."
                    : "🎉 Moyenne atteinte : le jour " + (jour + 2) + " est débloqué.";
        } else {
            verdict = "La moyenne est de " + seuil + "/20. Revoyez le cours, puis refaites l'évaluation avec de nouvelles questions : "
                    + (dernierJour ? "l'examen final" : "le jour suivant") + " reste verrouillé.";
        }

        LinearLayout r = Ui.card(this, passe ? Ui.VERT : Color.parseColor("#B3402F"));
        r.addView(Ui.text(this, "Votre note", 13, Color.WHITE, true));
        TextView n = Ui.text(this, note + " / 20", 34, Color.WHITE, true);
        r.addView(n);
        TextView m = Ui.text(this, bonnes + " bonne(s) réponse(s) sur " + questions.length + ". " + verdict,
                15, Color.WHITE, false);
        m.setPadding(0, Ui.dp(this, 6), 0, 0);
        r.addView(m);
        root.addView(r);

        if (passe && !examen && !bonus && !dernierJour) {
            root.addView(Ui.button(this, "Jour " + (jour + 2) + " →", Ui.VERT_FONCE, v -> {
                Intent it = new Intent(this, ModuleActivity.class);
                it.putExtra("index", jour + 1);
                startActivity(it);
                finish();
            }));
        }
        if (passe && dernierJour) {
            root.addView(Ui.button(this, "🎓 Passer l'examen final →", Ui.VERT_FONCE, v -> {
                Intent it = new Intent(this, EvaluationActivity.class);
                it.putExtra("index", Modules.EXAMEN);
                startActivity(it);
                finish();
            }));
        }
        if (!passe) {
            root.addView(Ui.button(this, examen ? "🔁 Refaire l'examen" : "🔁 Refaire l'évaluation", Ui.ORANGE, v -> {
                nouvelleTentative();
                scroll.post(() -> scroll.scrollTo(0, 0));
            }));
        }
        String retour = examen ? "Retour à l'accueil"
                : passe ? "Retour au cours" : "📖 Revoir le cours";
        root.addView(Ui.button(this, retour, Ui.OLIVE, v -> finish()));
    }
}
