package bj.sebpay.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

/**
 * Scène dessinée d'une section : une frise d'étapes en haut, et en dessous
 * « l'écran » qui montre en grand l'étape en cours (grand emoji + explication).
 * actif = -1 : vue d'ensemble de la section.
 */
final class Scene extends View {

    private final String titre;
    private final String[][] etapes;
    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private int actif = -1;
    private float anim = 1f;

    Scene(Context c, String titre, String[][] etapes) {
        super(c);
        this.titre = titre;
        this.etapes = etapes;
        this.d = c.getResources().getDisplayMetrics().density;
    }

    /** Montre l'étape k (ou la vue d'ensemble si k < 0), avec une petite animation d'apparition. */
    void montrer(int k) {
        actif = k;
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(450);
        a.addUpdateListener(v -> {
            anim = (Float) v.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(MeasureSpec.getSize(wSpec), (int) (215 * d));
    }

    @Override
    protected void onDraw(Canvas cv) {
        final float w = getWidth();
        final float h = getHeight();
        final int n = etapes.length;

        // Fond de la carte
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.FOND);
        cv.drawRoundRect(new RectF(0, 0, w, h), 14 * d, 14 * d, p);

        // ── Frise des étapes ──
        final float marge = 28 * d;
        final float yNoeud = 30 * d;
        final float pas = n > 1 ? (w - 2 * marge) / (n - 1) : 0;
        p.setStrokeWidth(4 * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(Ui.BORDURE);
        if (n > 1) cv.drawLine(marge, yNoeud, marge + pas * (n - 1), yNoeud, p);
        if (actif > 0) {
            p.setColor(Ui.ORANGE);
            cv.drawLine(marge, yNoeud, marge + pas * actif, yNoeud, p);
        }
        tp.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < n; i++) {
            float x = n > 1 ? marge + pas * i : w / 2f;
            float r = 15 * d;
            int fond = Ui.JAUNE_CLAIR;
            if (actif >= 0 && i < actif) fond = Ui.VERT;
            if (i == actif) {
                fond = Ui.ORANGE;
                r = 19 * d * (0.8f + 0.2f * anim);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(fond);
            cv.drawCircle(x, yNoeud, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * d);
            p.setColor(Ui.BORDURE);
            cv.drawCircle(x, yNoeud, r, p);
            tp.setStyle(Paint.Style.FILL);
            tp.setColor(Ui.TEXTE);
            tp.setAlpha(255);
            tp.setTextSize(r * 1.0f);
            Paint.FontMetrics fm = tp.getFontMetrics();
            cv.drawText(etapes[i][0], x, yNoeud - (fm.ascent + fm.descent) / 2f, tp);
        }

        // ── « Écran » : l'étape en grand ──
        final RectF ecran = new RectF(10 * d, 62 * d, w - 10 * d, h - 10 * d);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.JAUNE_CLAIR);
        cv.drawRoundRect(ecran, 16 * d, 16 * d, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        p.setColor(actif >= 0 ? Ui.ORANGE : Ui.BORDURE);
        cv.drawRoundRect(ecran, 16 * d, 16 * d, p);

        final float zoneEmoji = 92 * d;
        final float cy = (ecran.top + ecran.bottom) / 2f;
        final String texte;
        final String emoji;
        if (actif >= 0 && actif < n) {
            emoji = etapes[actif][0];
            texte = etapes[actif][1];
        } else {
            emoji = "🖼️";
            texte = titre;
        }

        tp.setTextAlign(Paint.Align.CENTER);
        tp.setStyle(Paint.Style.FILL);
        tp.setColor(Ui.TEXTE);
        tp.setAlpha(255);
        tp.setTextSize(52 * d * (0.6f + 0.4f * anim));
        Paint.FontMetrics fm = tp.getFontMetrics();
        cv.drawText(emoji, ecran.left + zoneEmoji / 2f + 4 * d, cy - (fm.ascent + fm.descent) / 2f, tp);

        // Légende : « Étape i / n » puis le texte de l'étape
        final float lx = ecran.left + zoneEmoji + 8 * d;
        final int lw = (int) (ecran.right - lx - 12 * d);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(12 * d);
        tp.setFakeBoldText(true);
        tp.setColor(Ui.GRIS);
        tp.setAlpha((int) (255 * anim));
        String petit = actif >= 0 ? "Étape " + (actif + 1) + " sur " + n : "Touchez ▶ pour voir l'animation";
        StaticLayout ls = StaticLayout.Builder.obtain(petit, 0, petit.length(), tp, lw).build();

        tp.setTextSize(17 * d);
        tp.setColor(Ui.TEXTE);
        tp.setAlpha((int) (255 * anim));
        StaticLayout lt = StaticLayout.Builder.obtain(texte, 0, texte.length(), tp, lw)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(4).build();

        final float total = ls.getHeight() + 4 * d + lt.getHeight();
        float y = cy - total / 2f;
        cv.save();
        cv.translate(lx, y);
        tp.setTextSize(12 * d);
        tp.setColor(Ui.GRIS);
        tp.setAlpha((int) (255 * anim));
        ls.draw(cv);
        cv.restore();
        cv.save();
        cv.translate(lx, y + ls.getHeight() + 4 * d);
        tp.setTextSize(17 * d);
        tp.setColor(Ui.TEXTE);
        tp.setAlpha((int) (255 * anim));
        lt.draw(cv);
        cv.restore();
        tp.setFakeBoldText(false);
        tp.setAlpha(255);
    }
}
