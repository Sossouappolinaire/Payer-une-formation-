package bj.sebpay.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Style « neumorphique » (relief doux gris-bleu) des pages de connexion et d'inscription :
 * formes en relief (ombre sombre en bas à droite, lumière en haut à gauche) et champs en creux.
 */
final class Neu {

    static final int BG = 0xFFE0E5EC;       // fond
    static final int OMBRE = 0xFFA3B1C6;    // côté sombre
    static final int LUMIERE = 0xFFFFFFFF;  // côté clair
    static final int TITRE = 0xFF2F3A55;
    static final int TEXTE = 0xFF3D4468;
    static final int INDICE = 0xFF8C98AD;
    static final int BLEU = 0xFF3B82C4;

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Forme en relief ou en creux ; le contenu se place à l'intérieur (marge réservée aux ombres). */
    static class Box extends FrameLayout {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path trou = new Path();
        private final Path cadre = new Path();
        private final RectF forme = new RectF();
        private final float rayonDp;   // < 0 : forme ronde (cercle ou pilule)
        private final int marge;
        private final float flou;
        private final float decalage;
        private boolean creux;

        Box(Context c, boolean creux, float rayonDp, float margeDp, float profondeurDp) {
            super(c);
            this.creux = creux;
            this.rayonDp = rayonDp;
            this.marge = dp(c, margeDp);
            this.decalage = dp(c, profondeurDp);
            this.flou = dp(c, profondeurDp * 1.6f);
            setWillNotDraw(false);
            setLayerType(LAYER_TYPE_SOFTWARE, null); // les ombres floues exigent le rendu logiciel
            setPadding(marge, marge, marge, marge);
        }

        void setCreux(boolean v) {
            if (v != creux) {
                creux = v;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            forme.set(marge, marge, getWidth() - marge, getHeight() - marge);
            float r = rayonDp < 0 ? Math.min(forme.width(), forme.height()) / 2f : dp(getContext(), rayonDp);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(BG);
            if (!creux) {
                paint.setShadowLayer(flou, decalage, decalage, OMBRE);
                canvas.drawRoundRect(forme, r, r, paint);
                paint.setShadowLayer(flou, -decalage, -decalage, LUMIERE);
                canvas.drawRoundRect(forme, r, r, paint);
                paint.clearShadowLayer();
                canvas.drawRoundRect(forme, r, r, paint);
            } else {
                paint.clearShadowLayer();
                canvas.drawRoundRect(forme, r, r, paint);
                canvas.save();
                trou.reset();
                trou.addRoundRect(forme, r, r, Path.Direction.CW);
                canvas.clipPath(trou);
                float e = (flou + decalage) * 3f;
                cadre.reset();
                cadre.setFillType(Path.FillType.EVEN_ODD);
                cadre.addRect(forme.left - e, forme.top - e, forme.right + e, forme.bottom + e, Path.Direction.CW);
                cadre.addRoundRect(forme, r, r, Path.Direction.CW);
                paint.setShadowLayer(flou, decalage, decalage, OMBRE);
                canvas.drawPath(cadre, paint);
                paint.setShadowLayer(flou, -decalage, -decalage, LUMIERE);
                canvas.drawPath(cadre, paint);
                paint.clearShadowLayer();
                canvas.restore();
            }
        }
    }

    /** Grand cercle (ou grande carte) en relief. */
    static Box carte(Context c, float rayonDp) {
        return new Box(c, false, rayonDp, 19, 7);
    }

    /** Champ de saisie en creux, de forme pilule. */
    static Box champ(Context c, EditText saisie) {
        Box b = new Box(c, true, -1, 3, 3);
        b.addView(saisie, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return b;
    }

    static EditText saisie(Context c, String indice, int type) {
        EditText e = new EditText(c);
        e.setHint(indice);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setTextSize(15f);
        e.setTextColor(TEXTE);
        e.setHintTextColor(INDICE);
        e.setBackground(null);
        e.setPadding(dp(c, 20), 0, dp(c, 20), 0);
        e.setGravity(Gravity.CENTER_VERTICAL);
        return e;
    }

    static EditText motDePasse(Context c, String indice) {
        return saisie(c, indice, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    }

    /** Bouton en relief qui s'enfonce quand on le touche. */
    static Box bouton(Context c, String texte, int couleurTexte) {
        final Box b = new Box(c, false, -1, 11, 4);
        TextView t = new TextView(c);
        t.setText(texte);
        t.setTextSize(16f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(couleurTexte);
        t.setGravity(Gravity.CENTER);
        t.setTag("texte");
        b.addView(t, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        b.setClickable(true);
        b.setOnTouchListener((v, ev) -> {
            if (!b.isEnabled()) return false;
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) b.setCreux(true);
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) b.setCreux(false);
            return false;
        });
        return b;
    }

    /** Bouton en attente (traitement en cours) ou de nouveau actif. */
    static void occupe(Box bouton, boolean occupe, String texteNormal, String texteOccupe) {
        bouton.setEnabled(!occupe);
        bouton.setAlpha(occupe ? 0.6f : 1f);
        TextView t = bouton.findViewWithTag("texte");
        if (t != null) t.setText(occupe ? texteOccupe : texteNormal);
    }

    static int bleuClair() {
        return Color.parseColor("#5A9BD5");
    }

    private Neu() {}
}
