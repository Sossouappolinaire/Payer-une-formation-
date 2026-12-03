package bj.sebpay.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Style de l'application : couleurs chaudes, cartes arrondies, pastilles, barres de progression. */
final class Ui {

    static final int JAUNE = Color.parseColor("#F7D36B");
    static final int JAUNE_CLAIR = Color.parseColor("#FFF3CC");
    static final int OLIVE = Color.parseColor("#9AA43B");
    static final int VERT_FONCE = Color.parseColor("#2F6B4B");
    static final int ORANGE = Color.parseColor("#E8742A");
    static final int VERT = Color.parseColor("#3E9B5F");
    static final int FOND = Color.parseColor("#FFFBF0");
    static final int TEXTE = Color.parseColor("#2B2A26");
    static final int GRIS = Color.parseColor("#8A877C");
    static final int BORDURE = Color.parseColor("#EADFC4");
    static final int BLEU = VERT_FONCE;
    static final int BLEU_FONCE = Color.parseColor("#22513A");

    /** Couleurs des unités (modules), répétées en boucle. */
    static final int[] UNITES = {JAUNE, OLIVE, VERT_FONCE, ORANGE};

    private Ui() {}

    static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static int alpha(int color, int a) {
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }

    /** Texte lisible sur un fond donné. */
    static int texteSur(int bg) {
        return (bg == JAUNE || bg == JAUNE_CLAIR || bg == Color.WHITE) ? TEXTE : Color.WHITE;
    }

    static TextView text(Context c, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static GradientDrawable forme(Context c, int color, int stroke, int rayonDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, rayonDp));
        if (stroke != 0) g.setStroke(dp(c, 2), stroke);
        return g;
    }

    /** Fond arrondi (contour facultatif si stroke != 0). */
    static void fond(View v, int color, int stroke) {
        v.setBackground(forme(v.getContext(), color, stroke, 20));
    }

    /** Fond parfaitement rond. */
    static void rond(View v, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        v.setBackground(g);
    }

    static LinearLayout card(Context c, int bg) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        fond(l, bg, bg == Color.WHITE ? BORDURE : 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(c, 12));
        l.setLayoutParams(lp);
        return l;
    }

    static Button button(Context c, String label, int color, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(forme(c, color, 0, 25));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 50));
        lp.setMargins(0, dp(c, 6), 0, dp(c, 6));
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    /** Petit bouton arrondi (« Commencer », « Continuer »…). */
    static Button pill(Context c, String label, int bg, int fg, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(c, 20), 0, dp(c, 20), 0);
        b.setBackground(forme(c, bg, 0, 20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(c, 40));
        lp.setMargins(0, dp(c, 12), 0, 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    /** Pastille ronde avec un emoji (illustration). */
    static TextView pastille(Context c, String emoji, int tailleDp, int bg, int margeGaucheDp) {
        TextView t = new TextView(c);
        t.setText(emoji);
        t.setTextSize(tailleDp * 0.45f);
        t.setGravity(Gravity.CENTER);
        rond(t, bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, tailleDp), dp(c, tailleDp));
        lp.setMargins(dp(c, margeGaucheDp), 0, 0, 0);
        t.setLayoutParams(lp);
        return t;
    }

    /** Petite étiquette arrondie (pastille de texte). */
    static TextView chip(Context c, String s, int bg, int fg) {
        TextView t = text(c, s, 13, fg, true);
        t.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        t.setBackground(forme(c, bg, bg == Color.WHITE ? BORDURE : 0, 20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(c, 8), 0, 0, 0);
        t.setLayoutParams(lp);
        return t;
    }

    /** Barre de progression (pct de 0 à 100). */
    static LinearLayout barre(Context c, int pct, int plein, int vide) {
        if (pct < 0) pct = 0;
        if (pct > 100) pct = 100;
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setBackground(forme(c, vide, 0, 4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 8));
        lp.setMargins(0, dp(c, 10), 0, 0);
        l.setLayoutParams(lp);

        View fait = new View(c);
        fait.setBackground(forme(c, plein, 0, 4));
        fait.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, pct));
        View reste = new View(c);
        reste.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 100 - pct));
        l.addView(fait);
        l.addView(reste);
        return l;
    }

    /** Rangée de petits points : faits = points pleins. */
    static LinearLayout points(Context c, int faits, int total, int plein, int vide) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lpl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpl.setMargins(0, dp(c, 8), 0, 0);
        l.setLayoutParams(lpl);
        for (int i = 0; i < total; i++) {
            View p = new View(c);
            rond(p, i < faits ? plein : vide);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 10), dp(c, 10));
            lp.setMargins(0, 0, dp(c, 5), 0);
            p.setLayoutParams(lp);
            l.addView(p);
        }
        return l;
    }

    static void ouvrir(Context c, String url) {
        try {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ignored) {
        }
    }
}
