package bj.sebpay.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class MainActivity extends Activity {

    private static final String PREFS_UI = "sebpay_ui";

    /** Devises à grosses coupures : on propose des montants rapides adaptés. */
    private static final Set<String> BIG_CURRENCIES = new HashSet<>(Arrays.asList(
            "XOF", "XAF", "GNF", "CDF", "BIF", "KMF", "DJF", "RWF", "UGX", "TZS", "MGA", "IDR", "VND",
            "KHR", "LAK", "PYG", "MMK", "IRR", "LBP", "SYP", "YER", "UZS", "KRW", "COP", "NGN", "SLE", "MWK"));

    private Api api;
    private Kit k;
    private final ExecutorService io = Executors.newCachedThreadPool();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, JSONArray> opsCache = new HashMap<>();

    private LinearLayout root;
    private LinearLayout content;
    private ScrollView scroll;
    private TextView headTitle, headSub;
    private final List<String> navKeys = new ArrayList<>();
    private final List<TextView> navLabels = new ArrayList<>();
    private final List<Kit.IconView> navIcons = new ArrayList<>();

    private static final String ANDROID_TRAINING_ID = "android_programming";
    private static final String APP_NAME = "Formation-Py-Kouame2027";


    private String role = "agent";
    private String tab = "home";
    // Utilisateur (non admin) : la barre du bas n'apparaît qu'après avoir choisi « Transferts / encaissements ».
    private LinearLayout navBar;
    private View navLine;
    private TextView backHome;
    private boolean transferMode = false;
    private Runnable poller;
    private int pollCount;

    // ------------------------------------------------------------------ cycle de vie

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        api = new Api(this);
        k = new Kit(this);
        getWindow().setStatusBarColor(Kit.PRIMARY_DARK);
        root = k.vbox();
        root.setBackgroundColor(Kit.BG);
        setContentView(root);
        if (api.isLoggedIn()) loadProfile();
        else showLogin();
    }

    @Override
    protected void onResume() {
        super.onResume();
        appVisible = true;
        if (api.isLoggedIn() && "admin".equals(role) && content != null) startBeat();
    }

    @Override
    protected void onPause() {
        appVisible = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        stopBeat();
        stopPolling();
        io.shutdownNow();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ utilitaires

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private String errMsg(Exception e) {
        if (e instanceof Api.ApiException) return e.getMessage();
        return "Erreur réseau" + (e.getMessage() == null ? "." : " : " + e.getMessage());
    }

    private void handleError(Exception e, StatusBox target) {
        if (!api.isLoggedIn()) {
            showLogin();
            toast(errMsg(e));
            return;
        }
        if (target != null) target.err(errMsg(e));
        else toast(errMsg(e));
    }

    private static String str(JSONObject o, String key) {
        return o.isNull(key) ? "" : o.optString(key, "");
    }

    private static String group(String digits, String sep) {
        StringBuilder sb = new StringBuilder();
        int n = digits.length();
        for (int i = 0; i < n; i++) {
            if (i > 0 && (n - i) % 3 == 0) sb.append(sep);
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    private static String fmt(long v) {
        return (v < 0 ? "-" : "") + group(String.valueOf(Math.abs(v)), " ");
    }

    private String money(JSONObject t) {
        return fmt(t.optLong("amount")) + " " + str(t, "currency");
    }

    /** Temps restant avant l'expiration (24 h) d'un paiement BNB non reçu. */
    private String leftText(String createdIso) {
        long left = parseMs(createdIso) + 24L * 3600_000L - System.currentTimeMillis();
        if (left <= 0) return "expiré";
        long h = left / 3600_000L, m = (left % 3600_000L) / 60_000L;
        return h > 0 ? h + " h " + m + " min" : m + " min";
    }

    private String when(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = in.parse(iso.substring(0, 19));
            return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(d);
        } catch (Exception e) {
            return iso;
        }
    }

    private void copy(String label, String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(label, value));
    }

    private LinearLayout.LayoutParams withTop(LinearLayout.LayoutParams p, float topDp) {
        p.topMargin = k.dp(topDp);
        return p;
    }

    /** Feuille qui monte du bas de l'écran (sélecteur, confirmation). */
    private Dialog sheet(View contentView, int heightPx) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        float r = k.dp(24);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Kit.SURFACE);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        contentView.setBackground(bg);
        d.setContentView(contentView);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    heightPx > 0 ? heightPx : ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return d;
    }

    /** Boîte de confirmation simple (remboursement, etc.). */
    private void confirmSheet(String title, String message, String confirmLabel, int color, final Runnable onConfirm) {
        LinearLayout box = k.vbox();
        box.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
        box.addView(k.text(title, 20, Kit.TEXT, true));
        box.addView(k.text(message, 15, Kit.MUTED, false), k.top(8));
        LinearLayout btns = k.hbox();
        TextView no = k.outlineButton("Annuler", Kit.MUTED);
        TextView yes = k.button(confirmLabel, color, Color.WHITE);
        btns.addView(no, withTop(k.weight(1), 0));
        LinearLayout.LayoutParams yp = k.weight(1);
        yp.leftMargin = k.dp(10);
        btns.addView(yes, yp);
        box.addView(btns, k.top(20));
        final Dialog d = sheet(box, 0);
        no.setOnClickListener(v -> d.dismiss());
        yes.setOnClickListener(v -> {
            d.dismiss();
            onConfirm.run();
        });
        d.show();
    }

    // ------------------------------------------------------------------ zone d'état (chargement / succès / erreur)

    private final class StatusBox {
        final LinearLayout box = k.hbox();
        final ProgressBar pb = new ProgressBar(MainActivity.this);
        final TextView tv = k.text("", 14, Kit.TEXT, true);

        StatusBox() {
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(12));
            box.setVisibility(View.GONE);
            box.addView(pb, k.size(20, 20));
            LinearLayout.LayoutParams tp = k.weight(1);
            tp.leftMargin = k.dp(12);
            box.addView(tv, tp);
        }

        private void show(String m, int bg, int fg, boolean spin) {
            box.setBackground(k.box(bg, 0, 14));
            tv.setTextColor(fg);
            tv.setText(m);
            pb.setIndeterminateTintList(ColorStateList.valueOf(fg));
            pb.setVisibility(spin ? View.VISIBLE : View.GONE);
            box.setVisibility(View.VISIBLE);
        }

        void loading(String m) { show(m, Kit.PRIMARY_SOFT, Kit.PRIMARY, true); }

        void ok(String m) { show("✓  " + m, Kit.PRIMARY_SOFT, Kit.PRIMARY, false); }

        void err(String m) { show(m, Kit.RED_SOFT, Kit.RED, false); }

        void warn(String m) { show(m, Kit.AMBER_SOFT, Kit.AMBER, false); }

        void hide() { box.setVisibility(View.GONE); }
    }

    // ------------------------------------------------------------------ connexion

    private void showLogin() {
        stopPolling();
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Neu.BG);
        LinearLayout col = k.vbox();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(k.dp(16), k.dp(32), k.dp(16), k.dp(28));

        TextView app = k.text(APP_NAME, 15, Neu.BLEU, true);
        app.setGravity(Gravity.CENTER);
        col.addView(app, k.wrap());

        // grand cercle en relief, comme la maquette
        final int diam = Math.min(getResources().getDisplayMetrics().widthPixels - k.dp(32), k.dp(380));
        final int champW = Math.round((diam - 2 * k.dp(19)) * 0.62f);
        Neu.Box cercle = Neu.carte(this, -1);
        LinearLayout inner = k.vbox();
        inner.setGravity(Gravity.CENTER);
        cercle.addView(inner, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(diam, diam);
        cl.topMargin = k.dp(14);
        col.addView(cercle, cl);

        TextView title = k.text("CONNEXION", 24, Neu.TITRE, true);
        title.setLetterSpacing(0.04f);
        title.setGravity(Gravity.CENTER);
        inner.addView(title, k.wrap());

        final EditText email = Neu.saisie(this, "Adresse email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        final EditText pass = Neu.motDePasse(this, "Mot de passe");
        LinearLayout.LayoutParams f1 = new LinearLayout.LayoutParams(champW, k.dp(52));
        f1.topMargin = k.dp(20);
        inner.addView(Neu.champ(this, email), f1);
        LinearLayout.LayoutParams f2 = new LinearLayout.LayoutParams(champW, k.dp(52));
        f2.topMargin = k.dp(8);
        inner.addView(Neu.champ(this, pass), f2);

        final Neu.Box go = Neu.bouton(this, "Se connecter", Neu.BLEU);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(champW + k.dp(22), k.dp(68));
        gp.topMargin = k.dp(12);
        inner.addView(go, gp);

        final StatusBox msg = new StatusBox();
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(diam - k.dp(24), ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.topMargin = k.dp(10);
        col.addView(msg.box, mp);

        TextView toSignup = k.text("Pas de compte ?  S'inscrire", 15, Neu.BLEU, true);
        toSignup.setGravity(Gravity.CENTER);
        toSignup.setPadding(k.dp(8), k.dp(14), k.dp(8), k.dp(6));
        toSignup.setOnClickListener(v -> showSignup());
        col.addView(toSignup, k.top(6));

        TextView foot = k.text("Connexion chiffrée", 12, Neu.INDICE, false);
        foot.setGravity(Gravity.CENTER);
        col.addView(foot, k.top(10));

        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        go.setOnClickListener(v -> {
            final String em = email.getText().toString().trim();
            final String pw = pass.getText().toString();
            if (em.isEmpty() || pw.isEmpty()) {
                msg.warn("Renseignez l'email et le mot de passe.");
                return;
            }
            Neu.occupe(go, true, "Se connecter", "Connexion…");
            msg.loading("Connexion en cours…");
            io.execute(() -> {
                try {
                    api.login(em, pw);
                    role = api.me();
                    main.post(this::showShell);
                } catch (Exception e) {
                    if (e instanceof Api.ApiException) api.logout();
                    main.post(() -> {
                        msg.err(errMsg(e));
                        Neu.occupe(go, false, "Se connecter", "");
                    });
                }
            });
        });
    }

    // ------------------------------------------------------------------ inscription

    /** Photo de profil choisie à l'inscription (JPEG carré réduit), avant son enregistrement sur le téléphone. */
    private byte[] signupPhotoJpeg;

    private void showSignup() {
        stopPolling();
        root.removeAllViews();
        signupPhotoJpeg = null;
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Neu.BG);
        LinearLayout col = k.vbox();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(k.dp(16), k.dp(20), k.dp(16), k.dp(28));

        TextView back = k.text("←  Retour à la connexion", 14, Neu.BLEU, true);
        back.setPadding(k.dp(8), k.dp(10), k.dp(8), k.dp(10));
        back.setOnClickListener(v -> showLogin());
        LinearLayout.LayoutParams bp = k.wrap();
        bp.gravity = Gravity.START;
        col.addView(back, bp);

        final int largeur = Math.min(getResources().getDisplayMetrics().widthPixels - k.dp(32), k.dp(420));
        final int champW = largeur - k.dp(2 * 19 + 36);
        Neu.Box carte = Neu.carte(this, 36);
        LinearLayout inner = k.vbox();
        inner.setGravity(Gravity.CENTER_HORIZONTAL);
        inner.setPadding(0, k.dp(14), 0, k.dp(14));
        carte.addView(inner, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(largeur, ViewGroup.LayoutParams.WRAP_CONTENT);
        cl.topMargin = k.dp(4);
        col.addView(carte, cl);

        TextView title = k.text("INSCRIPTION", 24, Neu.TITRE, true);
        title.setLetterSpacing(0.04f);
        title.setGravity(Gravity.CENTER);
        inner.addView(title, k.wrap());

        // photo de profil : cercle en creux, on le touche pour choisir l'image
        final Neu.Box avatarBox = new Neu.Box(this, true, -1, 3, 3);
        final TextView avatarVide = k.text("📷\nPhoto", 14, Neu.INDICE, true);
        avatarVide.setGravity(Gravity.CENTER);
        avatarBox.addView(avatarVide, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final ImageView avatarImg = new ImageView(this);
        avatarImg.setVisibility(View.GONE);
        avatarBox.addView(avatarImg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        avatarBox.setClickable(true);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(k.dp(120), k.dp(120));
        ap.topMargin = k.dp(16);
        inner.addView(avatarBox, ap);
        TextView avatarNote = k.text("Touchez le cercle pour ajouter votre photo de profil", 12.5f, Neu.INDICE, false);
        avatarNote.setGravity(Gravity.CENTER);
        inner.addView(avatarNote, k.top(8));

        final EditText last = Neu.saisie(this, "Nom", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        final EditText first = Neu.saisie(this, "Prénom", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        final EditText email = Neu.saisie(this, "Adresse email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        final EditText pass = Neu.motDePasse(this, "Mot de passe (6 caractères minimum)");
        EditText[] champs = {last, first, email, pass};
        for (int i = 0; i < champs.length; i++) {
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(champW, k.dp(52));
            fp.topMargin = k.dp(i == 0 ? 16 : 8);
            inner.addView(Neu.champ(this, champs[i]), fp);
        }

        final Neu.Box go = Neu.bouton(this, "Créer mon compte", Neu.BLEU);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(champW + k.dp(22), k.dp(68));
        gp.topMargin = k.dp(12);
        inner.addView(go, gp);

        TextView privacy = k.text("Votre photo reste enregistrée sur votre téléphone. Elle est envoyée une seule fois à "
                + "l'administrateur pour valider votre inscription, puis supprimée du serveur.", 12, Neu.INDICE, false);
        privacy.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(champW, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.topMargin = k.dp(6);
        inner.addView(privacy, pp);

        final StatusBox msg = new StatusBox();
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(largeur - k.dp(24), ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.topMargin = k.dp(12);
        col.addView(msg.box, mp);

        TextView toLogin = k.text("Déjà un compte ?  Connexion", 15, Neu.BLEU, true);
        toLogin.setGravity(Gravity.CENTER);
        toLogin.setPadding(k.dp(8), k.dp(14), k.dp(8), k.dp(6));
        toLogin.setOnClickListener(v -> showLogin());
        col.addView(toLogin, k.top(6));

        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        avatarBox.setOnClickListener(v -> pickImage("Choisir votre photo de profil", uri -> io.execute(() -> {
            try {
                final byte[] jpg = profilePhotoJpeg(uri);
                final Bitmap rond = roundBitmap(BitmapFactory.decodeByteArray(jpg, 0, jpg.length), k.dp(216));
                main.post(() -> {
                    signupPhotoJpeg = jpg;
                    avatarImg.setImageBitmap(rond);
                    avatarImg.setVisibility(View.VISIBLE);
                    avatarVide.setVisibility(View.GONE);
                    msg.box.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                main.post(() -> msg.err("Photo illisible : " + errMsg(e)));
            }
        })));

        go.setOnClickListener(v -> {
            final String ln = last.getText().toString().trim();
            final String fn = first.getText().toString().trim();
            final String em = email.getText().toString().trim();
            final String pw = pass.getText().toString();
            final byte[] photo = signupPhotoJpeg;
            if (photo == null) {
                msg.warn("Ajoutez votre photo de profil : touchez le cercle.");
                return;
            }
            if (ln.isEmpty() || fn.isEmpty() || em.isEmpty() || pw.isEmpty()) {
                msg.warn("Renseignez le nom, le prénom, l'email et le mot de passe.");
                return;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(em).matches()) {
                msg.warn("Adresse email invalide.");
                return;
            }
            if (pw.length() < 6) {
                msg.warn("Le mot de passe doit contenir au moins 6 caractères.");
                return;
            }
            Neu.occupe(go, true, "Créer mon compte", "Création…");
            msg.loading("Création du compte…");
            io.execute(() -> {
                try {
                    boolean connected = api.signUp(fn, ln, em, pw);
                    // la photo reste dans un dossier de l'appli sur le téléphone ; elle part vers l'administrateur
                    // une seule fois (écran « Inscription en attente »)
                    savePhotoLocal(em, photo);
                    if (connected) {
                        role = api.me();
                        main.post(this::showShell);
                    } else {
                        main.post(() -> {
                            toast("Compte créé. L'administrateur doit valider votre inscription, puis connectez-vous.");
                            showLogin();
                        });
                    }
                } catch (Exception e) {
                    if (e instanceof Api.ApiException && api.isLoggedIn()) api.logout();
                    main.post(() -> {
                        msg.err(errMsg(e));
                        Neu.occupe(go, false, "Créer mon compte", "");
                    });
                }
            });
        });
    }

    // ------------------------------------------------------------------ photo de profil

    private static String shortHash(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(text.trim().toLowerCase(Locale.ROOT).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(String.format(Locale.ROOT, "%02x", d[i]));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }

    /** Dossier privé « profils » de l'appli sur le téléphone : la photo n'est jamais copiée dans la galerie. */
    private File profilePhotoFile(String email) {
        File dir = new File(getFilesDir(), "profils");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "profil_" + shortHash(email) + ".jpg");
    }

    private void savePhotoLocal(String email, byte[] jpg) {
        try (FileOutputStream out = new FileOutputStream(profilePhotoFile(email))) {
            out.write(jpg);
        } catch (Exception ignored) {
            // la photo sera simplement absente du téléphone
        }
    }

    private static byte[] readFileBytes(File f) throws Exception {
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) bo.write(buf, 0, n);
            return bo.toByteArray();
        }
    }

    /** Image du téléphone -> JPEG carré (recadré au centre) de 480 px au plus, environ 30 à 90 Ko. */
    private byte[] profilePhotoJpeg(Uri uri) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        int big = Math.max(o.outWidth, o.outHeight);
        if (big <= 0) throw new Api.ApiException("Image illisible.");
        int sample = 1;
        while (big / sample > 1400) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, o2);
        }
        if (bmp == null) throw new Api.ApiException("Image illisible.");
        int rot = 0;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            int ori = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            rot = ori == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : ori == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : ori == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
        } catch (Exception ignored) {
            // pas d'EXIF : image telle quelle
        }
        int side = Math.min(bmp.getWidth(), bmp.getHeight());
        Matrix m = new Matrix();
        if (rot != 0) m.postRotate(rot);
        Bitmap carre = Bitmap.createBitmap(bmp, (bmp.getWidth() - side) / 2, (bmp.getHeight() - side) / 2, side, side, m, true);
        byte[] dernier = null;
        for (int taille : new int[]{480, 400, 320, 240}) {
            Bitmap petit = Bitmap.createScaledBitmap(carre, Math.min(taille, carre.getWidth()), Math.min(taille, carre.getWidth()), true);
            for (int q : new int[]{80, 65, 50}) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                petit.compress(Bitmap.CompressFormat.JPEG, q, bo);
                dernier = bo.toByteArray();
                if (dernier.length <= 90_000) return dernier;
            }
        }
        return dernier;
    }

    private static Bitmap roundBitmap(Bitmap src, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bitmap sc = Bitmap.createScaledBitmap(src, size, size, true);
        p.setShader(new BitmapShader(sc, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        c.drawCircle(size / 2f, size / 2f, size / 2f, p);
        return out;
    }

    /** Inscription en attente : envoie la photo (une seule fois) pour que l'administrateur la voie à la validation. */
    private void envoyerPhotoSiBesoin() {
        final String email = api.getEmail();
        if (email.isEmpty()) return;
        final File f = profilePhotoFile(email);
        final android.content.SharedPreferences sp = getSharedPreferences("profil", MODE_PRIVATE);
        final String flag = "envoyee_" + f.getName();
        if (!f.exists() || sp.getBoolean(flag, false)) return;
        io.execute(() -> {
            try {
                api.sendSignupPhoto(Base64.encodeToString(readFileBytes(f), Base64.NO_WRAP));
                sp.edit().putBoolean(flag, true).apply();
            } catch (Exception ignored) {
                // nouvel essai la prochaine fois que cet écran s'ouvre
            }
        });
    }

    private void loadProfile() {
        root.removeAllViews();
        LinearLayout wait = k.vbox();
        wait.setGravity(Gravity.CENTER);
        ProgressBar pb = new ProgressBar(this);
        pb.setIndeterminateTintList(ColorStateList.valueOf(Kit.PRIMARY));
        wait.addView(pb, k.size(36, 36));
        wait.addView(k.text("Chargement…", 15, Kit.MUTED, false), k.top(12));
        root.addView(wait, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        io.execute(() -> {
            try {
                role = api.me();
                main.post(this::showShell);
            } catch (Exception e) {
                if (e instanceof Api.ApiException) api.logout();
                main.post(() -> {
                    showLogin();
                    toast(errMsg(e));
                });
            }
        });
    }

    // ------------------------------------------------------------------ structure principale

    /** Inscription pas encore validée : l'administrateur doit la confirmer. */
    private void showPending() {
        stopPolling();
        stopBeat();
        root.removeAllViews();
        envoyerPhotoSiBesoin();
        LinearLayout col = k.vbox();
        col.setGravity(Gravity.CENTER);
        col.setPadding(k.dp(28), k.dp(28), k.dp(28), k.dp(28));
        TextView logo = k.text("S", 32, Color.WHITE, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(k.box(Kit.PRIMARY, 0, 22));
        col.addView(logo, k.size(70, 70));
        TextView t = k.text("Inscription en attente", 22, Kit.TEXT, true);
        t.setGravity(Gravity.CENTER);
        col.addView(t, k.top(18));
        TextView s = k.text("Votre compte " + api.getEmail() + " doit être confirmé par l'administrateur. "
                + "Vous pourrez ensuite utiliser l'application.", 14.5f, Kit.MUTED, false);
        s.setGravity(Gravity.CENTER);
        col.addView(s, k.top(8));
        TextView refresh = k.button("Actualiser", Kit.PRIMARY, Color.WHITE);
        refresh.setOnClickListener(v -> loadProfile());
        col.addView(refresh, k.top(22));
        TextView out = k.outlineButton("Quitter", Kit.MUTED);
        out.setOnClickListener(v -> {
            api.logout();
            showLogin();
        });
        col.addView(out, k.top(10));
        root.addView(col, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Compte bloqué par l'administrateur. */
    private void showBlocked() {
        stopPolling();
        stopBeat();
        root.removeAllViews();
        LinearLayout col = k.vbox();
        col.setGravity(Gravity.CENTER);
        col.setPadding(k.dp(28), k.dp(28), k.dp(28), k.dp(28));
        TextView logo = k.text("S", 32, Color.WHITE, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(k.box(Kit.RED, 0, 22));
        col.addView(logo, k.size(70, 70));
        TextView t = k.text("Compte bloqué", 22, Kit.TEXT, true);
        t.setGravity(Gravity.CENTER);
        col.addView(t, k.top(18));
        TextView s = k.text("Votre compte " + api.getEmail() + " a été bloqué par l'administrateur. "
                + "Contactez-le pour retrouver l'accès à l'application.", 14.5f, Kit.MUTED, false);
        s.setGravity(Gravity.CENTER);
        col.addView(s, k.top(8));
        TextView refresh = k.button("Actualiser", Kit.PRIMARY, Color.WHITE);
        refresh.setOnClickListener(v -> loadProfile());
        col.addView(refresh, k.top(22));
        TextView out = k.outlineButton("Quitter", Kit.MUTED);
        out.setOnClickListener(v -> {
            api.logout();
            showLogin();
        });
        col.addView(out, k.top(10));
        root.addView(col, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showShell() {
        if (api.isBlocked() && !"admin".equals(role)) {
            showBlocked();
            return;
        }
        if (!api.isApproved()) {
            showPending();
            return;
        }
        stopPolling();
        root.removeAllViews();
        final boolean admin = "admin".equals(role);

        // en-tête
        LinearLayout head = k.vbox();
        head.setBackground(k.headerGradient(28));
        head.setPadding(k.dp(20), k.dp(18), k.dp(20), k.dp(24));
        LinearLayout brand = k.hbox();
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView mini = k.text("S", 18, Kit.PRIMARY, true);
        mini.setGravity(Gravity.CENTER);
        mini.setBackground(k.box(Color.WHITE, 0, 12));
        Bitmap monAvatar = null;
        File maPhoto = profilePhotoFile(api.getEmail());
        if (maPhoto.exists()) monAvatar = BitmapFactory.decodeFile(maPhoto.getPath());
        if (monAvatar != null) {
            ImageView av = new ImageView(this);
            av.setImageBitmap(roundBitmap(monAvatar, k.dp(72)));
            brand.addView(av, k.size(36, 36));
        } else {
            brand.addView(mini, k.size(36, 36));
        }
        LinearLayout.LayoutParams bn = k.weight(1);
        bn.leftMargin = k.dp(10);
        TextView appName = k.text(APP_NAME, 16, Color.WHITE, true);
        appName.setSingleLine(true);
        appName.setEllipsize(android.text.TextUtils.TruncateAt.END);
        brand.addView(appName, bn);
        TextView out = k.text("Quitter", 13, Color.WHITE, true);
        out.setPadding(k.dp(14), k.dp(8), k.dp(14), k.dp(8));
        out.setBackground(k.box(0x33FFFFFF, 0, 16));
        out.setOnClickListener(v -> {
            stopPolling();
            stopBeat();
            supportTarget = null;
            opsCache.clear();
            api.logout();
            showLogin();
        });
        brand.addView(out, k.wrap());
        head.addView(brand, k.top(0));
        headTitle = k.text("", 26, Color.WHITE, true);
        head.addView(headTitle, k.top(18));
        headSub = k.text("", 13.5f, 0xCCFFFFFF, false);
        head.addView(headSub, k.top(2));
        TextView who = k.pill(api.getEmail() + "  ·  " + (admin ? "Administrateur" : "Agent"), Color.WHITE, 0x33FFFFFF);
        LinearLayout.LayoutParams wp = k.wrap();
        wp.topMargin = k.dp(12);
        head.addView(who, wp);
        root.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // bouton de retour à l'accueil (utilisateur sans barre du bas)
        backHome = k.outlineButton("←  Retour à l'accueil", Kit.PRIMARY);
        backHome.setOnClickListener(v -> showTab("home"));
        LinearLayout.LayoutParams bhp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bhp.setMargins(k.dp(16), k.dp(12), k.dp(16), 0);
        root.addView(backHome, bhp);
        backHome.setVisibility(View.GONE);

        // contenu
        ScrollView sv = new ScrollView(this);
        scroll = sv;
        sv.setFillViewport(true);
        content = k.vbox();
        content.setPadding(k.dp(16), k.dp(18), k.dp(16), k.dp(28));
        content.setClipToPadding(false);
        sv.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // barre de navigation du bas
        View line = new View(this);
        line.setBackgroundColor(Kit.BORDER);
        root.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, k.dp(1))));
        LinearLayout bar = k.hbox();
        navBar = bar;
        navLine = line;
        transferMode = false;
        bar.setBackgroundColor(Kit.SURFACE);
        bar.setPadding(k.dp(8), k.dp(6), k.dp(8), k.dp(6));
        navKeys.clear();
        navLabels.clear();
        navIcons.clear();
        if (admin) addNav(bar, "training", "Formation", Kit.IconView.GLOBE);
        else addNav(bar, "home", "Accueil", Kit.IconView.GLOBE);
        addNav(bar, "collect", admin ? "Encaisser" : "Encaisser\n+ Décaisser", Kit.IconView.DOWN);
        if (admin) addNav(bar, "payout", "Décaisser", Kit.IconView.UP);
        addNav(bar, "history", "Historique", Kit.IconView.CLOCK);
        addNav(bar, "support", "Service client", Kit.IconView.CHAT);
        if (admin) addNav(bar, "users", "Utilisateurs", Kit.IconView.USERS);
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Au démarrage : l'utilisateur voit les 2 boutons ; l'administrateur arrive directement sur Encaisser.
        tab = admin ? "collect" : "home";
        startBeat();
        showTab(tab);
        refreshUsersBadge();
    }

    private void addNav(LinearLayout bar, final String key, String label, int iconType) {
        LinearLayout item = k.vbox();
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(k.dp(4), k.dp(8), k.dp(4), k.dp(8));
        Kit.IconView ic = k.icon(iconType, 24, Kit.MUTED);
        item.addView(ic, k.size(24, 24));
        TextView tv = k.text(label, 11.5f, Kit.MUTED, true);
        tv.setGravity(Gravity.CENTER);
        item.addView(tv, k.top(3));
        bar.addView(item, k.weight(1));
        item.setOnClickListener(v -> showTab(key));
        navKeys.add(key);
        navLabels.add(tv);
        navIcons.add(ic);
    }

    private void showTab(String name) {
        if ("home".equals(name) && "admin".equals(role)) name = "collect";
        tab = name;
        if (!"admin".equals(role)) {
            if ("collect".equals(name) || "history".equals(name)) transferMode = true;
            else if ("home".equals(name) || "training".equals(name) || "training_payment".equals(name)) transferMode = false;
            // « support » garde le mode courant : depuis l'accueil, pas de barre ; depuis les transferts, la barre reste.
        }
        updateNavVisibility();
        stopPolling();
        for (int i = 0; i < navKeys.size(); i++) {
            boolean on = navKeys.get(i).equals(name);
            navLabels.get(i).setTextColor(on ? Kit.PRIMARY : Kit.MUTED);
            navIcons.get(i).setColor(on ? Kit.PRIMARY : Kit.MUTED);
        }
        if ("home".equals(name)) {
            headTitle.setText("Bienvenue");
            headSub.setText("Vos paiements et vos formations, dans le même compte");
        } else if ("training".equals(name)) {
            headTitle.setText("Payer une formation");
            headSub.setText("Le tarif est défini par l'administrateur");
        } else if ("training_payment".equals(name)) {
            headTitle.setText("Paiement de formation");
            headSub.setText("Le cours s'ouvre après confirmation du paiement");
        } else if ("collect".equals(name)) {
            headTitle.setText("Encaisser + Décaisser");
            headSub.setText("Le client paie, le montant est versé automatiquement");
        } else if ("payout".equals(name)) {
            headTitle.setText("Décaisser");
            headSub.setText("Versements à reprendre, clients crypto et envois depuis le wallet");
        } else if ("users".equals(name)) {
            headTitle.setText("Mes utilisateurs");
            headSub.setText("Valider les inscriptions de vos clients");
        } else if ("support".equals(name)) {
            final boolean admin = "admin".equals(role);
            headTitle.setText("Service client");
            headSub.setText(!admin ? "Posez votre question, réponse immédiate"
                    : supportTarget != null ? supportLabel : "Les conversations de vos clients");
        } else {
            headTitle.setText("Historique");
            headSub.setText("Vos dernières transactions");
        }
        content.removeAllViews();
        if (!"support".equals(name)) supportTarget = null;
        if ("home".equals(name)) {
            showHome();
        } else if ("training".equals(name)) {
            showTrainings();
        } else if ("training_payment".equals(name)) {
            // Le formulaire est construit par showTrainingPayment().
        } else if ("history".equals(name)) {
            showHistory();
        } else if ("support".equals(name)) {
            showSupport();
        } else if ("users".equals(name)) {
            showUsers();
        } else {
            content.addView(supportCard(), k.top(0));
            final boolean adminUser = "admin".equals(role);
            if ("payout".equals(name) && !adminUser) { showTab("collect"); return; }
            if ("payout".equals(name)) content.addView(failedQueue(), k.top(14));
            if ("payout".equals(name)) content.addView(bnbQueue(), k.top(14));
            Form f = new Form("payout".equals(name));
            content.addView(f.build(), k.top(14));
            f.selectInitial();
        }
    }

    /** Admin : barre toujours visible. Utilisateur : barre seulement dans la partie transferts / encaissements. */
    private void updateNavVisibility() {
        if (navBar == null) return;
        final boolean admin = "admin".equals(role);
        final boolean showBar = admin || transferMode;
        navBar.setVisibility(showBar ? View.VISIBLE : View.GONE);
        if (navLine != null) navLine.setVisibility(showBar ? View.VISIBLE : View.GONE);
        if (backHome != null) {
            backHome.setVisibility(!showBar && !"home".equals(tab) && !"training_payment".equals(tab) ? View.VISIBLE : View.GONE);
        }
    }

    private void showHome() {
        LinearLayout card = k.card();
        card.setPadding(k.dp(20), k.dp(24), k.dp(20), k.dp(24));
        card.addView(k.text("Que souhaitez-vous faire ?", 24, Kit.TEXT, true));
        card.addView(k.text("Votre inscription est validée. Utilisez le même compte pour payer vos formations et gérer vos transferts.",
                15, Kit.MUTED, false), k.top(8));
        TextView training = k.button("🎓  Payer une formation", Kit.RED, Color.WHITE);
        training.setTextSize(20);
        training.setPadding(k.dp(16), k.dp(26), k.dp(16), k.dp(26));
        training.setOnClickListener(v -> showTab("training"));
        card.addView(training, k.top(20));
        TextView transfers = k.button("💸  Transferts / encaissements", Kit.PRIMARY, Color.WHITE);
        transfers.setTextSize(20);
        transfers.setPadding(k.dp(16), k.dp(26), k.dp(16), k.dp(26));
        transfers.setOnClickListener(v -> showTab("collect"));
        card.addView(transfers, k.top(14));
        content.addView(card, k.top(0));
        // Service client : bien visible, juste sous les deux boutons
        content.addView(supportCard(true), k.top(14));
    }

    private String formatTrainingPrice(double amount, String currency) {
        if (!(amount > 0)) return "Prix à définir";
        String text = amount == Math.rint(amount)
                ? fmt(Math.round(amount))
                : BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString();
        return text + " " + currency;
    }

    private void showTrainings() {
        content.addView(k.text("Chargement des formations…", 14, Kit.MUTED, false));
        io.execute(() -> {
            try {
                JSONArray rows = api.trainingCatalog();
                main.post(() -> {
                    if (!"training".equals(tab)) return;
                    trainingRows = rows;
                    content.removeAllViews();
                    content.addView(k.text("Formations", 21, Kit.TEXT, true));
                    content.addView(k.text("Les tarifs viennent de Supabase. Le paiement est confirmé par SebPay avant l'ouverture du cours.",
                            13.5f, Kit.MUTED, false), k.top(5));
                    if (rows.length() == 0) {
                        content.addView(k.text("Aucune formation n'est configurée.", 14, Kit.MUTED, false), k.top(18));
                    }
                    final boolean admin = "admin".equals(role);
                    for (int i = 0; i < rows.length(); i++) {
                        JSONObject training = rows.optJSONObject(i);
                        if (training != null && isMainTraining(training)) content.addView(trainingCard(training), k.top(12));
                    }
                    boolean titreAutres = false;
                    for (int i = 0; i < rows.length(); i++) {
                        JSONObject training = rows.optJSONObject(i);
                        if (training == null || isMainTraining(training)
                                || Tranches.isTrancheId(training.optString("id", ""))) continue; // les tranches ne sont pas des formations à part
                        if (!titreAutres) {
                            titreAutres = true;
                            content.addView(k.text("Web, Telegram et paiements", 19, Kit.TEXT, true), k.top(24));
                            content.addView(k.text(admin
                                            ? "Chaque cours se vend séparément. Fixez le prix de chacun ci-dessous."
                                            : "Chaque cours se paie séparément et s'ouvre dès que le paiement est confirmé.",
                                    13.5f, Kit.MUTED, false), k.top(4));
                        }
                        content.addView(admin ? trainingCard(training) : trainingRow(training), k.top(10));
                    }
                    if (admin) content.addView(trainingRequestsSection(), k.top(24));
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (!"training".equals(tab)) return;
                    content.removeAllViews();
                    content.addView(k.text(errMsg(e), 14, Kit.RED, true));
                    content.addView(k.outlineButton("Réessayer", Kit.RED), k.top(12));
                    if (content.getChildCount() > 1) {
                        content.getChildAt(1).setOnClickListener(v -> showTrainings());
                    }
                });
            }
        });
    }

    /** Administrateur : demandes de formation, confirmation manuelle de l'accès. */
    private View trainingRequestsSection() {
        final LinearLayout wrap = k.vbox();
        wrap.addView(k.sectionLabel("Demandes de formation"));
        final TextView loading = k.text("Chargement…", 13.5f, Kit.MUTED, false);
        wrap.addView(loading, k.top(6));
        io.execute(() -> {
            try {
                final JSONArray rows = api.trainingRequests();
                main.post(() -> {
                    if (!"training".equals(tab)) return;
                    wrap.removeView(loading);
                    if (rows.length() == 0) {
                        wrap.addView(k.text("Aucune demande pour le moment. Elles apparaissent quand un utilisateur "
                                + "touche « Payer cette formation ».", 13.5f, Kit.MUTED, false), k.top(6));
                    }
                    for (int i = 0; i < rows.length(); i++) {
                        JSONObject r = rows.optJSONObject(i);
                        if (r != null) wrap.addView(trainingRequestCard(r), k.top(8));
                    }
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (!"training".equals(tab)) return;
                    loading.setText(errMsg(e));
                    loading.setTextColor(Kit.RED);
                });
            }
        });
        return wrap;
    }

    private View trainingRequestCard(final JSONObject r) {
        final String userId = str(r, "user_id");
        final String trainingId = str(r, "training_id");
        final String email = str(r, "email");
        final String name = str(r, "name");
        final boolean paid = r.optBoolean("paid", false);
        LinearLayout card = k.card();
        card.setPadding(k.dp(14), k.dp(14), k.dp(14), k.dp(14));
        LinearLayout top = k.hbox();
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(k.text(name.isEmpty() ? email : name, 15, Kit.TEXT, true), k.weight(1));
        top.addView(paid ? k.pill("✓ Accès confirmé", Kit.PRIMARY, Kit.PRIMARY_SOFT)
                : k.pill("À confirmer", Kit.AMBER, Kit.AMBER_SOFT), k.wrap());
        card.addView(top);
        String txLine;
        String tx = str(r, "tx_status");
        if ("approved".equals(tx)) txLine = "Paiement reçu";
        else if ("pending".equals(tx)) txLine = "Paiement en attente";
        else if ("rejected".equals(tx)) txLine = "Paiement refusé";
        else txLine = "Aucun paiement lancé";
        if (!str(r, "tx_amount").isEmpty()) txLine += " · " + str(r, "tx_amount") + " " + str(r, "tx_currency");
        card.addView(k.text(email + "\n" + str(r, "title") + "\n" + txLine + "\nDemande du " + when(str(r, "updated_at")),
                12.5f, Kit.MUTED, false), k.top(4));
        if (r.optBoolean("blocked", false)) {
            card.addView(k.text("Ce compte est bloqué.", 12.5f, Kit.RED, true), k.top(4));
        }
        if (paid) {
            TextView revoke = k.outlineButton("Retirer l'accès", Kit.RED);
            revoke.setOnClickListener(v -> confirmSheet("Retirer l'accès ?",
                    email + " ne pourra plus ouvrir « " + str(r, "title") + " ».", "Retirer", Kit.RED, () -> {
                        io.execute(() -> {
                            try {
                                api.trainingRevoke(userId, trainingId);
                                main.post(() -> {
                                    toast("Accès retiré.");
                                    if ("training".equals(tab)) showTab("training");
                                });
                            } catch (Exception e) {
                                main.post(() -> handleError(e, null));
                            }
                        });
                    }));
            card.addView(revoke, k.top(12));
        } else {
            final TextView grant = k.button("Confirmer l'accès", Kit.PRIMARY, Color.WHITE);
            grant.setOnClickListener(v -> confirmSheet("Confirmer l'accès ?",
                    "« " + str(r, "title") + " » sera débloquée pour " + email + " sans passer par le paiement.",
                    "Confirmer", Kit.PRIMARY, () -> {
                        k.busy(grant, true);
                        io.execute(() -> {
                            try {
                                api.trainingGrant(userId, trainingId);
                                main.post(() -> {
                                    toast("Accès confirmé.");
                                    if ("training".equals(tab)) showTab("training");
                                });
                            } catch (Exception e) {
                                main.post(() -> {
                                    k.busy(grant, false);
                                    handleError(e, null);
                                });
                            }
                        });
                    }));
            card.addView(grant, k.top(12));
        }
        return card;
    }

    /** Formation principale : tout le programme Android sur 15 jours. */
    private static boolean isMainTraining(JSONObject training) {
        return ANDROID_TRAINING_ID.equals(training.optString("id", ""));
    }

    private static String trainingIcon(String id) {
        switch (id) {
            case "web_publish": return "🌐";
            case "deploy_telegram": return "🤖";
            case "payment_link": return "🔗";
            case "payment_api": return "💳";
            default: return "🎓";
        }
    }

    private static int trainingColor(String id) {
        switch (id) {
            case "web_publish": return 0xFF2E6E4E;
            case "deploy_telegram": return 0xFF9AA63A;
            case "payment_link": return 0xFFE8742A;
            case "payment_api": return 0xFF3B9B5F;
            default: return Kit.PRIMARY;
        }
    }

    private static String trainingTitle(JSONObject training) {
        String id = training.optString("id", "");
        String title = training.optString("title", "");
        if (ANDROID_TRAINING_ID.equals(id) || title.isEmpty()) {
            return ANDROID_TRAINING_ID.equals(id) || id.isEmpty() ? "Programmation Android" : id;
        }
        return title;
    }

    private static String trainingLabel(String id) {
        switch (id) {
            case "web_publish": return "Créer et publier un site web";
            case "deploy_telegram": return "Déployer un site ou un bot Telegram";
            case "payment_link": return "Créer un lien de paiement";
            case "payment_api": return "Intégrer un paiement par API";
            default: return "Programmation Android";
        }
    }

    /**
     * Cours payant à part (Web, Telegram, paiements) : une ligne colorée, cliquable, avec son prix.
     * Payé : ouvre le cours. Non payé : ouvre le paiement. Le prix est fixé par l'administrateur.
     */
    private View trainingRow(final JSONObject training) {
        final String id = str(training, "id");
        final boolean paid = training.optBoolean("paid", false);
        final boolean payable = training.optDouble("amount") > 0 && training.optBoolean("enabled", true);
        final int color = trainingColor(id);

        LinearLayout row = k.vbox();
        row.setGravity(Gravity.CENTER);
        row.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(16));
        row.setBackground(k.box(color, color, 28));
        TextView t = k.text(trainingIcon(id) + "  " + trainingTitle(training), 16, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        row.addView(t);
        String second = paid ? "✓ Payé · Ouvrir le cours"
                : payable ? formatTrainingPrice(training.optDouble("amount"), str(training, "currency"))
                : "Tarif bientôt disponible";
        TextView sub = k.text(second, 14, Color.WHITE, false);
        sub.setGravity(Gravity.CENTER);
        row.addView(sub, k.top(4));

        row.setOnClickListener(v -> {
            if (paid) {
                openFormation(id);
            } else if (payable) {
                io.execute(() -> {
                    try {
                        api.trainingRequest(id);
                    } catch (Exception ignored) {
                        // la demande sera aussi enregistrée au lancement du paiement
                    }
                });
                showTrainingPayment(training);
            } else {
                toast("Le tarif de ce cours n'est pas encore disponible.");
            }
        });
        return row;
    }

    // ── Captures d'écran des cours (administrateur) : titre + image, rangées automatiquement dans la bonne section ──

    private void ajouterCaptureCours() {
        final EditText champ = k.field("Ex : Créer un dépôt GitHub", InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
                .setTitle("Titre de la capture")
                .setMessage("L'application cherche la partie du cours qui correspond à ce titre et y place la capture.")
                .setView(champ)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Choisir l'image", (dlg, which) -> {
                    final String t = champ.getText().toString().trim();
                    if (t.length() < 3) {
                        toast("Écrivez un titre (3 lettres au moins).");
                        return;
                    }
                    pickImage("Choisir la capture d'écran", uri -> traiterCaptureCours(t, uri));
                })
                .show();
    }

    private void traiterCaptureCours(final String titreCapture, final Uri uri) {
        toast("Préparation de la capture…");
        io.execute(() -> {
            try {
                final String b64 = encodeImage(uri);
                final List<Classeur.Choix> choix = Classeur.chercher(titreCapture);
                main.post(() -> deciderCaptureCours(titreCapture, b64, choix));
            } catch (Exception e) {
                main.post(() -> toast(errMsg(e)));
            }
        });
    }

    private void deciderCaptureCours(final String titreCapture, final String b64, final List<Classeur.Choix> choix) {
        if (choix.isEmpty()) {
            toast("Aucune partie du cours ne correspond à ce titre. Essayez avec d'autres mots.");
            return;
        }
        if (Classeur.sur(choix)) {
            envoyerCaptureCours(titreCapture, b64, choix.get(0));
            return;
        }
        String[] noms = new String[choix.size()];
        for (int i = 0; i < noms.length; i++) noms[i] = choix.get(i).libelle();
        new AlertDialog.Builder(this)
                .setTitle("Où placer cette capture ?")
                .setItems(noms, (dlg, which) -> envoyerCaptureCours(titreCapture, b64, choix.get(which)))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void envoyerCaptureCours(final String titreCapture, final String b64, final Classeur.Choix ch) {
        io.execute(() -> {
            try {
                api.addFormationCapture(ch.titreSection, titreCapture, b64);
                main.post(() -> {
                    Schema.rafraichir(this, ch.titreSection);
                    toast("Capture ajoutée dans : " + ch.libelle());
                });
            } catch (Exception e) {
                main.post(() -> toast(errMsg(e)));
            }
        });
    }

    private View trainingCard(final JSONObject training) {
        LinearLayout card = k.card();
        card.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(16));
        String title = trainingTitle(training);
        card.addView(k.text(trainingIcon(str(training, "id")) + "  " + title, 17, Kit.TEXT, true));
        TextView price = k.text(formatTrainingPrice(training.optDouble("amount"), str(training, "currency")), 18, Kit.RED, true);
        card.addView(price, k.top(8));

        if ("admin".equals(role)) {
            card.addView(k.text("Prix visible par les utilisateurs. Mettre 0 désactive les paiements."
                    + (isMainTraining(training)
                    ? " Les 3 tranches (2/4, la moitié du reste, le reste) se recalculent automatiquement." : ""),
                    12.5f, Kit.MUTED, false), k.top(4));
            EditText amount = k.field("Nouveau prix", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            amount.setText(training.optDouble("amount") > 0
                    ? BigDecimal.valueOf(training.optDouble("amount")).stripTrailingZeros().toPlainString() : "");
            EditText currency = k.field("Devise ISO, par exemple XOF", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            currency.setText(str(training, "currency").isEmpty() ? "XOF" : str(training, "currency"));
            card.addView(amount, k.top(10));
            card.addView(currency, k.top(8));
            TextView save = k.button("Enregistrer le prix", Kit.PRIMARY, Color.WHITE);
            card.addView(save, k.top(10));
            if (isMainTraining(training)) {
                // Administrateur : ajouter une capture d'écran (avec son titre) aux cours
                TextView capture = k.button("📷 Ajouter une capture d'écran aux cours", Kit.TEXT, Color.WHITE);
                capture.setOnClickListener(v -> ajouterCaptureCours());
                card.addView(capture, k.top(10));
            }
            final String trainingId = str(training, "id");
            save.setOnClickListener(v -> {
                String raw = amount.getText().toString().trim().replace(',', '.');
                double value;
                try {
                    value = raw.isEmpty() ? 0 : Double.parseDouble(raw);
                } catch (NumberFormatException e) {
                    toast("Saisissez un montant valide.");
                    return;
                }
                String cur = currency.getText().toString().trim().toUpperCase(Locale.ROOT);
                if (cur.length() != 3) {
                    toast("La devise doit être un code ISO de 3 lettres.");
                    return;
                }
                k.busy(save, true);
                io.execute(() -> {
                    try {
                        api.setTrainingPrice(trainingId, value, cur);
                        main.post(() -> {
                            toast(value > 0 ? "Prix enregistré et visible par les utilisateurs." : "Paiement désactivé.");
                            showTrainings();
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            toast(errMsg(e));
                            k.busy(save, false);
                        });
                    }
                });
            });
            return card;
        }

        final int level = isMainTraining(training) ? Tranches.level(trainingRows) : (training.optBoolean("paid", false) ? 3 : 0);
        if (level >= Tranches.COUNT) {
            card.addView(k.pill("✓  Formation déjà payée", Kit.PRIMARY, Kit.PRIMARY_SOFT), k.top(8));
            TextView open = k.button("Ouvrir la formation", Kit.PRIMARY, Color.WHITE);
            open.setOnClickListener(v -> openFormation(str(training, "id")));
            card.addView(open, k.top(10));
        } else if (level > 0) {
            // paiement par tranches en cours : accès partiel + bouton pour payer la tranche suivante
            card.addView(k.pill("Tranche " + level + "/3 payée · " + unlockLabel(level) + " débloqués",
                    Kit.AMBER, Kit.AMBER_SOFT), k.top(8));
            TextView open = k.button("Ouvrir mes cours", Kit.PRIMARY, Color.WHITE);
            open.setOnClickListener(v -> openFormation(str(training, "id")));
            card.addView(open, k.top(10));
            final JSONObject next = trancheRow(level + 1);
            if (next != null && next.optDouble("amount") > 0 && next.optBoolean("enabled", true)) {
                TextView payNext = k.button("Payer la tranche " + (level + 1) + "/3 · "
                        + formatTrainingPrice(next.optDouble("amount"), str(next, "currency")), Kit.RED, Color.WHITE);
                payNext.setOnClickListener(v -> recordAndPay(next));
                card.addView(payNext, k.top(10));
            } else {
                card.addView(k.text("Le tarif de la prochaine tranche n'est pas encore disponible.", 13, Kit.MUTED, false), k.top(8));
            }
        } else if (training.optDouble("amount") > 0 && training.optBoolean("enabled", true)) {
            TextView pay = k.button("Payer cette formation", Kit.RED, Color.WHITE);
            pay.setOnClickListener(v -> startTrainingPurchase(training));
            card.addView(pay, k.top(12));
        } else {
            card.addView(k.text("Le tarif n'est pas encore disponible.", 13, Kit.MUTED, false), k.top(8));
        }
        return card;
    }

    // ------------------------------------------------------------------ paiement par tranches

    /** Dernière liste du catalogue reçue (formations + lignes de tranches). */
    private JSONArray trainingRows = new JSONArray();

    /** Ligne du catalogue de la tranche k (1 à 3), ou null si les tranches ne sont pas installées sur le serveur. */
    private JSONObject trancheRow(int k) {
        String id = Tranches.idOf(k);
        for (int i = 0; i < trainingRows.length(); i++) {
            JSONObject r = trainingRows.optJSONObject(i);
            if (r != null && id.equals(r.optString("id", ""))) return r;
        }
        return null;
    }

    /** Le choix « complet ou par tranche » n'est proposé que si les 3 tranches existent, ont un prix et sont actives. */
    private boolean tranchesAvailable() {
        for (int i = 1; i <= Tranches.COUNT; i++) {
            JSONObject r = trancheRow(i);
            if (r == null || !(r.optDouble("amount") > 0) || !r.optBoolean("enabled", true)) return false;
        }
        return true;
    }

    private static String unlockLabel(int level) {
        return level >= Tranches.COUNT ? "tous les cours" : level == 2 ? "2/3 des cours" : "1/3 des cours";
    }

    /** Enregistre la demande (visible par l'administrateur) puis ouvre l'écran de paiement. */
    private void recordAndPay(final JSONObject training) {
        final String id = str(training, "id");
        io.execute(() -> {
            try {
                api.trainingRequest(id);
            } catch (Exception ignored) {
                // la demande sera aussi enregistrée au lancement du paiement
            }
        });
        showTrainingPayment(training);
    }

    /** Touche « Payer » : formation principale = choix paiement complet / par tranche ; sinon paiement direct. */
    private void startTrainingPurchase(final JSONObject training) {
        if (!isMainTraining(training) || !tranchesAvailable()) {
            recordAndPay(training);
            return;
        }
        final JSONObject t1 = trancheRow(1), t2 = trancheRow(2), t3 = trancheRow(3);
        final String cur = str(training, "currency");
        LinearLayout box = k.vbox();
        box.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
        box.addView(k.text("Comment voulez-vous payer ?", 20, Kit.TEXT, true));
        box.addView(k.text(trainingTitle(training), 14, Kit.MUTED, false), k.top(4));
        TextView full = k.button("Payer complet · " + formatTrainingPrice(training.optDouble("amount"), cur),
                Kit.RED, Color.WHITE);
        box.addView(full, k.top(16));
        TextView part = k.outlineButton("Payer par tranche (3 fois)", Kit.PRIMARY);
        box.addView(part, k.top(10));
        box.addView(k.text(
                "Tranche 1 : " + formatTrainingPrice(t1.optDouble("amount"), cur) + " → " + unlockLabel(1)
                        + "\nTranche 2 : " + formatTrainingPrice(t2.optDouble("amount"), cur) + " → " + unlockLabel(2)
                        + "\nTranche 3 : " + formatTrainingPrice(t3.optDouble("amount"), cur) + " → " + unlockLabel(3),
                13.5f, Kit.MUTED, false), k.top(10));
        TextView cancel = k.outlineButton("Annuler", Kit.MUTED);
        box.addView(cancel, k.top(14));
        final Dialog d = sheet(box, 0);
        full.setOnClickListener(v -> {
            d.dismiss();
            recordAndPay(training);
        });
        part.setOnClickListener(v -> {
            d.dismiss();
            recordAndPay(t1);
        });
        cancel.setOnClickListener(v -> d.dismiss());
        d.show();
    }

    private void showTrainingPayment(JSONObject training) {
        stopPolling();
        tab = "training_payment";
        updateNavVisibility();
        headTitle.setText("Paiement de formation");
        headSub.setText("L'accès sera vérifié sur le serveur après le paiement");
        content.removeAllViews();
        TextView back = k.outlineButton("←  Retour aux formations", Kit.MUTED);
        back.setOnClickListener(v -> showTab("training"));
        content.addView(back);
        LinearLayout resume = k.card();
        resume.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(16));
        resume.addView(k.text(trainingIcon(str(training, "id")) + "  " + trainingTitle(training), 18, Kit.TEXT, true));
        resume.addView(k.text(formatTrainingPrice(training.optDouble("amount"), str(training, "currency")),
                17, Kit.RED, true), k.top(6));
        final int trancheNo = Tranches.numberOf(str(training, "id"));
        if (trancheNo > 0) {
            resume.addView(k.text("Tranche " + trancheNo + " sur 3 · après paiement : " + unlockLabel(trancheNo) + " débloqués",
                    13.5f, Kit.MUTED, false), k.top(4));
        }
        content.addView(resume, k.top(12));
        TrainingPaymentForm form = new TrainingPaymentForm(training);
        content.addView(form.build(), k.top(12));
        form.selectInitial();
    }

    /** Écran de la formation (pour une tranche : la formation principale). Null si elle n'est pas dans cette version. */
    private Intent formationIntent(String trainingId) {
        String id = Tranches.isTrancheId(trainingId) ? ANDROID_TRAINING_ID : trainingId;
        switch (id) {
            case ANDROID_TRAINING_ID:
                return new Intent(this, FormationActivity.class);
            case "web_publish":
                return new Intent(this, ModuleActivity.class).putExtra("index", Modules.BONUS);
            case "deploy_telegram":
                return new Intent(this, CoursAvanceActivity.class).putExtra("index", 0);
            case "payment_link":
                return new Intent(this, CoursAvanceActivity.class).putExtra("index", 1);
            case "payment_api":
                return new Intent(this, CoursAvanceActivity.class).putExtra("index", 2);
            default:
                return null;
        }
    }

    /**
     * Ouvre la formation. L'écran reçoit « tranche_level » (1, 2 ou 3 ; 3 = tout débloqué) :
     * Tranches.unlockedCourses(nombreDeCours, niveau) donne le nombre de cours accessibles.
     */
    private void openFormation(String trainingId) {
        final Intent target = formationIntent(trainingId);
        if (target == null) {
            toast("Cette formation n'est pas installée dans cette version.");
            return;
        }
        io.execute(() -> {
            try {
                final int level = ANDROID_TRAINING_ID.equals(trainingId)
                        ? api.trainingLevel() : (api.hasTrainingAccess(trainingId) ? Tranches.COUNT : 0);
                main.post(() -> {
                    if (level <= 0) {
                        toast("La formation reste verrouillée jusqu'à la confirmation du paiement.");
                        showTrainings();
                        return;
                    }
                    startActivity(target.putExtra("tranche_level", level));
                });
            } catch (Exception e) {
                main.post(() -> toast("Impossible de vérifier l'accès : " + errMsg(e)));
            }
        });
    }

    private final class TrainingPaymentForm {
        final JSONObject training;
        final LinearLayout box = k.vbox();
        final LinearLayout operatorBox = k.vbox();
        final List<JSONObject> ops = new ArrayList<>();
        final TextView countryFlag = k.text("", 26, Kit.TEXT, false);
        final TextView countryName = k.text("Choisir un pays", 15, Kit.TEXT, true);
        final EditText phone = k.field("Numéro Mobile Money", InputType.TYPE_CLASS_PHONE);
        final EditText otp = k.field("Code OTP de l'opérateur", InputType.TYPE_CLASS_NUMBER);
        final TextView localPrice = k.text("Choisissez votre pays pour calculer le montant.", 16, Kit.RED, true);
        final TextView phonePrefix = k.text("", 15, Kit.TEXT, true);
        final TextView pay = k.button("Continuer vers le paiement", Kit.RED, Color.WHITE);
        final StatusBox status = new StatusBox();
        Countries.Country country;
        JSONObject quote;
        int opIndex;
        int requestId;

        TrainingPaymentForm(JSONObject training) {
            this.training = training;
        }

        View build() {
            box.addView(k.text(str(training, "title"), 19, Kit.TEXT, true));
            box.addView(k.text((Tranches.isTrancheId(str(training, "id")) ? "Montant de la tranche : " : "Prix de la formation : ") +
                    formatTrainingPrice(training.optDouble("amount"), str(training, "currency")),
                    15, Kit.RED, true), k.top(6));
            box.addView(k.sectionLabel("Pays du numéro qui paie"), k.top(18));

            LinearLayout selector = k.hbox();
            selector.setGravity(Gravity.CENTER_VERTICAL);
            selector.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(12));
            selector.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 14));
            selector.addView(countryFlag, new LinearLayout.LayoutParams(k.dp(42), ViewGroup.LayoutParams.WRAP_CONTENT));
            selector.addView(countryName, k.weight(1));
            selector.addView(k.icon(Kit.IconView.CHEVRON, 20, Kit.MUTED), k.size(20, 20));
            selector.setOnClickListener(v -> pickCountry(country, picked -> selectCountry(picked, countryFlag, countryName)));
            box.addView(selector, k.top(8));
            box.addView(localPrice, k.top(10));

            box.addView(k.sectionLabel("Réseau Mobile Money"), k.top(18));
            box.addView(operatorBox, k.top(8));

            LinearLayout phoneRow = k.hbox();
            phoneRow.setGravity(Gravity.CENTER_VERTICAL);
            phonePrefix.setGravity(Gravity.CENTER);
            phonePrefix.setPadding(k.dp(12), 0, k.dp(12), 0);
            phonePrefix.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 12));
            phoneRow.addView(phonePrefix, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LinearLayout.LayoutParams pp = k.weight(1);
            pp.leftMargin = k.dp(8);
            phoneRow.addView(phone, pp);
            box.addView(k.sectionLabel("Numéro qui sera débité"), k.top(18));
            box.addView(phoneRow, k.top(8));
            otp.setVisibility(View.GONE);
            box.addView(otp, k.top(8));

            pay.setOnClickListener(v -> beginPayment());
            pay.setEnabled(false);
            box.addView(pay, k.top(18));
            box.addView(status.box, k.top(12));
            return box;
        }

        void selectInitial() {
            String iso = getSharedPreferences(PREFS_UI, MODE_PRIVATE).getString("country", "BJ");
            Countries.Country selected = Countries.byIso(iso);
            selectCountry(selected != null ? selected : Countries.FEATURED.get(0), countryFlag, countryName);
        }

        void selectCountry(final Countries.Country selected, final TextView flag, final TextView countryName) {
            country = selected;
            getSharedPreferences(PREFS_UI, MODE_PRIVATE).edit().putString("country", selected.iso).apply();
            flag.setText(selected.flag());
            countryName.setText(selected.name + "  ·  +" + selected.dial + "  ·  " + selected.currency);
            phonePrefix.setText(selected.flag() + "  +" + selected.dial);
            pay.setEnabled(false);
            localPrice.setText("Calcul du prix en " + selected.currency + "…");
            operatorBox.removeAllViews();
            operatorBox.addView(k.text("Recherche des réseaux disponibles…", 13.5f, Kit.MUTED, false));
            final int mine = ++requestId;
            io.execute(() -> {
                try {
                    JSONArray available = api.operators(selected.iso);
                    JSONObject price = api.trainingQuote(str(training, "id"), selected.iso);
                    main.post(() -> {
                        if (mine != requestId || !"training_payment".equals(tab)) return;
                        quote = price;
                        ops.clear();
                        for (int i = 0; i < available.length(); i++) {
                            JSONObject op = available.optJSONObject(i);
                            if (op != null && !str(op, "slug").isEmpty()) ops.add(op);
                        }
                        localPrice.setText("Montant à payer : " + fmt(price.optLong("amount")) + " " + price.optString("currency"));
                        if (ops.isEmpty()) {
                            operatorBox.removeAllViews();
                            operatorBox.addView(k.text("SebPay ne propose pas de paiement Mobile Money pour ce pays. "
                                    + "Choisissez un pays pris en charge pour payer la formation.",
                                    13, Kit.AMBER, true));
                            return;
                        }
                        renderOperators();
                        pay.setEnabled(true);
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        if (mine != requestId || !"training_payment".equals(tab)) return;
                        operatorBox.removeAllViews();
                        operatorBox.addView(k.text(errMsg(e), 13.5f, Kit.RED, true));
                    });
                }
            });
        }

        void renderOperators() {
            operatorBox.removeAllViews();
            opIndex = 0;
            HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout chipsRow = k.hbox();
            hs.addView(chipsRow);
            final TextView[] chips = new TextView[ops.size()];
            for (int i = 0; i < ops.size(); i++) {
                JSONObject op = ops.get(i);
                chips[i] = k.chip(str(op, "name").isEmpty() ? str(op, "slug") : str(op, "name"), i == 0);
                LinearLayout.LayoutParams lp = k.wrap();
                lp.rightMargin = k.dp(8);
                chipsRow.addView(chips[i], lp);
                final int index = i;
                chips[i].setOnClickListener(v -> {
                    opIndex = index;
                    for (int j = 0; j < chips.length; j++) k.styleChip(chips[j], j == index);
                    otp.setVisibility(ops.get(index).optBoolean("otp_required", false) ? View.VISIBLE : View.GONE);
                });
            }
            operatorBox.addView(hs);
            otp.setVisibility(ops.get(0).optBoolean("otp_required", false) ? View.VISIBLE : View.GONE);
        }

        void beginPayment() {
            if (country == null || quote == null || ops.isEmpty()) {
                status.warn("Choisissez un pays et un réseau pris en charge.");
                return;
            }
            final String number = phone.getText().toString().trim();
            final JSONObject op = ops.get(opIndex);
            final String code = otp.getText().toString().trim();
            if (number.isEmpty()) {
                status.warn("Saisissez le numéro Mobile Money à débiter.");
                return;
            }
            if (op.optBoolean("otp_required", false) && code.isEmpty()) {
                status.warn("Saisissez le code OTP demandé par votre opérateur.");
                return;
            }
            LinearLayout confirm = k.vbox();
            confirm.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
            confirm.addView(k.text("Confirmer le paiement", 20, Kit.TEXT, true));
            confirm.addView(k.text(fmt(quote.optLong("amount")) + " " + quote.optString("currency"),
                    30, Kit.RED, true), k.top(12));
            confirm.addView(k.text(str(training, "title"), 15, Kit.TEXT, true), k.top(6));
            confirm.addView(k.text(country.flag() + "  " + country.name + " · "
                    + (str(op, "name").isEmpty() ? str(op, "slug") : str(op, "name"))
                    + " · +" + country.dial + " " + number,
                    13.5f, Kit.MUTED, false), k.top(8));
            LinearLayout buttons = k.hbox();
            TextView cancel = k.outlineButton("Annuler", Kit.MUTED);
            TextView confirmButton = k.button("Payer", Kit.RED, Color.WHITE);
            buttons.addView(cancel, k.weight(1));
            LinearLayout.LayoutParams confirmLp = k.weight(1);
            confirmLp.leftMargin = k.dp(10);
            buttons.addView(confirmButton, confirmLp);
            confirm.addView(buttons, k.top(18));
            Dialog dialog = sheet(confirm, 0);
            cancel.setOnClickListener(v -> dialog.dismiss());
            confirmButton.setOnClickListener(v -> {
                dialog.dismiss();
                submitPayment(number, op, code, quote.optLong("amount"));
            });
            dialog.show();
        }

        void submitPayment(String number, JSONObject op, String code, long quotedAmount) {
            k.busy(pay, true);
            status.loading("Création du paiement…");
            final String id = str(training, "id");
            final String target = (str(op, "name").isEmpty() ? str(op, "slug") : str(op, "name"))
                    + " · +" + country.dial + " " + number;
            io.execute(() -> {
                try {
                    JSONObject transaction = api.trainingPay(id, country.iso, str(op, "slug"),
                            number, code, quotedAmount);
                    final String reference = transaction.getString("external_reference");
                    final String link = transaction.isNull("provider_link") ? "" : transaction.optString("provider_link", "");
                    main.post(() -> {
                        status.loading(link.isEmpty()
                                ? "Demande envoyée : confirmez sur votre téléphone…"
                                : "Finalisez le paiement dans la page de l'opérateur qui s'ouvre…");
                        if (!link.isEmpty()) {
                            try {
                                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
                            } catch (ActivityNotFoundException e) {
                                copy("Lien de paiement", link);
                                toast("Aucune application ne peut ouvrir ce lien : il a été copié.");
                            }
                        }
                        Tracker tracker = new Tracker(false, str(training, "title"), true);
                        tracker.update(transaction);
                        tracker.show();
                        startPolling(reference, status, pay, false, tracker, id);
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        handleError(e, status);
                        k.busy(pay, false);
                    });
                }
            });
        }
    }

    // ------------------------------------------------------------------ formulaire encaisser / décaisser

    private final class Form {
        final boolean payout;
        final LinearLayout box = k.vbox();
        final LinearLayout body = k.vbox();
        final List<JSONObject> ops = new ArrayList<>();
        Countries.Country country;
        int opIndex = 0;
        int token = 0;
        TextView flagView, nameView, subView;

        Form(boolean payout) {
            this.payout = payout;
        }

        View build() {
            box.addView(k.sectionLabel("Pays"));
            LinearLayout sel = k.hbox();
            sel.setGravity(Gravity.CENTER_VERTICAL);
            sel.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(12));
            sel.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 14));
            flagView = k.text("", 28, Kit.TEXT, false);
            sel.addView(flagView, new LinearLayout.LayoutParams(k.dp(44), ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout mid = k.vbox();
            nameView = k.text("", 16, Kit.TEXT, true);
            subView = k.text("", 13, Kit.MUTED, false);
            mid.addView(nameView);
            mid.addView(subView);
            sel.addView(mid, k.weight(1));
            sel.addView(k.icon(Kit.IconView.CHEVRON, 20, Kit.MUTED), k.size(20, 20));
            sel.setOnClickListener(v -> pickCountry(country, picked -> selectCountry(picked)));
            box.addView(sel, k.top(8));
            box.addView(body, k.top(0));
            return box;
        }

        void selectInitial() {
            String iso = getSharedPreferences(PREFS_UI, MODE_PRIVATE).getString("country", "BJ");
            Countries.Country c = Countries.byIso(iso);
            selectCountry(c != null ? c : Countries.FEATURED.get(0));
        }

        void selectCountry(final Countries.Country c) {
            country = c;
            getSharedPreferences(PREFS_UI, MODE_PRIVATE).edit().putString("country", c.iso).apply();
            flagView.setText(c.flag());
            nameView.setText(c.name);
            subView.setText("+" + c.dial + "  ·  " + c.currency);
            final int my = ++token;
            JSONArray cached = opsCache.get(c.iso);
            if (cached != null) {
                applyOps(cached);
                return;
            }
            renderLoading();
            io.execute(() -> {
                try {
                    final JSONArray arr = api.operators(c.iso);
                    main.post(() -> {
                        if (my != token) return;
                        opsCache.put(c.iso, arr);
                        applyOps(arr);
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        if (my == token) renderError(e);
                    });
                }
            });
        }

        /** Pays accepté par SebPay = SebPay renvoie au moins un réseau. Sinon : BNB uniquement. */
        void applyOps(JSONArray arr) {
            ops.clear();
            if (!payout) arr = withWave(country.iso, arr); // Wave : lien de paiement, même si SebPay ne le connaît pas
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && !str(o, "slug").isEmpty()) ops.add(o);
            }
            if (ops.isEmpty()) renderBnb();
            else renderMobile();
        }

        void renderLoading() {
            body.removeAllViews();
            LinearLayout row = k.hbox();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(k.dp(4), k.dp(26), k.dp(4), k.dp(8));
            ProgressBar pb = new ProgressBar(MainActivity.this);
            pb.setIndeterminateTintList(ColorStateList.valueOf(Kit.PRIMARY));
            row.addView(pb, k.size(22, 22));
            LinearLayout.LayoutParams tp = k.wrap();
            tp.leftMargin = k.dp(12);
            row.addView(k.text("Recherche des réseaux disponibles…", 14.5f, Kit.MUTED, false), tp);
            body.addView(row, k.top(0));
        }

        void renderError(Exception e) {
            if (!api.isLoggedIn()) {
                showLogin();
                toast(errMsg(e));
                return;
            }
            body.removeAllViews();
            LinearLayout err = k.vbox();
            err.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(16));
            err.setBackground(k.box(Kit.RED_SOFT, 0, 14));
            err.addView(k.text(errMsg(e), 14, Kit.RED, true));
            TextView retry = k.outlineButton("Réessayer", Kit.RED);
            retry.setOnClickListener(v -> selectCountry(country));
            err.addView(retry, k.top(12));
            body.addView(err, k.top(18));
        }

        // ---------------------------------------------------------- BNB (pays non pris en charge par SebPay)

        void renderBnb() {
            body.removeAllViews();
            final Countries.Country c = country;
            LinearLayout card = k.vbox();
            card.setBackground(k.box(Kit.BNB_DARK, 0, 22));
            card.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
            card.setElevation(k.dp(3));

            LinearLayout head = k.hbox();
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView logo = k.text("\u25C6", 22, Kit.BNB_DARK, true);
            logo.setGravity(Gravity.CENTER);
            logo.setBackground(k.circle(Kit.BNB));
            head.addView(logo, k.size(46, 46));
            LinearLayout t = k.vbox();
            t.addView(k.text("Paiement en BNB uniquement", 17, Color.WHITE, true));
            t.addView(k.text("BNB Smart Chain  \u00B7  BEP-20", 12.5f, Kit.BNB, true));
            LinearLayout.LayoutParams tp = k.weight(1);
            tp.leftMargin = k.dp(12);
            head.addView(t, tp);
            card.addView(head);

            card.addView(k.text(c.flag() + "  " + c.name + " n'est pas pris en charge en Mobile Money. "
                    + (payout
                    ? "Le décaissement Mobile Money est donc impossible pour ce pays."
                    : "Vous payez en crypto-monnaie BNB ; choisissez ci-dessous le pays et le réseau Mobile Money qui recevront l'argent."), 14, 0xFFC9CED6, false), k.top(14));

            if (!payout) {
                LinearLayout slot = k.vbox();
                card.addView(slot, k.top(0));
                cryptoForm(slot, c);
            }

            card.addView(k.text("Envoyez uniquement du BNB sur le réseau BNB Smart Chain (BEP-20). "
                    + "Tout autre actif ou réseau serait définitivement perdu.", 12.5f, 0xFF9AA1AD, false), k.top(16));
            body.addView(card, k.top(18));
        }

        // ---------------------------------------------------------- Mobile Money

        void renderMobile() {
            body.removeAllViews();
            opIndex = 0;
            final Countries.Country c = country;

            body.addView(k.sectionLabel(payout ? "Réseau Mobile Money" : "Réseau du numéro qui paie"), k.top(20));
            HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout chipRow = k.hbox();
            hs.addView(chipRow);
            final TextView[] chips = new TextView[ops.size()];
            for (int i = 0; i < ops.size(); i++) {
                JSONObject o = ops.get(i);
                chips[i] = k.chip(str(o, "name").isEmpty() ? str(o, "slug") : str(o, "name"), i == 0);
                LinearLayout.LayoutParams cp = k.wrap();
                cp.rightMargin = k.dp(8);
                chipRow.addView(chips[i], cp);
            }
            body.addView(hs, k.top(8));

            final TextView otpHint = k.text("", 13, Kit.AMBER, true);
            otpHint.setPadding(k.dp(14), k.dp(11), k.dp(14), k.dp(11));
            otpHint.setBackground(k.box(Kit.AMBER_SOFT, 0, 12));
            otpHint.setVisibility(View.GONE);
            body.addView(otpHint, k.top(10));

            final EditText who = k.field("Nom complet du bénéficiaire",
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            if (payout) {
                body.addView(k.sectionLabel("Bénéficiaire"), k.top(18));
                body.addView(who, k.top(8));
            }

            body.addView(k.sectionLabel(payout ? "Numéro de téléphone" : "Numéro qui paie (débité de son compte Mobile Money)"), k.top(18));
            LinearLayout phoneRow = k.hbox();
            TextView prefix = k.text(c.flag() + "  +" + c.dial, 16, Kit.TEXT, true);
            prefix.setGravity(Gravity.CENTER);
            prefix.setPadding(k.dp(14), 0, k.dp(14), 0);
            prefix.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 12));
            phoneRow.addView(prefix, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            final EditText phone = k.field("Numéro", InputType.TYPE_CLASS_PHONE);
            LinearLayout.LayoutParams pp = k.weight(1);
            pp.leftMargin = k.dp(8);
            phoneRow.addView(phone, pp);
            body.addView(phoneRow, k.top(8));

            // Encaissement : second numéro = celui qui reçoit l'argent directement (versé automatiquement après le paiement).
            // Son pays peut être différent de celui du numéro qui paie (ex. Bénin -> Côte d'Ivoire).
            final int[] rIdx = {0};
            final Countries.Country[] rCty = {c};
            final List<JSONObject> rOps = new ArrayList<>();
            final EditText rWho = k.field("Nom complet du bénéficiaire",
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            final EditText rPhone = k.field("Numéro", InputType.TYPE_CLASS_PHONE);
            if (!payout) {
                body.addView(k.sectionLabel("Numéro qui reçoit l'argent"), k.top(22));
                body.addView(k.text("Il reçoit directement le montant dès que le paiement réussit. "
                        + "Son pays peut être différent.", 12.5f, Kit.MUTED, false), k.top(2));
                LinearLayout rSel = k.hbox();
                rSel.setGravity(Gravity.CENTER_VERTICAL);
                rSel.setPadding(k.dp(14), k.dp(10), k.dp(14), k.dp(10));
                rSel.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 14));
                final TextView rFlag = k.text(c.flag(), 24, Kit.TEXT, false);
                rSel.addView(rFlag, new LinearLayout.LayoutParams(k.dp(40), ViewGroup.LayoutParams.WRAP_CONTENT));
                final TextView rName = k.text(c.name, 15, Kit.TEXT, true);
                rSel.addView(rName, k.weight(1));
                rSel.addView(k.icon(Kit.IconView.CHEVRON, 20, Kit.MUTED), k.size(20, 20));
                body.addView(rSel, k.top(8));
                final LinearLayout rBox = k.vbox();
                body.addView(rBox, k.top(0));

                final Runnable[] reload = new Runnable[1];
                final Consumer<JSONArray> renderR = arr -> {
                    rOps.clear();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o != null && !str(o, "slug").isEmpty()) rOps.add(o);
                    }
                    rIdx[0] = 0;
                    rBox.removeAllViews();
                    if (rOps.isEmpty()) {
                        rBox.addView(k.text(rCty[0].name + " n'est pas pris en charge en Mobile Money : "
                                + "choisissez un autre pays pour le numéro qui reçoit.", 13, Kit.AMBER, true), k.top(10));
                        return;
                    }
                    HorizontalScrollView rhs = new HorizontalScrollView(MainActivity.this);
                    rhs.setHorizontalScrollBarEnabled(false);
                    LinearLayout rRow = k.hbox();
                    rhs.addView(rRow);
                    final TextView[] rChips = new TextView[rOps.size()];
                    for (int i = 0; i < rOps.size(); i++) {
                        JSONObject o = rOps.get(i);
                        rChips[i] = k.chip(str(o, "name").isEmpty() ? str(o, "slug") : str(o, "name"), i == 0);
                        LinearLayout.LayoutParams cp = k.wrap();
                        cp.rightMargin = k.dp(8);
                        rRow.addView(rChips[i], cp);
                        final int idx = i;
                        rChips[i].setOnClickListener(v -> {
                            rIdx[0] = idx;
                            for (int j = 0; j < rChips.length; j++) k.styleChip(rChips[j], j == idx);
                        });
                    }
                    rBox.addView(rhs, k.top(10));
                    if (rWho.getParent() != null) ((ViewGroup) rWho.getParent()).removeView(rWho);
                    rBox.addView(rWho, k.top(10));
                    LinearLayout rPhoneRow = k.hbox();
                    TextView rPrefix = k.text(rCty[0].flag() + "  +" + rCty[0].dial, 16, Kit.TEXT, true);
                    rPrefix.setGravity(Gravity.CENTER);
                    rPrefix.setPadding(k.dp(14), 0, k.dp(14), 0);
                    rPrefix.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 12));
                    rPhoneRow.addView(rPrefix, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
                    if (rPhone.getParent() != null) ((ViewGroup) rPhone.getParent()).removeView(rPhone);
                    LinearLayout.LayoutParams rpp = k.weight(1);
                    rpp.leftMargin = k.dp(8);
                    rPhoneRow.addView(rPhone, rpp);
                    rBox.addView(rPhoneRow, k.top(10));
                };
                reload[0] = () -> {
                    final Countries.Country rc0 = rCty[0];
                    rFlag.setText(rc0.flag());
                    rName.setText(rc0.name + "  ·  +" + rc0.dial + "  ·  " + rc0.currency);
                    JSONArray cached = opsCache.get(rc0.iso);
                    if (cached != null) {
                        renderR.accept(cached);
                        return;
                    }
                    rBox.removeAllViews();
                    rBox.addView(k.text("Recherche des réseaux disponibles…", 13.5f, Kit.MUTED, false), k.top(12));
                    io.execute(() -> {
                        try {
                            final JSONArray arr = api.operators(rc0.iso);
                            main.post(() -> {
                                if (rCty[0] != rc0) return;
                                opsCache.put(rc0.iso, arr);
                                renderR.accept(arr);
                            });
                        } catch (Exception e) {
                            main.post(() -> {
                                if (rCty[0] != rc0) return;
                                rBox.removeAllViews();
                                rBox.addView(k.text(errMsg(e), 13.5f, Kit.RED, true), k.top(12));
                            });
                        }
                    });
                };
                rSel.setOnClickListener(v -> pickCountry(rCty[0], picked -> {
                    rCty[0] = picked;
                    reload[0].run();
                }));
                reload[0].run();
            }

            body.addView(k.sectionLabel("Montant"), k.top(18));
            LinearLayout amountCard = k.vbox();
            amountCard.setPadding(k.dp(16), k.dp(12), k.dp(16), k.dp(14));
            amountCard.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 14));
            LinearLayout amountRow = k.hbox();
            amountRow.setGravity(Gravity.CENTER_VERTICAL);
            final EditText amount = new EditText(MainActivity.this);
            amount.setBackground(null);
            amount.setHint("0");
            amount.setHintTextColor(0xFFB5C0BB);
            amount.setTextColor(Kit.TEXT);
            amount.setTextSize(30);
            amount.setTypeface(Typeface.DEFAULT_BOLD);
            amount.setSingleLine(true);
            amount.setInputType(InputType.TYPE_CLASS_NUMBER);
            amount.setKeyListener(DigitsKeyListener.getInstance("0123456789 "));
            amount.setRawInputType(InputType.TYPE_CLASS_NUMBER); // clavier numérique malgré l'espace autorisé
            amount.setPadding(0, 0, 0, 0);
            amount.addTextChangedListener(new TextWatcher() {
                private boolean editing;

                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int n) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int n) {
                }

                @Override
                public void afterTextChanged(Editable e) {
                    if (editing) return;
                    editing = true;
                    String digits = e.toString().replaceAll("\\D", "");
                    if (digits.length() > 12) digits = digits.substring(0, 12);
                    String f = group(digits, " ");
                    if (!f.equals(e.toString())) e.replace(0, e.length(), f);
                    editing = false;
                }
            });
            amountRow.addView(amount, k.weight(1));
            amountRow.addView(k.text(c.currency, 16, Kit.MUTED, true), k.wrap());
            amountCard.addView(amountRow);

            HorizontalScrollView qs = new HorizontalScrollView(MainActivity.this);
            qs.setHorizontalScrollBarEnabled(false);
            LinearLayout qRow = k.hbox();
            qs.addView(qRow);
            int[] presets = BIG_CURRENCIES.contains(c.currency)
                    ? new int[]{1000, 2000, 5000, 10000, 25000, 50000}
                    : new int[]{10, 20, 50, 100, 200, 500};
            for (final int p : presets) {
                TextView q = k.text(group(String.valueOf(p), " "), 13, Kit.PRIMARY, true);
                q.setPadding(k.dp(12), k.dp(7), k.dp(12), k.dp(7));
                q.setBackground(k.box(Kit.PRIMARY_SOFT, 0, 16));
                LinearLayout.LayoutParams qp = k.wrap();
                qp.rightMargin = k.dp(8);
                qRow.addView(q, qp);
                q.setOnClickListener(v -> {
                    amount.setText(group(String.valueOf(p), " "));
                    amount.setSelection(amount.getText().length());
                });
            }
            amountCard.addView(qs, k.top(10));
            body.addView(amountCard, k.top(8));

            final EditText otp = k.field("Code OTP de l'opérateur", InputType.TYPE_CLASS_NUMBER);
            otp.setVisibility(View.GONE);
            if (!payout) body.addView(otp, k.top(10));

            final TextView test = k.outlineButton(payout ? "Tester le décaissement" : "Tester l'encaissement et le versement", Kit.PRIMARY);
            body.addView(test, k.top(22));
            final TextView go = k.button(payout ? "Décaisser" : "Encaisser", payout ? Kit.RED : Kit.PRIMARY, Color.WHITE);
            body.addView(go, k.top(10));
            final StatusBox status = new StatusBox();
            body.addView(status.box, k.top(12));

            // Bouton « Tester » : vérifie l'encaissement ET le versement (ou le décaissement) sans rien envoyer.
            test.setOnClickListener(v -> {
                final JSONObject top = ops.get(opIndex);
                final String tslug = str(top, "slug");
                if (!payout && top.optBoolean("wave_link", false)) {
                    status.warn("Wave fonctionne par lien de paiement : il n'y a pas de test d'API.");
                    return;
                }
                JSONObject trc = null;
                if (!payout) {
                    if (rOps.isEmpty()) {
                        status.warn("Choisissez un pays pris en charge pour le numéro qui reçoit.");
                        return;
                    }
                    try {
                        JSONObject ro = rOps.get(rIdx[0]);
                        trc = new JSONObject().put("country", rCty[0].iso).put("operator", str(ro, "slug"));
                    } catch (Exception ignored) {
                        status.warn("Numéro qui reçoit invalide.");
                        return;
                    }
                }
                final JSONObject trcp = trc;
                final String tDigits = amount.getText().toString().replaceAll("\\D", "");
                final long tAmount = tDigits.isEmpty() || tDigits.length() > 15 ? 0 : Long.parseLong(tDigits);
                final String tPhone = phone.getText().toString().trim();
                final String tName = who.getText().toString().trim();
                k.busy(test, true);
                status.loading(payout ? "Test du décaissement…" : "Test de l'encaissement et du versement…");
                io.execute(() -> {
                    try {
                        JSONArray problems = payout ? api.preflightPayout(c.iso, tslug, tAmount, tPhone, tName.isEmpty() ? null : tName) : api.preflight(c.iso, tslug, trcp);
                        if (problems.length() == 0) {
                            main.post(() -> {
                                status.ok(payout ? "Test réussi : le décaissement répond pour ce réseau. Le solde du wallet n'est pas vérifié par ce test."
                                        : "Test réussi : l'encaissement et le versement sont disponibles. Vous pouvez encaisser.");
                                k.busy(test, false);
                            });
                        } else {
                            StringBuilder sbt = new StringBuilder(payout ? "Test échoué (décaissement) :" : "Test échoué :");
                            for (int i = 0; i < problems.length(); i++) sbt.append("\n• ").append(problems.optString(i));
                            final String msgt = sbt.toString();
                            main.post(() -> {
                                status.err(msgt);
                                k.busy(test, false);
                            });
                        }
                    } catch (Exception e) {
                        main.post(() -> {
                            handleError(e, status);
                            k.busy(test, false);
                        });
                    }
                });
            });
            final LinearLayout waveSlot = k.vbox();
            body.addView(waveSlot, k.top(12));

            // sélection du réseau
            final Runnable refreshOp = () -> {
                for (int i = 0; i < chips.length; i++) k.styleChip(chips[i], i == opIndex);
                JSONObject o = ops.get(opIndex);
                boolean need = !payout && o.optBoolean("otp_required", false);
                String ussd = str(o, "ussd_code");
                otp.setVisibility(need ? View.VISIBLE : View.GONE);
                otpHint.setVisibility(need ? View.VISIBLE : View.GONE);
                otpHint.setText("Cet opérateur exige un code OTP"
                        + (ussd.isEmpty() ? "." : " : le client compose " + ussd + " pour le recevoir."));
                waveSlot.removeAllViews();
                go.setText(!payout && o.optBoolean("wave_link", false) ? "Générer le lien Wave" : (payout ? "Décaisser" : "Encaisser"));
            };
            for (int i = 0; i < chips.length; i++) {
                final int idx = i;
                chips[i].setOnClickListener(v -> {
                    opIndex = idx;
                    refreshOp.run();
                });
            }
            refreshOp.run();

            go.setOnClickListener(v -> {
                final JSONObject op = ops.get(opIndex);
                final String slug = str(op, "slug");
                final String ph = phone.getText().toString().trim();
                final String name = who.getText().toString().trim();
                final String code = otp.getText().toString().trim();
                String digits = amount.getText().toString().replaceAll("\\D", "");
                long amt;
                try {
                    amt = digits.isEmpty() ? 0 : Long.parseLong(digits);
                } catch (NumberFormatException e) {
                    amt = 0;
                }
                final long value = amt;
                if (!payout && op.optBoolean("wave_link", false)) {
                    if (value <= 0) {
                        status.warn("Saisissez un montant valide.");
                        return;
                    }
                    showWaveLink(waveSlot, status, c, value);
                    return;
                }
                if (payout && name.isEmpty()) {
                    status.warn("Saisissez le nom du bénéficiaire.");
                    return;
                }
                if (ph.isEmpty()) {
                    status.warn(payout ? "Saisissez le numéro de téléphone." : "Saisissez le numéro qui paie.");
                    return;
                }
                JSONObject rc = null;
                if (!payout) {
                    String rn = rWho.getText().toString().trim();
                    String rp = rPhone.getText().toString().trim();
                    if (rn.isEmpty()) {
                        status.warn("Saisissez le nom du bénéficiaire (numéro qui reçoit).");
                        return;
                    }
                    if (rp.replaceAll("\\D", "").length() < 6) {
                        status.warn("Saisissez le numéro qui reçoit l'argent.");
                        return;
                    }
                    if (rOps.isEmpty()) {
                        status.warn("Choisissez un pays pris en charge pour le numéro qui reçoit.");
                        return;
                    }
                    try {
                        JSONObject ro = rOps.get(rIdx[0]);
                        rc = new JSONObject().put("country", rCty[0].iso).put("operator", str(ro, "slug"))
                                .put("operator_name", str(ro, "name").isEmpty() ? str(ro, "slug") : str(ro, "name"))
                                .put("phone", rp).put("name", rn);
                    } catch (Exception ignored) {
                        status.warn("Numéro qui reçoit invalide.");
                        return;
                    }
                }
                final JSONObject rcp = rc;
                if (value <= 0) {
                    status.warn("Saisissez un montant valide.");
                    return;
                }
                if (!payout && op.optBoolean("otp_required", false) && code.isEmpty()) {
                    status.warn("Saisissez le code OTP.");
                    return;
                }

                k.busy(go, true);
                status.loading(payout ? "Vérification du décaissement…" : "Vérification de l'encaissement et du versement…");
                io.execute(() -> {
                    try {
                        JSONArray problems = payout ? api.preflightPayout(c.iso, slug, value, ph, name) : api.preflight(c.iso, slug, rcp);
                        if (problems.length() > 0) {
                            StringBuilder sbp = new StringBuilder(payout ? "Impossible de décaisser pour le moment :" : "Impossible d'encaisser pour le moment :");
                            for (int i = 0; i < problems.length(); i++) sbp.append("\n• ").append(problems.optString(i));
                            final String msgp = sbp.toString();
                            main.post(() -> {
                                status.err(msgp);
                                k.busy(go, false);
                            });
                            return;
                        }
                        final JSONObject qt = (!payout && rcp != null)
                                ? api.quote("collect", value, c.iso, rcp.optString("country"))
                                : api.quote(payout ? "payout" : "collect", value);
                        main.post(() -> {
                            k.busy(go, false);
                            status.hide();
                            confirmAndSend(payout, qt, c, op, slug, ph, name, code, value, go, status, rcp);
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            handleError(e, status);
                            k.busy(go, false);
                        });
                    }
                });
            });
        }
    }

    // ------------------------------------------------------------------ Wave (réseau absent de SebPay : lien de paiement)

    /** Ajoute « Wave » à la liste des réseaux d'un pays où Wave existe, si SebPay ne le renvoie pas déjà. */
    private static JSONArray withWave(String iso, JSONArray arr) {
        if (!Config.WAVE_COUNTRIES.contains(iso)) return arr;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String id = (str(o, "slug") + " " + str(o, "name")).toLowerCase(Locale.ROOT);
            if (id.contains("wave")) return arr;
        }
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) out.put(arr.opt(i));
        try {
            out.put(new JSONObject().put("slug", "wave").put("name", "Wave").put("wave_link", true));
        } catch (Exception ignored) {
        }
        return out;
    }

    /** Affiche le lien Wave du pays avec le montant : ouvrir, copier ou partager. */
    private void showWaveLink(LinearLayout slot, StatusBox status, Countries.Country c, long amount) {
        slot.removeAllViews();
        final String url = Config.waveUrl(c.iso, amount);
        if (url == null) {
            status.warn("Aucun lien Wave configuré pour " + c.name + " (Config.WAVE_LINKS).");
            return;
        }
        status.hide();
        LinearLayout card = k.vbox();
        card.setPadding(k.dp(16), k.dp(16), k.dp(16), k.dp(16));
        card.setBackground(k.box(Kit.PRIMARY_SOFT, 0, 14));
        card.addView(k.text("Paiement Wave · " + group(String.valueOf(amount), " ") + " " + c.currency, 16, Kit.TEXT, true));
        card.addView(k.text("Le client ouvre ce lien dans Wave, vérifie le montant et confirme. "
                + "Vérifiez la réception dans votre compte Wave Business : le versement au bénéficiaire se fait ensuite à la main.",
                13, Kit.MUTED, false), k.top(6));
        TextView link = k.text(url, 12.5f, Kit.PRIMARY, false);
        link.setPadding(k.dp(12), k.dp(10), k.dp(12), k.dp(10));
        link.setBackground(k.box(Kit.SURFACE, Kit.BORDER, 12));
        card.addView(link, k.top(10));
        TextView open = k.button("Ouvrir dans Wave", Kit.PRIMARY, Color.WHITE);
        TextView copyB = k.outlineButton("Copier le lien", Kit.PRIMARY);
        TextView share = k.outlineButton("Envoyer au client", Kit.PRIMARY);
        card.addView(open, k.top(12));
        card.addView(copyB, k.top(8));
        card.addView(share, k.top(8));
        open.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (ActivityNotFoundException e) {
                copy("Lien Wave", url);
                toast("Aucune application pour ouvrir le lien : il a été copié.");
            }
        });
        copyB.setOnClickListener(v -> {
            copy("Lien Wave", url);
            toast("Lien copié.");
        });
        share.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, "Payez " + group(String.valueOf(amount), " ") + " " + c.currency + " avec Wave : " + url);
            startActivity(Intent.createChooser(i, "Envoyer le lien Wave"));
        });
        slot.addView(card, k.top(0));
    }

    // ------------------------------------------------------------------ sélecteur de pays (tous les pays du monde)

    private void pickCountry(final Countries.Country current, final Consumer<Countries.Country> onPick) {
        LinearLayout sheetBox = k.vbox();
        sheetBox.setPadding(k.dp(16), k.dp(10), k.dp(16), k.dp(8));
        View handle = new View(this);
        handle.setBackground(k.box(Kit.BORDER, 0, 3));
        LinearLayout.LayoutParams hp = k.size(40, 5);
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        sheetBox.addView(handle, hp);
        sheetBox.addView(k.text("Choisir un pays", 20, Kit.TEXT, true), k.top(14));
        sheetBox.addView(k.text(Countries.ALL.size() + " pays et territoires", 13, Kit.MUTED, false), k.top(2));
        final EditText search = k.field("Rechercher un pays ou un indicatif", InputType.TYPE_CLASS_TEXT);
        sheetBox.addView(search, k.top(12));

        final ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setVerticalScrollBarEnabled(false);
        lv.setSelector(new ColorDrawable(0x14000000));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.topMargin = k.dp(8);
        sheetBox.addView(lv, lp);

        final List<Object> shown = new ArrayList<>();
        final int h = (int) (getResources().getDisplayMetrics().heightPixels * 0.88f);
        final Dialog dlg = sheet(sheetBox, h);

        final BaseAdapter ad = new BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public boolean isEnabled(int i) {
                return shown.get(i) instanceof Countries.Country;
            }

            @Override
            public View getView(int i, View convert, ViewGroup parent) {
                Object o = shown.get(i);
                if (o instanceof String) {
                    TextView hd = k.sectionLabel((String) o);
                    hd.setPadding(k.dp(4), k.dp(14), k.dp(4), k.dp(4));
                    return hd;
                }
                Countries.Country c = (Countries.Country) o;
                boolean sel = current != null && c.iso.equals(current.iso);
                LinearLayout r = k.hbox();
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(k.dp(4), k.dp(11), k.dp(4), k.dp(11));
                r.addView(k.text(c.flag(), 24, Kit.TEXT, false),
                        new LinearLayout.LayoutParams(k.dp(40), ViewGroup.LayoutParams.WRAP_CONTENT));
                r.addView(k.text(c.name, 16, sel ? Kit.PRIMARY : Kit.TEXT, sel), k.weight(1));
                r.addView(k.text("+" + c.dial, 14, Kit.MUTED, false), k.wrap());
                if (sel) {
                    LinearLayout.LayoutParams cp = k.size(20, 20);
                    cp.leftMargin = k.dp(10);
                    r.addView(k.icon(Kit.IconView.CHECK, 20, Kit.PRIMARY), cp);
                }
                return r;
            }
        };

        final Runnable fill = () -> {
            shown.clear();
            String q = Countries.norm(search.getText().toString().trim());
            if (q.isEmpty()) {
                shown.add("Pays fréquents");
                shown.addAll(Countries.FEATURED);
                shown.add("Tous les pays");
                for (Countries.Country c : Countries.ALL) {
                    if (!Countries.FEATURED.contains(c)) shown.add(c);
                }
            } else {
                for (Countries.Country c : Countries.ALL) {
                    if (c.key.contains(q)) shown.add(c);
                }
            }
            ad.notifyDataSetChanged();
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                fill.run();
            }
        });
        lv.setAdapter(ad);
        lv.setOnItemClickListener((parent, view, pos, id) -> {
            Object o = shown.get(pos);
            if (o instanceof Countries.Country) {
                dlg.dismiss();
                onPick.accept((Countries.Country) o);
            }
        });
        fill.run();
        dlg.show();
    }

    // ------------------------------------------------------------------ paiement BNB via CryptAPI

    private EditText darkField(String hint, int type) {
        final EditText e = k.field(hint, type);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF7C8492);
        e.setBackground(k.box(Kit.BNB_PANEL, 0, 12));
        e.setOnFocusChangeListener((v, f) -> v.setBackground(k.box(Kit.BNB_PANEL, f ? Kit.BNB : 0, 12)));
        return e;
    }

    private TextView darkLabel(String s) {
        TextView l = k.text(s, 11.5f, 0xFF9AA1AD, true);
        l.setLetterSpacing(0.08f);
        return l;
    }

    /** Étape 1 : montant en USD, pays + réseau + numéro qui recevront l'argent, puis adresse BNB de l'administrateur. */
    private void cryptoForm(final LinearLayout slot, final Countries.Country payerCountry) {
        slot.removeAllViews();
        // Le pays qui reçoit l'argent est choisi ici (indépendant du pays du payeur) : il doit avoir du Mobile Money.
        Countries.Country saved = Countries.byIso(getSharedPreferences(PREFS_UI, MODE_PRIVATE).getString("crypto_rcountry", "BJ"));
        final Countries.Country[] rc = {saved != null ? saved : Countries.FEATURED.get(0)};
        final String[] chosenNet = {""};
        final List<JSONObject> rOps = new ArrayList<>();

        slot.addView(darkLabel("MONTANT À PAYER (USD)"), k.top(20));
        final EditText amt = darkField("Ex. 25", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        slot.addView(amt, k.top(8));
        // Montant équivalent dans la monnaie du pays qui reçoit (mis à jour à chaque saisie / changement de pays)
        final TextView localView = k.text("", 14.5f, Kit.BNB, true);
        slot.addView(localView, k.top(8));
        final int[] quoteSeq = {0};
        final Runnable[] quoteRun = new Runnable[1];
        quoteRun[0] = () -> {
            double u;
            try {
                u = Double.parseDouble(amt.getText().toString().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                u = 0;
            }
            final int seq = ++quoteSeq[0];
            if (!(u > 0)) {
                localView.setText("");
                return;
            }
            final double usdNow = u;
            final Countries.Country r0 = rc[0];
            io.execute(() -> {
                try {
                    final JSONObject q = api.cryptoQuote(usdNow, r0.iso);
                    final String line = "Le bénéficiaire recevra \u2248 " + fmt(q.optLong("local_amount")) + " "
                            + q.optString("currency", r0.currency) + "  (" + r0.name + ")";
                    main.post(() -> {
                        if (seq == quoteSeq[0]) localView.setText(line);
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        if (seq == quoteSeq[0]) localView.setText("");
                    });
                }
            });
        };
        amt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int n) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int n) { }
            @Override public void afterTextChanged(Editable e) {
                main.removeCallbacks(quoteRun[0]);
                main.postDelayed(quoteRun[0], 500);
            }
        });

        // ---- pays qui reçoit l'argent
        slot.addView(darkLabel("PAYS QUI REÇOIT L'ARGENT"), k.top(18));
        LinearLayout sel = k.hbox();
        sel.setGravity(Gravity.CENTER_VERTICAL);
        sel.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(12));
        sel.setBackground(k.box(Kit.BNB_PANEL, 0, 12));
        final TextView rFlag = k.text("", 24, Color.WHITE, false);
        sel.addView(rFlag, new LinearLayout.LayoutParams(k.dp(40), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout mid = k.vbox();
        final TextView rName = k.text("", 15.5f, Color.WHITE, true);
        final TextView rSub = k.text("", 12.5f, 0xFF9AA1AD, false);
        mid.addView(rName);
        mid.addView(rSub);
        sel.addView(mid, k.weight(1));
        sel.addView(k.icon(Kit.IconView.CHEVRON, 20, 0xFF9AA1AD), k.size(20, 20));
        slot.addView(sel, k.top(8));

        // ---- réseau qui reçoit l'argent (liste du pays choisi)
        slot.addView(darkLabel("RÉSEAU QUI REÇOIT L'ARGENT"), k.top(18));
        final LinearLayout netBox = k.vbox();
        slot.addView(netBox, k.top(8));

        // ---- numéro qui reçoit l'argent
        final TextView phoneLabel = darkLabel("");
        slot.addView(phoneLabel, k.top(18));
        LinearLayout phoneRow = k.hbox();
        final TextView prefix = k.text("", 16, Color.WHITE, true);
        prefix.setGravity(Gravity.CENTER);
        prefix.setPadding(k.dp(14), 0, k.dp(14), 0);
        prefix.setBackground(k.box(Kit.BNB_PANEL, 0, 12));
        phoneRow.addView(prefix, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final EditText phone = darkField("Numéro", InputType.TYPE_CLASS_PHONE);
        LinearLayout.LayoutParams pp = k.weight(1);
        pp.leftMargin = k.dp(8);
        phoneRow.addView(phone, pp);
        slot.addView(phoneRow, k.top(8));

        final TextView go = k.button("Générer l'adresse de paiement", Kit.BNB, Kit.BNB_DARK);
        slot.addView(go, k.top(18));
        final StatusBox st = new StatusBox();
        slot.addView(st.box, k.top(12));

        // Affiche la liste des réseaux (boutons) ; zone de saisie libre si le pays n'a aucun réseau listé.
        final java.util.function.Consumer<JSONArray> renderNets = arr0 -> {
            JSONArray arr = arr0;
            netBox.removeAllViews();
            rOps.clear();
            chosenNet[0] = "";
            arr = withWave(rc[0].iso, arr);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && !str(o, "slug").isEmpty()) rOps.add(o);
            }
            if (rOps.isEmpty()) {
                final EditText net = darkField("Nom du réseau (ex. MTN, Orange Money, Moov)",
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
                net.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int a, int b, int n) { }
                    @Override public void onTextChanged(CharSequence s, int a, int b, int n) { }
                    @Override public void afterTextChanged(Editable e) { chosenNet[0] = e.toString().trim(); }
                });
                netBox.addView(net);
                return;
            }
            HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = k.hbox();
            hs.addView(row);
            final TextView[] chips = new TextView[rOps.size()];
            for (int i = 0; i < rOps.size(); i++) {
                final JSONObject o = rOps.get(i);
                final String label = str(o, "name").isEmpty() ? str(o, "slug") : str(o, "name");
                chips[i] = k.text(label, 14, Kit.BNB_DARK, true);
                chips[i].setPadding(k.dp(16), k.dp(10), k.dp(16), k.dp(10));
                LinearLayout.LayoutParams cp = k.wrap();
                cp.rightMargin = k.dp(8);
                row.addView(chips[i], cp);
            }
            final Runnable paint = () -> {
                for (int i = 0; i < chips.length; i++) {
                    boolean on = chips[i].getText().toString().equals(chosenNet[0]);
                    chips[i].setTextColor(on ? Kit.BNB_DARK : Color.WHITE);
                    chips[i].setBackground(k.box(on ? Kit.BNB : Kit.BNB_PANEL, 0, 22));
                }
            };
            for (final TextView ch : chips) {
                ch.setOnClickListener(v -> {
                    chosenNet[0] = ch.getText().toString();
                    paint.run();
                });
            }
            chosenNet[0] = chips[0].getText().toString();
            paint.run();
            netBox.addView(hs);
        };

        final Runnable[] reload = new Runnable[1];
        reload[0] = () -> {
            final Countries.Country r0 = rc[0];
            getSharedPreferences(PREFS_UI, MODE_PRIVATE).edit().putString("crypto_rcountry", r0.iso).apply();
            rFlag.setText(r0.flag());
            rName.setText(r0.name);
            rSub.setText("+" + r0.dial + "  ·  " + r0.currency);
            prefix.setText("+" + r0.dial);
            quoteRun[0].run();
            phoneLabel.setText("NUMÉRO QUI REÇOIT L'ARGENT  ·  " + r0.flag() + " " + r0.name);
            JSONArray cached = opsCache.get(r0.iso);
            if (cached != null) {
                renderNets.accept(cached);
                return;
            }
            netBox.removeAllViews();
            netBox.addView(k.text("Recherche des réseaux disponibles…", 13.5f, 0xFF9AA1AD, false));
            io.execute(() -> {
                try {
                    final JSONArray arr = api.operators(r0.iso);
                    main.post(() -> {
                        if (rc[0] != r0) return;
                        opsCache.put(r0.iso, arr);
                        renderNets.accept(arr);
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        if (rc[0] != r0) return;
                        renderNets.accept(new JSONArray()); // saisie libre en secours
                    });
                }
            });
        };
        sel.setOnClickListener(v -> pickCountry(rc[0], picked -> {
            rc[0] = picked;
            reload[0].run();
        }));
        reload[0].run();

        go.setOnClickListener(v -> {
            double usd;
            try {
                usd = Double.parseDouble(amt.getText().toString().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                usd = 0;
            }
            if (!(usd >= 1)) {
                st.warn("Saisissez un montant d'au moins 1 USD.");
                return;
            }
            final String network = chosenNet[0].trim();
            if (network.isEmpty()) {
                st.warn("Choisissez le réseau qui recevra l'argent.");
                return;
            }
            final String number = phone.getText().toString().trim();
            if (number.replaceAll("\\D", "").length() < 6) {
                st.warn("Saisissez le numéro qui recevra l'argent.");
                return;
            }
            final double value = usd;
            final Countries.Country dest = rc[0];
            k.busy(go, true);
            st.loading("Création de l'adresse de paiement…");
            io.execute(() -> {
                try {
                    // « country » = pays du bénéficiaire : sert à valider le numéro côté serveur.
                    final JSONObject d = api.cryptoCreate(value, dest.iso, network, number);
                    main.post(() -> cryptoResult(slot, payerCountry, d));
                } catch (Exception e) {
                    main.post(() -> {
                        handleError(e, st);
                        k.busy(go, false);
                    });
                }
            });
        });
    }

    /** Étape 2 : adresse unique + montant exact en BNB, puis suivi jusqu'à la confirmation. */
    private void cryptoResult(final LinearLayout slot, final Countries.Country c, JSONObject d) {
        slot.removeAllViews();
        final String addr = str(d, "address_in");
        final String bnb = new BigDecimal(d.optString("expected_bnb", "0")).stripTrailingZeros().toPlainString();
        final String ref = str(d, "reference");

        slot.addView(darkLabel("ENVOYEZ EXACTEMENT"), k.top(20));
        slot.addView(k.text(bnb + " BNB", 28, Color.WHITE, true), k.top(4));
        slot.addView(k.text("\u2248 " + d.optString("amount_usd", "") + " USD", 13, 0xFF9AA1AD, false), k.top(0));

        slot.addView(darkLabel("ADRESSE DE PAIEMENT (BNB SMART CHAIN · BEP-20)"), k.top(18));
        TextView addrView = k.text(addr, 14, Color.WHITE, true);
        addrView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        addrView.setPadding(k.dp(14), k.dp(14), k.dp(14), k.dp(14));
        addrView.setBackground(k.box(Kit.BNB_PANEL, 0, 12));
        addrView.setTextIsSelectable(true);
        slot.addView(addrView, k.top(6));

        TextView copyAddr = k.button("Copier l'adresse", Kit.BNB, Kit.BNB_DARK);
        TextView copyAmt = k.outlineButton("Copier le montant", Kit.BNB);
        copyAmt.setBackground(k.box(Color.TRANSPARENT, Kit.BNB, 14));
        TextView wallet = k.outlineButton("Ouvrir mon portefeuille", Kit.BNB);
        wallet.setBackground(k.box(Color.TRANSPARENT, Kit.BNB, 14));
        slot.addView(copyAddr, k.top(14));
        slot.addView(copyAmt, k.top(10));
        slot.addView(wallet, k.top(10));
        copyAddr.setOnClickListener(v -> {
            copy("Adresse BNB", addr);
            toast("Adresse copiée.");
        });
        copyAmt.setOnClickListener(v -> {
            copy("Montant BNB", bnb);
            toast("Montant copié.");
        });
        wallet.setOnClickListener(v -> openWallet(addr, bnb));

        final String phoneLabel = "+" + str(d, "recipient_phone");
        slot.addView(darkLabel("L'ARGENT SERA ENVOYÉ À"), k.top(18));
        slot.addView(k.text(str(d, "recipient_operator") + "  ·  " + phoneLabel, 15, Color.WHITE, true), k.top(6));
        if (!str(d, "payout_amount").isEmpty()) {
            slot.addView(k.text("Montant reçu : \u2248 " + fmt(d.optLong("payout_amount")) + " " + str(d, "recipient_currency"),
                    15, Kit.BNB, true), k.top(6));
        }

        final StatusBox st = new StatusBox();
        st.loading("Envoyez le BNB à cette adresse, puis joignez votre capture d'écran de paiement ci-dessous (disponible 2 minutes après). L'administrateur vérifie, puis envoie l'argent.");
        slot.addView(st.box, k.top(16));
        slot.addView(proofSection(ref, System.currentTimeMillis(), 0, true, null), k.top(18));
        TextView again = k.text("Nouveau paiement", 14, Kit.BNB, true);
        again.setGravity(Gravity.CENTER);
        again.setPadding(0, k.dp(12), 0, k.dp(4));
        again.setOnClickListener(v -> {
            stopPolling();
            cryptoForm(slot, c);
        });
        slot.addView(again, k.top(6));
        startCryptoPolling(ref, st, phoneLabel);
    }

    private void startCryptoPolling(final String ref, final StatusBox st, final String phoneLabel) {
        if (poller != null) main.removeCallbacks(poller); // on garde le compte à rebours des preuves
        pollCount = 0;
        poller = new Runnable() {
            @Override
            public void run() {
                final Runnable self = this;
                io.execute(() -> {
                    String status = "pending";
                    JSONObject row = null;
                    try {
                        row = api.cryptoStatus(ref);
                        status = row.optString("status", "pending");
                    } catch (Exception ignored) {
                        // erreur passagère : on réessaie au prochain tour
                    }
                    final String fs = status;
                    final JSONObject r = row;
                    main.post(() -> {
                        if (poller != self) return;
                        final String po = r != null ? r.optString("payout_status", "awaiting") : "awaiting";
                        if (r != null && r.optBoolean("expired", false)) {
                            poller = null;
                            st.warn("Paiement expiré : le BNB n'est pas arrivé en 24 h. Faites un nouveau paiement.");
                        } else if ("paid".equals(po)) {
                            poller = null;
                            st.ok("Payé : l'argent a été envoyé à " + phoneLabel
                                    + ". S'il n'est pas arrivé, signalez-le depuis l'Historique.");
                        } else if ("reported".equals(po)) {
                            poller = null;
                            st.warn("Votre signalement a été transmis à l'administrateur.");
                        } else if ("underpaid".equals(fs)) {
                            poller = null;
                            st.warn("Montant reçu inférieur au montant demandé. Contactez l'administrateur.");
                        } else if (++pollCount > 720) { // 1 heure
                            poller = null;
                            st.warn("Toujours en attente. Suivez-le dans l'onglet Historique.");
                        } else {
                            if ("proof_sent".equals(po)) {
                                st.loading("Preuves reçues. L'administrateur va envoyer l'argent à " + phoneLabel + "…");
                            } else if ("approved".equals(fs)) {
                                st.ok("Paiement BNB reçu et confirmé"
                                        + (r != null ? " : " + r.optString("value_coin", "") + " BNB" : "")
                                        + ". Envoyez vos preuves ci-dessous.");
                            }
                            main.postDelayed(self, 5000);
                        }
                    });
                });
            }
        };
        main.postDelayed(poller, 5000);
    }

    // ------------------------------------------------------------------ preuves de paiement (images)

    private static final int REQ_IMAGE = 4711;
    private static final long PROOF_DELAY_MS = 120_000L; // 2 minutes avant de proposer l'envoi des preuves
    private Consumer<Uri> onImagePicked;
    private final Map<String, Bitmap> imgCache = new HashMap<>();

    private long parseMs(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            return in.parse(iso.substring(0, 19)).getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    private void pickImage(Consumer<Uri> cb) {
        pickImage("Choisir la capture d'écran", cb);
    }

    private void pickImage(String titre, Consumer<Uri> cb) {
        onImagePicked = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, titre), REQ_IMAGE);
        } catch (ActivityNotFoundException e) {
            toast("Aucune application pour choisir une image.");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMAGE && res == RESULT_OK && data != null && data.getData() != null && onImagePicked != null) {
            Consumer<Uri> cb = onImagePicked;
            onImagePicked = null;
            cb.accept(data.getData());
        }
    }

    /** Image du téléphone -> JPEG réduit (2000 px max, < 900 Ko) en base64. */
    private String encodeImage(Uri uri) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        int big = Math.max(o.outWidth, o.outHeight);
        if (big <= 0) throw new Api.ApiException("Image illisible.");
        int sample = 1;
        while (big / sample > 2000) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, o2);
        }
        if (bmp == null) throw new Api.ApiException("Image illisible.");
        int rot = 0;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            int ori = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            rot = ori == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : ori == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : ori == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
        } catch (Exception ignored) {
            // pas d'EXIF : image telle quelle
        }
        float scale = Math.min(1f, 1600f / Math.max(bmp.getWidth(), bmp.getHeight()));
        Matrix m = new Matrix();
        if (scale < 1f) m.postScale(scale, scale);
        if (rot != 0) m.postRotate(rot);
        Bitmap out = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        int q = 75;
        out.compress(Bitmap.CompressFormat.JPEG, q, bo);
        while (bo.size() > 900_000 && q > 35) {
            bo.reset();
            q -= 10;
            out.compress(Bitmap.CompressFormat.JPEG, q, bo);
        }
        return Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP);
    }

    /**
     * Bloc « preuves » : compte à rebours de 2 minutes (le serveur l'exige aussi), puis bouton pour joindre
     * une capture d'écran depuis le téléphone. Les images partent à l'administrateur.
     */
    private View proofSection(final String ref, final long startMs, int alreadySent, boolean dark, final Runnable onSent) {
        final int fg = dark ? Color.WHITE : Kit.TEXT;
        final int muted = dark ? 0xFF9AA1AD : Kit.MUTED;
        final LinearLayout box = k.vbox();
        TextView title = k.text("PREUVES DE PAIEMENT", 11.5f, muted, true);
        title.setLetterSpacing(0.08f);
        box.addView(title);
        final TextView info = k.text("", 13.5f, fg, false);
        box.addView(info, k.top(6));
        final TextView pick = dark ? k.button("Joindre une capture d'écran", Kit.BNB, Kit.BNB_DARK)
                : k.button("Joindre une capture d'écran", Kit.PRIMARY, Color.WHITE);
        box.addView(pick, k.top(10));
        final StatusBox st = new StatusBox();
        box.addView(st.box, k.top(10));
        final int[] sent = {alreadySent};

        final Runnable refresh = new Runnable() {
            @Override
            public void run() {
                long left = PROOF_DELAY_MS - (System.currentTimeMillis() - startMs);
                if (left > 0) {
                    long s = (left + 999) / 1000;
                    info.setText("Après votre paiement, vous pourrez envoyer vos preuves dans "
                            + (s / 60) + ":" + String.format(Locale.US, "%02d", s % 60) + ".");
                    pick.setVisibility(View.GONE);
                    tickers.remove(this);
                    tickers.add(this);
                    main.postDelayed(this, 1000);
                } else {
                    tickers.remove(this);
                    info.setText("Joignez la capture d'écran de votre paiement BNB avec la référence de la transaction "
                            + "(image depuis votre téléphone). Elle sera envoyée à l'administrateur."
                            + (sent[0] > 0 ? "\n" + sent[0] + " preuve(s) déjà envoyée(s)." : ""));
                    pick.setVisibility(View.VISIBLE);
                }
            }
        };
        refresh.run();

        pick.setOnClickListener(v -> pickImage(uri -> {
            k.busy(pick, true);
            st.loading("Envoi de la preuve…");
            io.execute(() -> {
                try {
                    final String b64 = encodeImage(uri);
                    api.cryptoProof(ref, b64);
                    main.post(() -> {
                        sent[0]++;
                        k.busy(pick, false);
                        st.ok("Preuve envoyée à l'administrateur.");
                        refresh.run();
                        if (onSent != null) onSent.run();
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        k.busy(pick, false);
                        handleError(e, st);
                    });
                }
            });
        }));
        return box;
    }

    // ------------------------------------------------------------------ portefeuille BNB

    private void openWallet(String addr, String amountStr) {
        String uri = "ethereum:" + addr + "@56"; // EIP-681 : chaîne 56 = BNB Smart Chain
        try {
            if (!amountStr.isEmpty()) {
                String wei = new BigDecimal(amountStr.replace(',', '.')).movePointRight(18).toBigInteger().toString();
                if (!"0".equals(wei)) uri += "?value=" + wei;
            }
        } catch (NumberFormatException e) {
            toast("Montant BNB invalide.");
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)));
        } catch (ActivityNotFoundException e) {
            copy("Adresse BNB", addr);
            toast("Aucun portefeuille compatible : l'adresse a été copiée.");
        }
    }

    // ------------------------------------------------------------------ confirmation (reçu)

    private LinearLayout receiptRow(String label, String value, boolean strong) {
        LinearLayout r = k.hbox();
        r.setPadding(0, k.dp(7), 0, k.dp(7));
        r.addView(k.text(label, 14, Kit.MUTED, false), k.weight(1));
        TextView v = k.text(value, 14.5f, Kit.TEXT, true);
        v.setGravity(Gravity.END);
        if (strong) v.setTextColor(Kit.PRIMARY);
        r.addView(v, k.wrap());
        return r;
    }

    private void confirmAndSend(final boolean payout, JSONObject qt, final Countries.Country c, JSONObject op,
                                final String slug, final String ph, final String who, final String code,
                                final long value, final TextView go, final StatusBox status, final JSONObject rcp) {
        LinearLayout box = k.vbox();
        box.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
        box.addView(k.text(payout ? "Confirmer le décaissement" : "Confirmer l'encaissement", 20, Kit.TEXT, true));
        box.addView(k.text(payout ? "Montant envoyé" : "Le client paiera", 13, Kit.MUTED, false), k.top(14));
        TextView big = k.text(fmt(qt.optLong("charge")) + " " + c.currency, 32, payout ? Kit.RED : Kit.PRIMARY, true);
        box.addView(big, k.top(2));

        LinearLayout rows = k.vbox();
        rows.setPadding(k.dp(14), k.dp(6), k.dp(14), k.dp(6));
        rows.setBackground(k.box(Kit.BG, 0, 14));
        rows.addView(receiptRow("Pays", c.flag() + " " + c.name, false));
        rows.addView(receiptRow("Réseau", str(op, "name").isEmpty() ? slug : str(op, "name"), false));
        rows.addView(receiptRow(payout ? "Numéro qui reçoit" : "Numéro qui paie", "+" + c.dial + " " + ph, false));
        if (payout) rows.addView(receiptRow("Bénéficiaire", who, false));
        if (!payout && rcp != null) {
            Countries.Country rcc = Countries.byIso(rcp.optString("country"));
            rows.addView(receiptRow("Pays qui reçoit", rcc != null ? rcc.flag() + " " + rcc.name : rcp.optString("country"), false));
            rows.addView(receiptRow("Numéro qui reçoit", "+" + (rcc != null ? rcc.dial : c.dial) + " " + rcp.optString("phone"), true));
            rows.addView(receiptRow("Réseau qui reçoit", rcp.optString("operator_name"), false));
            rows.addView(receiptRow("Bénéficiaire", rcp.optString("name"), false));
        }
        rows.addView(receiptRow("Commission (" + qt.optString("percent", "5") + " %)", fmt(qt.optLong("commission")) + " " + c.currency, false));
        if (!payout) rows.addView(receiptRow("Net après commission", fmt(qt.optLong("net")) + " " + c.currency, qt.isNull("payout_amount")));
        if (!payout && !qt.isNull("payout_amount")) {
            String pc = qt.optString("payout_currency");
            if (!pc.equals(c.currency)) {
                rows.addView(receiptRow("Taux de change", "1 " + c.currency + " = "
                        + new BigDecimal(qt.optDouble("fx_rate")).round(new java.math.MathContext(6)).stripTrailingZeros().toPlainString()
                        + " " + pc, false));
            }
            rows.addView(receiptRow("Le bénéficiaire reçoit", fmt(qt.optLong("payout_amount")) + " " + pc, true));
        }
        box.addView(rows, k.top(16));

        LinearLayout btns = k.hbox();
        TextView no = k.outlineButton("Annuler", Kit.MUTED);
        TextView yes = k.button("Confirmer", payout ? Kit.RED : Kit.PRIMARY, Color.WHITE);
        btns.addView(no, k.weight(1));
        LinearLayout.LayoutParams yp = k.weight(1);
        yp.leftMargin = k.dp(10);
        btns.addView(yes, yp);
        box.addView(btns, k.top(18));

        final Dialog d = sheet(box, 0);
        no.setOnClickListener(v -> d.dismiss());
        yes.setOnClickListener(v -> {
            d.dismiss();
            k.busy(go, true);
            status.loading("Envoi en cours…");
            final Countries.Country trc = rcp != null ? Countries.byIso(rcp.optString("country")) : null;
            final String trackTarget = payout
                    ? (str(op, "name").isEmpty() ? slug : str(op, "name")) + " · +" + c.dial + " " + ph
                    : (rcp != null ? rcp.optString("operator_name") + " · +" + (trc != null ? trc.dial : c.dial) + " " + rcp.optString("phone") : "+" + c.dial + " " + ph);
            io.execute(() -> {
                try {
                    JSONObject t = payout
                            ? api.payout(c.iso, slug, ph, who, value)
                            : api.collect(c.iso, slug, ph, value, code, rcp);
                    final String ref = t.getString("external_reference");
                    final JSONObject first = t;
                    final String link = t.isNull("provider_link") ? "" : t.optString("provider_link", "");
                    main.post(() -> {
                        status.loading(payout
                                ? "Décaissement lancé, en attente de confirmation…"
                                : (link.isEmpty() ? "Demande envoyée : le client doit valider sur son téléphone…"
                                : "Finalisez le paiement dans la page de l'opérateur qui s'ouvre (Wave, Orange…)…"));
                        if (!payout && !link.isEmpty()) {
                            try {
                                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
                            } catch (ActivityNotFoundException ex) {
                                copy("Lien de paiement", link);
                                toast("Aucune application pour ouvrir le lien : il a été copié.");
                            }
                        }
                        final Tracker tr = new Tracker(payout, trackTarget);
                        tr.update(first);
                        tr.show();
                        startPolling(ref, status, go, payout, tr, null);
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        handleError(e, status);
                        k.busy(go, false);
                    });
                }
            });
        });
        d.show();
    }

    // ------------------------------------------------------------------ suivi en direct (chronologie)

    private static boolean legFailed(JSONObject t) {
        JSONObject leg = t.optJSONObject("payout_leg");
        String note = str(t, "payout_note");
        return (leg != null && "rejected".equals(leg.optString("status")))
                || note.startsWith("Versement refusé") || note.startsWith("Montant trop faible")
                || note.startsWith("Versement automatique non confirmé");
    }

    /** Vrai quand plus rien ne bouge : le bénéficiaire a reçu, ou l'opération a échoué. */
    private static boolean trackingDone(JSONObject t, boolean payout) {
        String st = t.optString("status", "pending");
        if ("rejected".equals(st)) return true;
        if (!"approved".equals(st)) return false;
        if (payout || str(t, "recipient_phone").isEmpty()) return true;
        JSONObject leg = t.optJSONObject("payout_leg");
        return (leg != null && "approved".equals(leg.optString("status"))) || legFailed(t);
    }

    private String clock(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            return new SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(in.parse(iso.substring(0, 19)));
        } catch (Exception e) {
            return "";
        }
    }

    /** Fenêtre « Suivi en direct » : demande → paiement → reversement → reçu, mise à jour à chaque sondage. */
    private final class Tracker {
        final boolean payout;
        final String target;
        final LinearLayout box = k.vbox();
        final TextView amountTv = k.text("", 30, Color.WHITE, true);
        final LinearLayout stepsBox = k.vbox();
        final LinearLayout feesBox = k.vbox();
        Dialog dialog;
        final boolean training;

        Tracker(boolean payout, String target) {
            this(payout, target, false);
        }

        Tracker(boolean payout, String target, boolean training) {
            this.payout = payout;
            this.target = target;
            this.training = training;
            box.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
            box.addView(k.text("Opération en cours", 14, Kit.MUTED, false));
            box.addView(k.text("Suivi en direct", 24, Kit.TEXT, true), k.top(2));
            LinearLayout hero = k.vbox();
            hero.setPadding(k.dp(18), k.dp(16), k.dp(18), k.dp(16));
            hero.setBackground(k.box(Kit.PRIMARY, 0, 18));
            hero.addView(k.text(training ? "Montant du paiement" : "Le bénéficiaire va recevoir", 13, 0xCCFFFFFF, false));
            hero.addView(amountTv, k.top(4));
            hero.addView(k.text("sur " + target, 13, 0xCCFFFFFF, false), k.top(4));
            box.addView(hero, k.top(14));
            stepsBox.setPadding(k.dp(16), k.dp(10), k.dp(16), k.dp(10));
            stepsBox.setBackground(k.box(Kit.BG, 0, 18));
            box.addView(stepsBox, k.top(12));
            feesBox.setPadding(k.dp(16), k.dp(6), k.dp(16), k.dp(6));
            feesBox.setBackground(k.box(Kit.BG, 0, 18));
            box.addView(feesBox, k.top(12));
            TextView close = k.outlineButton("Fermer", Kit.MUTED);
            close.setOnClickListener(v -> { if (dialog != null) dialog.dismiss(); });
            box.addView(close, k.top(14));
        }

        void show() {
            dialog = sheet(box, 0);
            dialog.show();
        }

        /** state : 0 en attente, 1 en cours, 2 fait, 3 échec */
        private void step(int state, String title, String sub) {
            LinearLayout row = k.hbox();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, k.dp(8), 0, k.dp(8));
            View mark;
            if (state == 1) {
                ProgressBar pb = new ProgressBar(MainActivity.this);
                pb.setIndeterminateTintList(ColorStateList.valueOf(Kit.PRIMARY));
                mark = pb;
            } else {
                TextView c = k.text(state == 2 ? "✓" : state == 3 ? "✕" : "", 15, Color.WHITE, true);
                c.setGravity(Gravity.CENTER);
                c.setBackground(k.box(state == 2 ? Kit.PRIMARY : state == 3 ? Kit.RED : Kit.PRIMARY_SOFT, 0, 15));
                mark = c;
            }
            row.addView(mark, k.size(30, 30));
            LinearLayout txt = k.vbox();
            txt.addView(k.text(title, 15.5f, state == 0 ? Kit.MUTED : Kit.TEXT, true));
            if (!sub.isEmpty()) txt.addView(k.text(sub, 12.5f, state == 3 ? Kit.RED : Kit.MUTED, false));
            LinearLayout.LayoutParams tp = k.weight(1);
            tp.leftMargin = k.dp(14);
            row.addView(txt, tp);
            stepsBox.addView(row);
        }

        void update(JSONObject t) {
            String st = t.optString("status", "pending");
            JSONObject leg = t.optJSONObject("payout_leg");
            String ls = leg == null ? "" : leg.optString("status", "pending");
            String cur = str(t, "recipient_currency").isEmpty() ? str(t, "currency") : str(t, "recipient_currency");
            long recv = payout ? t.optLong("amount")
                    : (!t.isNull("payout_amount") ? t.optLong("payout_amount") : t.optLong("net_amount"));
            amountTv.setText(fmt(recv) + " " + cur);

            stepsBox.removeAllViews();
            step(2, "Demande enregistrée", clock(str(t, "created_at")));
            if (training) {
                step("approved".equals(st) ? 2 : "rejected".equals(st) ? 3 : 1,
                        "Paiement confirmé",
                        "approved".equals(st) ? clock(str(t, "updated_at"))
                                : "rejected".equals(st) ? "Paiement refusé, aucun accès n'a été donné."
                                : "Confirmez la demande sur votre téléphone.");
                step("approved".equals(st) ? 2 : "rejected".equals(st) ? 3 : 1,
                        "Déblocage de la formation",
                        "approved".equals(st) ? "Vérification de l'accès sur le serveur…"
                                : "La formation reste verrouillée.");
            } else if (payout) {
                step("approved".equals(st) ? 2 : "rejected".equals(st) ? 3 : 1, "Envoi vers " + target,
                        "rejected".equals(st) ? "Refusé par le réseau (le wallet est recrédité)"
                                : "approved".equals(st) ? clock(str(t, "updated_at")) : "En cours…");
                step("approved".equals(st) ? 2 : 0, "Reçu par le bénéficiaire",
                        "approved".equals(st) ? clock(str(t, "updated_at")) : "En attente");
            } else {
                String confirmedAt = leg != null ? clock(leg.optString("created_at")) : clock(str(t, "updated_at"));
                step("approved".equals(st) ? 2 : "rejected".equals(st) ? 3 : 1, "Paiement confirmé",
                        "approved".equals(st) ? confirmedAt
                                : "rejected".equals(st) ? "Paiement refusé ou expiré, rien n'est débité"
                                : "Le client doit valider sur son téléphone");
                int s3 = !"approved".equals(st) ? 0 : "approved".equals(ls) ? 2 : legFailed(t) ? 3 : 1;
                step(s3, s3 == 2 ? "Reversement effectué" : "Reversement en cours…",
                        s3 == 3 ? str(t, "payout_note") : s3 == 1 ? "Envoi vers " + target
                                : s3 == 2 ? clock(leg.optString("created_at")) : "");
                step(s3 == 2 ? 2 : 0, "Reçu par le bénéficiaire",
                        s3 == 2 ? clock(leg.optString("updated_at")) : "En attente");
            }

            feesBox.removeAllViews();
            long total = t.optLong("amount");
            long fee = total - t.optLong("net_amount");
            if (!payout && fee > 0 && fee < total && !t.isNull("net_amount")) {
                feesBox.addView(receiptRow("Frais", fmt(fee) + " " + str(t, "currency"), false));
                feesBox.addView(receiptRow("Total payé", fmt(total) + " " + str(t, "currency"), true));
                feesBox.setVisibility(View.VISIBLE);
            } else if (payout && total > 0) {
                feesBox.addView(receiptRow("Total débité", fmt(total) + " " + str(t, "currency"), true));
                feesBox.setVisibility(View.VISIBLE);
            } else {
                feesBox.setVisibility(View.GONE);
            }
        }
    }

    // ------------------------------------------------------------------ suivi du statut

    private final List<Runnable> tickers = new ArrayList<>();

    private void stopPolling() {
        if (poller != null) main.removeCallbacks(poller);
        poller = null;
        for (Runnable r : tickers) main.removeCallbacks(r);
        tickers.clear();
    }

    private void startPolling(final String ref, final StatusBox status, final View go, final boolean payout,
                              final Tracker tr, final String trainingId) {
        stopPolling();
        pollCount = 0;
        final int maxPolls = payout ? 60 : 240; // un reversement peut prendre quelques minutes
        poller = new Runnable() {
            @Override
            public void run() {
                final Runnable self = this;
                io.execute(() -> {
                    JSONObject t = null;
                    try {
                        t = api.status(ref);
                    } catch (Exception ignored) {
                        // erreur passagère : on réessaie au prochain tour
                    }
                    final JSONObject row = t;
                    main.post(() -> {
                        if (poller != self) return; // annulé (changement d'onglet, etc.)
                        if (row != null && tr != null) tr.update(row);
                        final String st = row == null ? "pending" : row.optString("status", "pending");
                        if (row != null && trackingDone(row, payout)) {
                            poller = null;
                            JSONObject leg = row.optJSONObject("payout_leg");
                            if ("rejected".equals(st)) {
                                status.err(payout
                                        ? "Décaissement refusé (le wallet est remboursé automatiquement)."
                                        : "Paiement refusé ou expiré. Aucun montant débité.");
                            } else if (!payout && legFailed(row)) {
                                status.warn("Paiement reçu, mais le reversement n'a pas abouti : " + str(row, "payout_note"));
                            } else if (!payout && trainingId != null) {
                                status.loading("Paiement confirmé. Vérification de votre accès…");
                                io.execute(() -> {
                                    try {
                                        final int need = Math.max(1, Tranches.numberOf(trainingId));
                                        final int level = Tranches.isTrancheId(trainingId) || ANDROID_TRAINING_ID.equals(trainingId)
                                                ? api.trainingLevel() : (api.hasTrainingAccess(trainingId) ? Tranches.COUNT : 0);
                                        main.post(() -> {
                                            k.busy(go, false);
                                            if (level >= need) {
                                                status.ok(Tranches.isTrancheId(trainingId)
                                                        ? "Tranche " + need + "/3 confirmée : " + unlockLabel(level) + " débloqués."
                                                        : "Paiement confirmé : la formation est débloquée.");
                                                Intent target = formationIntent(trainingId);
                                                if (target != null) startActivity(target.putExtra("tranche_level", level));
                                            } else {
                                                status.warn("Paiement confirmé, mais l'accès n'est pas encore synchronisé. Actualisez les formations sans repayer.");
                                            }
                                        });
                                    } catch (Exception e) {
                                        main.post(() -> {
                                            k.busy(go, false);
                                            status.warn("Paiement confirmé. Actualisez les formations pour vérifier l'accès; ne payez pas une seconde fois.");
                                        });
                                    }
                                });
                            } else {
                                status.ok((payout ? "Décaissement réussi" : "Encaissement réussi") + " : " + money(row)
                                        + (!payout && leg != null ? ". Reçu par +" + str(row, "recipient_phone") : ""));
                            }
                            k.busy(go, false);
                        } else if (++pollCount > maxPolls) {
                            poller = null;
                            status.warn("Toujours en cours. Suivez-le dans l'onglet Historique.");
                            k.busy(go, false);
                        } else {
                            main.postDelayed(self, 2500);
                        }
                    });
                });
            }
        };
        main.postDelayed(poller, 1500);
    }

    // ------------------------------------------------------------------ historique

    private void showHistory() {
        final LinearLayout list = k.vbox();
        final StatusBox info = new StatusBox();
        info.loading("Chargement de l'historique…");
        content.addView(info.box, k.top(0));
        content.addView(list, k.top(4));

        io.execute(() -> {
            try {
                final JSONArray arr = mergeHistory(api.history(), loadCryptoHistory());
                main.post(() -> {
                    if (!"history".equals(tab)) return;
                    if (arr.length() == 0) {
                        info.warn("Aucune transaction pour le moment.");
                    } else {
                        info.hide();
                    }
                    renderHistory(list, arr);
                });
            } catch (Exception e) {
                main.post(() -> handleError(e, info));
            }
        });
    }

    private void renderHistory(LinearLayout list, JSONArray arr) {
        list.removeAllViews();
        final boolean admin = "admin".equals(role);
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject t = arr.optJSONObject(i);
            if (t == null) continue;
            if ("crypto".equals(str(t, "type"))) {
                list.addView(cryptoHistoryCard(t), k.top(i == 0 ? 0 : 10));
                continue;
            }
            final boolean collect = "collect".equals(str(t, "type"));
            final boolean trainingPayment = "training".equals(str(t, "purpose"));
            final String st = str(t, "status");
            final String ref = str(t, "external_reference");
            final String refundRef = str(t, "refund_reference");
            final boolean refundRunning = collect && "approved".equals(st) && !refundRef.isEmpty();

            String label;
            int fg, bg;
            if ("approved".equals(st) && !refundRunning) {
                label = "Réussi";
                fg = Kit.PRIMARY;
                bg = Kit.PRIMARY_SOFT;
            } else if ("rejected".equals(st)) {
                label = "Échoué";
                fg = Kit.RED;
                bg = Kit.RED_SOFT;
            } else if ("refunded".equals(st)) {
                label = "Remboursé";
                fg = Kit.MUTED;
                bg = Kit.BG;
            } else {
                label = refundRunning ? "Remboursement…" : "En attente";
                fg = Kit.AMBER;
                bg = Kit.AMBER_SOFT;
            }

            LinearLayout card = k.card();
            card.setPadding(k.dp(14), k.dp(14), k.dp(14), k.dp(14));

            LinearLayout top = k.hbox();
            top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout ic = k.hbox();
            ic.setGravity(Gravity.CENTER);
            ic.setBackground(k.circle(collect ? Kit.PRIMARY_SOFT : Kit.RED_SOFT));
            ic.addView(k.icon(collect ? Kit.IconView.DOWN : Kit.IconView.UP, 20, collect ? Kit.PRIMARY : Kit.RED));
            top.addView(ic, k.size(42, 42));

            Countries.Country cc = Countries.byIso(str(t, "country"));
            LinearLayout mid = k.vbox();
            mid.addView(k.text(trainingPayment ? "Paiement de formation"
                            : collect ? "Encaissement" : "Décaissement", 15, Kit.TEXT, true));
            mid.addView(k.text((cc != null ? cc.flag() + " " + cc.name : str(t, "country")) + "  ·  " + str(t, "operator"),
                    12.5f, Kit.MUTED, false));
            LinearLayout.LayoutParams mp = k.weight(1);
            mp.leftMargin = k.dp(12);
            top.addView(mid, mp);

            LinearLayout right = k.vbox();
            right.setGravity(Gravity.END);
            long amt = t.optLong("amount");
            right.addView(k.text((collect ? "+" : "−") + fmt(amt) + " " + str(t, "currency"), 15,
                    collect ? Kit.PRIMARY : Kit.TEXT, true));
            LinearLayout.LayoutParams bp = k.wrap();
            bp.topMargin = k.dp(4);
            bp.gravity = Gravity.END;
            right.addView(k.pill(label, fg, bg), bp);
            top.addView(right, k.wrap());
            card.addView(top);

            StringBuilder sb = new StringBuilder();
            if (trainingPayment) sb.append("Formation : " + trainingLabel(str(t, "training_id")) + "\n");
            if (!collect && !str(t, "recipient_name").isEmpty()) {
                sb.append("Bénéficiaire : ").append(str(t, "recipient_name")).append("\n");
            }
            sb.append(trainingPayment ? "Numéro Mobile Money : +"
                    : collect ? "Numéro qui paie : +" : "Numéro qui reçoit : +").append(str(t, "phone"));
            if (collect && !str(t, "recipient_phone").isEmpty()) {
                sb.append("\nNuméro qui reçoit : +").append(str(t, "recipient_phone"));
                if (!str(t, "recipient_operator").isEmpty()) sb.append(" · ").append(str(t, "recipient_operator"));
                if (!str(t, "recipient_name").isEmpty()) sb.append(" · ").append(str(t, "recipient_name"));
                Countries.Country rcc = Countries.byIso(str(t, "recipient_country"));
                if (rcc != null && !rcc.iso.equals(str(t, "country"))) sb.append("\n").append(rcc.flag()).append(" ").append(rcc.name);
                if (!t.isNull("payout_amount")) {
                    sb.append("\nVersé : ").append(fmt(t.optLong("payout_amount"))).append(" ").append(str(t, "recipient_currency"));
                }
                if (!str(t, "payout_note").isEmpty()) sb.append("\n").append(str(t, "payout_note"));
            }
            if (!t.isNull("commission_total") && t.optLong("commission_total") > 0) {
                sb.append("\nCommission ").append(fmt(t.optLong("commission_total")))
                        .append("  ·  net ").append(fmt(t.optLong("net_amount")));
                if (admin && !t.isNull("my_commission")) {
                    sb.append("\nDont frais réseau ").append(fmt(t.optLong("sebpay_fee")))
                            .append("  ·  vous ").append(fmt(t.optLong("my_commission")));
                }
            }
            if (!str(t, "refund_note").isEmpty()) sb.append("\n").append(str(t, "refund_note").replaceAll("(?i)seb\\s?pay", "Kouamépay"));
            sb.append("\n").append(when(str(t, "created_at")));
            final String toRefresh = "pending".equals(st) ? ref : (refundRunning ? refundRef : "");
            if (!toRefresh.isEmpty()) sb.append("  ·  touchez pour actualiser");
            card.addView(k.text(sb.toString(), 12.5f, Kit.MUTED, false), k.top(10));

            // statut à actualiser : la transaction elle-même, ou son remboursement en cours
            if (!toRefresh.isEmpty()) {
                card.setOnClickListener(v -> io.execute(() -> {
                    try {
                        api.status(toRefresh);
                    } catch (Exception ignored) {
                    }
                    main.post(() -> {
                        if ("history".equals(tab)) showTab("history");
                    });
                }));
            }

            if (admin && collect && "approved".equals(st) && refundRef.isEmpty()) {
                final TextView rb = k.outlineButton("Rembourser le client", Kit.RED);
                rb.setOnClickListener(v -> confirmSheet("Rembourser ce client ?",
                        money(t) + " seront renvoyés à +" + str(t, "phone") + ".", "Rembourser", Kit.RED, () -> {
                            k.busy(rb, true);
                            io.execute(() -> {
                                try {
                                    api.refund(ref);
                                    main.post(() -> {
                                        toast("Remboursement lancé.");
                                        if ("history".equals(tab)) showTab("history");
                                    });
                                } catch (Exception e) {
                                    main.post(() -> {
                                        k.busy(rb, false);
                                        handleError(e, null);
                                    });
                                }
                            });
                        }));
                card.addView(rb, k.top(12));
            }
            list.addView(card, k.top(i == 0 ? 0 : 10));
        }
    }

    // ------------------------------------------------------------------ paiements BNB : historique client

    /** Paiements BNB ; tableau vide si la migration SQL n'est pas encore appliquée (l'historique SebPay reste visible). */
    private JSONArray loadCryptoHistory() {
        try {
            return api.cryptoHistory();
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private JSONArray mergeHistory(JSONArray a, JSONArray b) {
        List<JSONObject> all = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) all.add(a.optJSONObject(i));
        for (int i = 0; i < b.length(); i++) if (b.optJSONObject(i) != null) all.add(b.optJSONObject(i));
        all.sort((x, y) -> str(y, "created_at").compareTo(str(x, "created_at")));
        JSONArray out = new JSONArray();
        for (JSONObject o : all) out.put(o);
        return out;
    }

    private View cryptoHistoryCard(final JSONObject t) {
        final boolean admin = "admin".equals(role);
        final String pay = str(t, "status");
        final String po = str(t, "payout_status");
        final String ref = str(t, "reference");
        String label;
        int fg, bg;
        if ("paid".equals(po)) {
            label = "Payé";
            fg = Kit.PRIMARY;
            bg = Kit.PRIMARY_SOFT;
        } else if ("reported".equals(po)) {
            label = "Signalé";
            fg = Kit.RED;
            bg = Kit.RED_SOFT;
        } else if ("proof_sent".equals(po)) {
            label = "Preuves envoyées";
            fg = Kit.AMBER;
            bg = Kit.AMBER_SOFT;
        } else if ("underpaid".equals(pay)) {
            label = "Montant insuffisant";
            fg = Kit.RED;
            bg = Kit.RED_SOFT;
        } else if ("approved".equals(pay)) {
            label = "Paiement reçu";
            fg = Kit.PRIMARY;
            bg = Kit.PRIMARY_SOFT;
        } else if (t.optBoolean("expired", false)) {
            label = "Expiré";
            fg = Kit.MUTED;
            bg = Kit.BG;
        } else {
            label = "En attente de paiement";
            fg = Kit.AMBER;
            bg = Kit.AMBER_SOFT;
        }

        LinearLayout card = k.card();
        card.setPadding(k.dp(14), k.dp(14), k.dp(14), k.dp(14));
        LinearLayout top = k.hbox();
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = k.text("\u25C6", 18, Kit.BNB_DARK, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(k.circle(Kit.BNB));
        top.addView(logo, k.size(42, 42));
        Countries.Country cc = Countries.byIso(str(t, "country"));
        LinearLayout mid = k.vbox();
        mid.addView(k.text("Paiement BNB", 15, Kit.TEXT, true));
        mid.addView(k.text((cc != null ? cc.flag() + " " + cc.name : str(t, "country")) + "  ·  " + str(t, "recipient_operator"),
                12.5f, Kit.MUTED, false));
        LinearLayout.LayoutParams mp = k.weight(1);
        mp.leftMargin = k.dp(12);
        top.addView(mid, mp);
        LinearLayout right = k.vbox();
        right.setGravity(Gravity.END);
        right.addView(k.text(str(t, "amount_usd") + " USD", 15, Kit.TEXT, true));
        LinearLayout.LayoutParams bp = k.wrap();
        bp.topMargin = k.dp(4);
        bp.gravity = Gravity.END;
        right.addView(k.pill(label, fg, bg), bp);
        top.addView(right, k.wrap());
        card.addView(top);

        StringBuilder sb = new StringBuilder();
        sb.append("Numéro qui reçoit : +").append(str(t, "recipient_phone"));
        if (!str(t, "payout_amount").isEmpty()) {
            sb.append("\nMontant : \u2248 ").append(fmt(t.optLong("payout_amount"))).append(" ").append(str(t, "recipient_currency"));
        }
        if (!str(t, "expected_bnb").isEmpty()) {
            sb.append("\n").append(new BigDecimal(str(t, "expected_bnb")).stripTrailingZeros().toPlainString()).append(" BNB");
        }
        if ("reported".equals(po)) sb.append("\nSignalé : ").append(str(t, "report_note"));
        if ("pending".equals(pay) && !t.optBoolean("expired", false)) {
            sb.append("\nExpire dans ").append(leftText(str(t, "created_at"))).append(" (24 h maximum)");
        }
        sb.append("\n").append(when(str(t, "created_at")));
        card.addView(k.text(sb.toString(), 12.5f, Kit.MUTED, false), k.top(10));

        if (!admin && ("awaiting".equals(po) || "reported".equals(po)) && !"underpaid".equals(pay) && !t.optBoolean("expired", false)) {
            card.addView(proofSection(ref, parseMs(str(t, "created_at")), t.optInt("proof_count", 0), false, null), k.top(12));
        }
        if (!admin && "paid".equals(po)) {
            final TextView rb = k.outlineButton("Argent non reçu ? Signaler", Kit.RED);
            rb.setOnClickListener(v -> confirmSheet("Signaler un problème ?",
                    "L'administrateur sera prévenu que l'argent n'est pas arrivé au +" + str(t, "recipient_phone") + ".",
                    "Signaler", Kit.RED, () -> {
                        k.busy(rb, true);
                        io.execute(() -> {
                            try {
                                api.cryptoReport(ref, "Argent non reçu");
                                main.post(() -> {
                                    toast("Signalement envoyé à l'administrateur.");
                                    if ("history".equals(tab)) showTab("history");
                                });
                            } catch (Exception e) {
                                main.post(() -> {
                                    k.busy(rb, false);
                                    handleError(e, null);
                                });
                            }
                        });
                    }));
            card.addView(rb, k.top(12));
        }
        return card;
    }

    // ------------------------------------------------------------------ paiements BNB : décaissements à traiter (administrateur)

    private void loadImage(final ImageView iv, final String url, final Runnable afterLoad) {
        Bitmap cached = imgCache.get(url);
        if (cached != null) {
            iv.setImageBitmap(cached);
            return;
        }
        io.execute(() -> {
            try {
                byte[] b = api.download(url);
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(b, 0, b.length, o);
                int sample = 1;
                while (Math.max(o.outWidth, o.outHeight) / sample > 1600) sample *= 2;
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = sample;
                final Bitmap bm = BitmapFactory.decodeByteArray(b, 0, b.length, o2);
                if (bm == null) return;
                main.post(() -> {
                    imgCache.put(url, bm);
                    iv.setImageBitmap(bm);
                    if (afterLoad != null) afterLoad.run();
                });
            } catch (Exception ignored) {
                // miniature indisponible : le lien signé a peut-être expiré, un rafraîchissement le renouvelle
            }
        });
    }

    private void showFullImage(String url) {
        Bitmap bm = imgCache.get(url);
        if (bm == null) return;
        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(this);
        iv.setBackgroundColor(Color.BLACK);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageBitmap(bm);
        iv.setOnClickListener(v -> d.dismiss());
        d.setContentView(iv);
        d.show();
    }

    /** Pastille « Utilisateurs (n) » : nombre d'inscriptions à valider. */
    private void refreshUsersBadge() {
        if (!"admin".equals(role)) return;
        io.execute(() -> {
            try {
                final int n = api.usersPending().length();
                main.post(() -> {
                    int i = navKeys.indexOf("users");
                    if (i >= 0) navLabels.get(i).setText(n > 0 ? "Utilisateurs (" + n + ")" : "Utilisateurs");
                });
            } catch (Exception ignored) {
                // serveur pas encore à jour ou réseau coupé : pas de pastille
            }
        });
    }

    /** « Mes utilisateurs » : inscriptions à valider, puis tous les comptes. */
    private void showUsers() {
        if (!"admin".equals(role)) {
            showTab("collect");
            return;
        }
        content.addView(k.text("Chargement…", 14, Kit.MUTED, false));
        io.execute(() -> {
            try {
                final JSONArray arr = api.usersList();
                main.post(() -> {
                    if (!"users".equals(tab)) return;
                    content.removeAllViews();
                    List<JSONObject> pending = new ArrayList<>();
                    List<JSONObject> all = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject u = arr.optJSONObject(i);
                        if (u == null) continue;
                        if (u.optBoolean("approved", true)) all.add(u);
                        else pending.add(u);
                    }
                    int pi = navKeys.indexOf("users");
                    if (pi >= 0) navLabels.get(pi).setText(pending.isEmpty() ? "Utilisateurs" : "Utilisateurs (" + pending.size() + ")");
                    content.addView(k.sectionLabel("Inscriptions à valider (" + pending.size() + ")"));
                    if (pending.isEmpty()) {
                        content.addView(k.text("Aucune inscription en attente.", 13.5f, Kit.MUTED, false), k.top(6));
                    }
                    for (JSONObject u : pending) content.addView(pendingUserCard(u), k.top(8));
                    content.addView(k.sectionLabel("Mes utilisateurs (" + all.size() + ")"), k.top(22));
                    for (JSONObject u : all) content.addView(userCard(u), k.top(8));
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (!"users".equals(tab)) return;
                    content.removeAllViews();
                    content.addView(k.text(errMsg(e), 14, Kit.RED, false));
                });
            }
        });
    }

    private View userCard(final JSONObject u) {
        final String name = (str(u, "first_name") + " " + str(u, "last_name")).trim();
        final boolean admin = "admin".equals(str(u, "role"));
        LinearLayout card = k.card();
        card.setPadding(k.dp(14), k.dp(12), k.dp(14), k.dp(12));
        LinearLayout top = k.hbox();
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(k.text(name.isEmpty() ? str(u, "email") : name, 15, Kit.TEXT, true), k.weight(1));
        top.addView(admin ? k.pill("Administrateur", Kit.PRIMARY, Kit.PRIMARY_SOFT) : k.pill("Agent", Kit.MUTED, Kit.BG), k.wrap());
        card.addView(top);
        card.addView(k.text(str(u, "email") + "\nInscrit le " + when(str(u, "created_at")), 12.5f, Kit.MUTED, false), k.top(4));
        if (admin) return card;
        final String id = str(u, "user_id");
        final boolean blocked = u.optBoolean("blocked", false);
        if (blocked) {
            card.addView(k.text("Compte bloqué", 12.5f, Kit.RED, true), k.top(4));
            final TextView unblock = k.outlineButton("Débloquer ce compte", Kit.PRIMARY);
            unblock.setOnClickListener(v -> {
                k.busy(unblock, true);
                io.execute(() -> {
                    try {
                        api.userBlock(id, false);
                        main.post(() -> {
                            toast("Compte débloqué.");
                            if ("users".equals(tab)) showTab("users");
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            k.busy(unblock, false);
                            handleError(e, null);
                        });
                    }
                });
            });
            card.addView(unblock, k.top(10));
        } else {
            TextView block = k.outlineButton("Bloquer ce compte", Kit.RED);
            block.setOnClickListener(v -> confirmSheet("Bloquer ce compte ?",
                    str(u, "email") + " ne pourra plus utiliser l'application (paiements, formations, service client) "
                            + "jusqu'à ce que vous le débloquiez.", "Bloquer", Kit.RED, () -> {
                        io.execute(() -> {
                            try {
                                api.userBlock(id, true);
                                main.post(() -> {
                                    toast("Compte bloqué.");
                                    if ("users".equals(tab)) showTab("users");
                                });
                            } catch (Exception e) {
                                main.post(() -> handleError(e, null));
                            }
                        });
                    }));
            card.addView(block, k.top(10));
        }
        return card;
    }

    private View pendingUserCard(final JSONObject u) {
        final String id = str(u, "user_id");
        final String name = (str(u, "first_name") + " " + str(u, "last_name")).trim();
        LinearLayout card = k.card();
        card.setPadding(k.dp(14), k.dp(14), k.dp(14), k.dp(14));
        LinearLayout identite = k.hbox();
        identite.setGravity(Gravity.CENTER_VERTICAL);
        final ImageView photo = new ImageView(this);
        photo.setBackground(k.box(Kit.PRIMARY_SOFT, 0, 48));
        identite.addView(photo, k.size(96, 96));
        LinearLayout textes = k.vbox();
        textes.addView(k.text(name.isEmpty() ? str(u, "email") : name, 15, Kit.TEXT, true));
        textes.addView(k.text(str(u, "email") + "\nInscrit le " + when(str(u, "created_at")), 12.5f, Kit.MUTED, false), k.top(4));
        final TextView photoNote = k.text("Chargement de la photo…", 12, Kit.MUTED, false);
        textes.addView(photoNote, k.top(4));
        LinearLayout.LayoutParams tp = k.weight(1);
        tp.leftMargin = k.dp(12);
        identite.addView(textes, tp);
        card.addView(identite);
        io.execute(() -> {
            try {
                final String b64 = api.signupPhoto(id);
                if (b64.isEmpty()) {
                    main.post(() -> photoNote.setText("Aucune photo envoyée."));
                    return;
                }
                byte[] raw = Base64.decode(b64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length);
                if (bmp == null) {
                    main.post(() -> photoNote.setText("Photo illisible."));
                    return;
                }
                final Bitmap rond = roundBitmap(bmp, k.dp(192));
                main.post(() -> {
                    photo.setImageBitmap(rond);
                    photoNote.setText("Photo supprimée du serveur après votre décision.");
                });
            } catch (Exception e) {
                main.post(() -> photoNote.setText("Photo indisponible."));
            }
        });
        LinearLayout row = k.hbox();
        final TextView no = k.outlineButton("Refuser", Kit.RED);
        final TextView yes = k.button("Valider", Kit.PRIMARY, Color.WHITE);
        LinearLayout.LayoutParams np = k.weight(1);
        np.rightMargin = k.dp(8);
        row.addView(no, np);
        row.addView(yes, k.weight(1));
        card.addView(row, k.top(12));
        yes.setOnClickListener(v -> {
            k.busy(yes, true);
            io.execute(() -> {
                try {
                    api.userApprove(id);
                    main.post(() -> {
                        toast("Inscription validée.");
                        if ("users".equals(tab)) showTab("users");
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        k.busy(yes, false);
                        handleError(e, null);
                    });
                }
            });
        });
        no.setOnClickListener(v -> confirmSheet("Refuser cette inscription ?",
                "Le compte " + str(u, "email") + " n'aura pas accès à l'application.", "Refuser", Kit.RED, () -> {
                    io.execute(() -> {
                        try {
                            api.userReject(id);
                            main.post(() -> {
                                toast("Inscription refusée.");
                                if ("users".equals(tab)) showTab("users");
                            });
                        } catch (Exception e) {
                            main.post(() -> handleError(e, null));
                        }
                    });
                }));
        return card;
    }

    // ------------------------------------------------------------------ versements échoués à reprendre

    private static long failedAmount(JSONObject t) {
        return !str(t, "payout_amount").isEmpty() ? t.optLong("payout_amount") : t.optLong("net_amount");
    }

    private static String failedCurrency(JSONObject t) {
        return !str(t, "recipient_currency").isEmpty() ? str(t, "recipient_currency") : str(t, "currency");
    }

    /** Encaissements réussis dont le versement au bénéficiaire a échoué : l'administrateur les voit ici et décaisse. */
    private View failedQueue() {
        final LinearLayout wrap = k.vbox();
        if (!"admin".equals(role)) return wrap;
        io.execute(() -> {
            try {
                final JSONArray arr = api.failedPayouts();
                main.post(() -> {
                    if (!"payout".equals(tab) || arr.length() == 0) return;
                    wrap.addView(k.sectionLabel("Versements échoués à effectuer (" + arr.length() + ")"));
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject t = arr.optJSONObject(i);
                        if (t != null) wrap.addView(failedCard(t), k.top(8));
                    }
                });
            } catch (Exception ignored) {
                // migration SQL pas encore appliquée ou réseau coupé : le reste de l'écran reste utilisable
            }
        });
        return wrap;
    }

    private String failedWhere(JSONObject t) {
        String iso = !str(t, "recipient_country").isEmpty() ? str(t, "recipient_country") : str(t, "country");
        Countries.Country cc = Countries.byIso(iso);
        return cc != null ? cc.flag() + " " + cc.name : iso;
    }

    private View failedCard(final JSONObject t) {
        final String where = failedWhere(t);
        LinearLayout card = k.card();
        card.setPadding(k.dp(14), k.dp(14), k.dp(14), k.dp(14));
        LinearLayout top = k.hbox();
        top.setGravity(Gravity.CENTER_VERTICAL);
        String who = str(t, "recipient_name").isEmpty() ? "Bénéficiaire" : str(t, "recipient_name");
        top.addView(k.text(who, 16, Kit.TEXT, true), k.weight(1));
        top.addView(k.text("\u2248 " + fmt(failedAmount(t)) + " " + failedCurrency(t), 16, Kit.TEXT, true), k.wrap());
        card.addView(top);
        card.addView(k.text(where + "  ·  " + str(t, "recipient_operator") + "\nNuméro : +" + str(t, "recipient_phone"),
                13.5f, Kit.TEXT, false), k.top(8));
        TextView why = k.text("\u26A0 " + str(t, "fail_reason"), 13, Kit.RED, true);
        why.setPadding(k.dp(12), k.dp(10), k.dp(12), k.dp(10));
        why.setBackground(k.box(Kit.RED_SOFT, 0, 12));
        card.addView(why, k.top(10));
        TextView open = k.button("Voir les détails et décaisser", Kit.RED, Color.WHITE);
        open.setOnClickListener(v -> failedSheet(t, where));
        card.addView(open, k.top(12));
        return card;
    }

    /** Détails du versement échoué : l'administrateur appuie sur « Décaisser » pour envoyer l'argent au numéro concerné. */
    private void failedSheet(final JSONObject t, String where) {
        final String ref = str(t, "external_reference");
        final boolean check = t.optBoolean("fail_check", false);
        LinearLayout box = k.vbox();
        box.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
        box.addView(k.text("Versement à effectuer", 20, Kit.TEXT, true));
        box.addView(k.text("Le client a bien payé, mais l'argent n'est pas arrivé chez le bénéficiaire. "
                + "En appuyant sur Décaisser, il est envoyé depuis votre wallet au numéro ci-dessous.", 14, Kit.MUTED, false), k.top(8));

        LinearLayout rows = k.vbox();
        rows.setPadding(k.dp(14), k.dp(6), k.dp(14), k.dp(6));
        rows.setBackground(k.box(Kit.BG, 0, 14));
        rows.addView(receiptRow("Bénéficiaire", str(t, "recipient_name").isEmpty() ? "-" : str(t, "recipient_name"), false));
        rows.addView(receiptRow("Pays", where, false));
        rows.addView(receiptRow("Réseau", str(t, "recipient_operator"), false));
        rows.addView(receiptRow("Numéro", "+" + str(t, "recipient_phone"), false));
        rows.addView(receiptRow("Montant à envoyer", "\u2248 " + fmt(failedAmount(t)) + " " + failedCurrency(t), true));
        rows.addView(receiptRow("Payé par", "+" + str(t, "phone") + " (" + str(t, "operator") + ")", false));
        rows.addView(receiptRow("Montant payé", fmt(t.optLong("amount")) + " " + str(t, "currency"), false));
        rows.addView(receiptRow("Encaissé le", when(str(t, "created_at")), false));
        box.addView(rows, k.top(16));

        TextView why = k.text("\u26A0 " + str(t, "fail_reason"), 13.5f, Kit.RED, true);
        why.setPadding(k.dp(12), k.dp(10), k.dp(12), k.dp(10));
        why.setBackground(k.box(Kit.RED_SOFT, 0, 12));
        box.addView(why, k.top(12));
        if (check) {
            box.addView(k.text("Résultat incertain : avant de décaisser, vérifiez dans l'Historique que l'argent n'est pas déjà parti "
                    + "pour éviter de payer deux fois.", 13, Kit.MUTED, false), k.top(10));
        }

        TextView yes = k.button(check ? "J'ai vérifié : Décaisser" : "Décaisser", Kit.RED, Color.WHITE);
        TextView settled = k.outlineButton("Déjà réglé, retirer de la liste", Kit.PRIMARY);
        TextView no = k.outlineButton("Fermer", Kit.MUTED);
        box.addView(yes, k.top(16));
        box.addView(settled, k.top(10));
        box.addView(no, k.top(10));
        final Dialog d = sheet(box, 0);
        no.setOnClickListener(v -> d.dismiss());
        yes.setOnClickListener(v -> {
            k.busy(yes, true);
            io.execute(() -> {
                try {
                    api.failedPayoutSend(ref, check);
                    main.post(() -> {
                        d.dismiss();
                        toast("Versement envoyé au bénéficiaire.");
                        if ("payout".equals(tab)) showTab("payout");
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        k.busy(yes, false);
                        handleError(e, null);
                    });
                }
            });
        });
        settled.setOnClickListener(v -> {
            k.busy(settled, true);
            io.execute(() -> {
                try {
                    api.failedPayoutClose(ref);
                    main.post(() -> {
                        d.dismiss();
                        toast("Retiré de la liste.");
                        if ("payout".equals(tab)) showTab("payout");
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        k.busy(settled, false);
                        handleError(e, null);
                    });
                }
            });
        });
        d.show();
    }

    /** Liste des décaissements BNB à traiter : pays, réseau, numéro, preuves, bouton « Décaisser ». */
    private View bnbQueue() {
        final LinearLayout wrap = k.vbox();
        if (!"admin".equals(role)) return wrap;
        io.execute(() -> {
            try {
                final JSONArray arr = api.cryptoList();
                main.post(() -> {
                    if (!"payout".equals(tab)) return;
                    if (arr.length() == 0) {
                        wrap.addView(k.text("Aucun paiement crypto en attente.", 13.5f, Kit.MUTED, false));
                        return;
                    }
                    wrap.addView(k.sectionLabel("Paiements crypto à traiter (" + arr.length() + ")"));
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject t = arr.optJSONObject(i);
                        if (t != null) wrap.addView(bnbQueueCard(t), k.top(8));
                    }
                });
            } catch (Exception ignored) {
                // migration SQL pas encore appliquée ou réseau coupé : le décaissement Mobile Money reste utilisable
            }
        });
        return wrap;
    }

    private View bnbQueueCard(final JSONObject t) {
        final String pay = str(t, "status");
        final String phone = str(t, "recipient_phone");
        Countries.Country cc = Countries.byIso(str(t, "country"));
        final String where = cc != null ? cc.flag() + " " + cc.name : str(t, "country");

        LinearLayout card = k.card();
        card.setPadding(k.dp(14), k.dp(14), k.dp(14), k.dp(14));
        LinearLayout top = k.hbox();
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(k.text(where, 16, Kit.TEXT, true), k.weight(1));
        top.addView(k.text(str(t, "amount_usd") + " USD", 16, Kit.TEXT, true), k.wrap());
        card.addView(top);

        StringBuilder sb = new StringBuilder();
        sb.append("Réseau : ").append(str(t, "recipient_operator"));
        sb.append("\nNuméro : +").append(phone);
        if (!str(t, "payout_amount").isEmpty()) {
            sb.append("\nÀ envoyer : \u2248 ").append(fmt(t.optLong("payout_amount"))).append(" ").append(str(t, "recipient_currency"));
        }
        sb.append("\nPaiement BNB : ").append("approved".equals(pay) ? "reçu et confirmé"
                : "underpaid".equals(pay) ? "montant insuffisant"
                : "à vérifier dans votre wallet avec la preuve (expire dans " + leftText(str(t, "created_at")) + ")");
        if (str(t, "proof_sent_at").isEmpty()) sb.append("\nPreuves : pas encore envoyées");
        else sb.append("\nPreuves reçues le ").append(when(str(t, "proof_sent_at")));
        card.addView(k.text(sb.toString(), 13.5f, Kit.TEXT, false), k.top(10));

        if ("reported".equals(str(t, "payout_status"))) {
            TextView rep = k.text("⚠ Le client signale : " + (str(t, "report_note").isEmpty() ? "argent non reçu" : str(t, "report_note")),
                    13.5f, Kit.RED, true);
            rep.setPadding(k.dp(12), k.dp(10), k.dp(12), k.dp(10));
            rep.setBackground(k.box(Kit.RED_SOFT, 0, 12));
            card.addView(rep, k.top(10));
        }

        JSONArray proofs = t.optJSONArray("proofs");
        if (proofs != null && proofs.length() > 0) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = k.hbox();
            hs.addView(row);
            for (int i = 0; i < proofs.length(); i++) {
                final String url = proofs.optString(i);
                final ImageView iv = new ImageView(this);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackground(k.box(Kit.BG, 0, 12));
                iv.setClipToOutline(true);
                loadImage(iv, url, null);
                iv.setOnClickListener(v -> showFullImage(url));
                LinearLayout.LayoutParams ip = k.size(96, 96);
                ip.rightMargin = k.dp(8);
                row.addView(iv, ip);
            }
            card.addView(hs, k.top(12));
            card.addView(k.text("Touchez une image pour l'agrandir.", 12, Kit.MUTED, false), k.top(6));
        }

        final String po = str(t, "payout_status");
        if ("proof_sent".equals(po) || "reported".equals(po)) {
            TextView go = k.button("Décaisser", Kit.RED, Color.WHITE);
            go.setOnClickListener(v -> payoutSheet(t, where));
            card.addView(go, k.top(12));
        } else {
            TextView wait = k.text("En attente du client : paiement BNB puis preuves. Le bouton Décaisser apparaîtra à la réception des preuves.",
                    12.5f, Kit.MUTED, false);
            card.addView(wait, k.top(12));
        }
        return card;
    }

    /** Décaissement manuel : l'administrateur voit pays, réseau et numéro, envoie l'argent, puis marque « Payé ». */
    private void payoutSheet(final JSONObject t, String where) {
        final String phone = str(t, "recipient_phone");
        final String ref = str(t, "reference");
        LinearLayout box = k.vbox();
        box.setPadding(k.dp(20), k.dp(20), k.dp(20), k.dp(20));
        box.addView(k.text("Décaisser manuellement", 20, Kit.TEXT, true));
        box.addView(k.text("Envoyez vous-même l'argent au numéro ci-dessous, puis confirmez. "
                + "Le client verra « Payé » et pourra signaler si l'argent n'arrive pas.", 14, Kit.MUTED, false), k.top(8));
        LinearLayout rows = k.vbox();
        rows.setPadding(k.dp(14), k.dp(6), k.dp(14), k.dp(6));
        rows.setBackground(k.box(Kit.BG, 0, 14));
        rows.addView(receiptRow("Pays", where, false));
        rows.addView(receiptRow("Réseau", str(t, "recipient_operator"), false));
        rows.addView(receiptRow("Numéro", "+" + phone, true));
        rows.addView(receiptRow("Montant payé", str(t, "amount_usd") + " USD", false));
        box.addView(rows, k.top(16));

        TextView copyNum = k.outlineButton("Copier le numéro", Kit.PRIMARY);
        TextView yes = k.button("J'ai envoyé l'argent : marquer Payé", Kit.PRIMARY, Color.WHITE);
        TextView no = k.outlineButton("Annuler", Kit.MUTED);
        box.addView(copyNum, k.top(16));
        box.addView(yes, k.top(10));
        box.addView(no, k.top(10));
        final Dialog d = sheet(box, 0);
        copyNum.setOnClickListener(v -> {
            copy("Numéro", "+" + phone);
            toast("Numéro copié.");
        });
        no.setOnClickListener(v -> d.dismiss());
        yes.setOnClickListener(v -> {
            k.busy(yes, true);
            io.execute(() -> {
                try {
                    api.cryptoPay(ref);
                    main.post(() -> {
                        d.dismiss();
                        toast("Marqué comme payé.");
                        if ("payout".equals(tab)) showTab("payout");
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        k.busy(yes, false);
                        handleError(e, null);
                    });
                }
            });
        });
        d.show();
    }

    // ------------------------------------------------------------------ service client

    private static final String SUPPORT_GREETING =
            "Bonjour ! Je suis l'assistant de l'application. Décrivez votre problème, je vous réponds tout de suite. "
                    + "Si je ne trouve pas la solution, l'administrateur prendra le relais.";

    private String supportTarget = null;   // admin : client dont la conversation est ouverte
    private String supportLabel = "";
    private Runnable beat;
    private boolean appVisible = true;

    /** L'administrateur donne un signe de vie toutes les 30 s tant que l'appli est ouverte : c'est ce qui affiche « En ligne ». */
    private void startBeat() {
        stopBeat();
        if (!"admin".equals(role)) return;
        beat = new Runnable() {
            @Override
            public void run() {
                if (appVisible && api.isLoggedIn()) {
                    io.execute(() -> {
                        try {
                            api.ping();
                        } catch (Exception ignored) {
                            // réseau coupé : on réessaie au prochain battement
                        }
                    });
                }
                main.postDelayed(this, 30000);
            }
        };
        main.post(beat);
    }

    private void stopBeat() {
        if (beat != null) main.removeCallbacks(beat);
        beat = null;
    }

    private void setOnlinePill(TextView pill, boolean online) {
        pill.setText(online ? "● En ligne" : "○ Hors ligne");
        pill.setTextColor(online ? Kit.PRIMARY : Kit.MUTED);
        pill.setBackground(k.box(online ? Kit.PRIMARY_SOFT : 0xFFE9EEEB, 0, 10));
    }

    /** Carte du service client en haut de l'accueil (visible par tous les utilisateurs). */
    private View supportCard() { return supportCard(false); }

    private View supportCard(final boolean big) {
        final boolean admin = "admin".equals(role);
        LinearLayout row = k.hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(k.dp(big ? 20 : 14), k.dp(big ? 22 : 12), k.dp(big ? 20 : 14), k.dp(big ? 22 : 12));
        row.setBackground(k.box(Kit.SURFACE, big ? Kit.PRIMARY : Kit.BORDER, 14));
        row.addView(k.icon(Kit.IconView.CHAT, big ? 34 : 26, Kit.PRIMARY), k.size(big ? 34 : 26, big ? 34 : 26));
        LinearLayout mid = k.vbox();
        mid.addView(k.text("Service client", big ? 20 : 15, Kit.TEXT, true));
        final TextView sub = k.text(admin ? "Messages de vos clients" : "Une question ? Réponse immédiate.", big ? 15 : 12.5f, Kit.MUTED, false);
        mid.addView(sub);
        LinearLayout.LayoutParams mp = k.weight(1);
        mp.leftMargin = k.dp(12);
        row.addView(mid, mp);
        final TextView pill = k.pill("…", Kit.MUTED, 0xFFE9EEEB);
        row.addView(pill, k.wrap());
        row.setClickable(true);
        row.setOnClickListener(v -> showTab("support"));
        io.execute(() -> {
            try {
                final JSONObject s = api.supportStatus();
                main.post(() -> {
                    setOnlinePill(pill, s.optBoolean("admin_online"));
                    int n = s.optInt("pending", 0);
                    if (admin && n > 0) sub.setText(n + " conversation(s) à traiter");
                });
            } catch (Exception ignored) {
                // la carte reste neutre si le statut est indisponible
            }
        });
        return row;
    }

    private void showSupport() {
        if ("admin".equals(role) && supportTarget == null) showSupportInbox();
        else showChat("admin".equals(role) ? supportTarget : null);
    }

    private void scrollToEnd() {
        if (scroll == null || content == null) return;
        scroll.post(() -> scroll.scrollTo(0, content.getHeight()));
    }

    private View addBubble(LinearLayout list, String sender, String body, String iso, boolean adminView) {
        final boolean mine = adminView ? "admin".equals(sender) : "user".equals(sender);
        int fill, fg, labelColor, stroke;
        String label;
        if (mine) {
            fill = Kit.PRIMARY; fg = Color.WHITE; labelColor = 0xCCFFFFFF; stroke = 0; label = "Vous";
        } else if ("admin".equals(sender)) {
            fill = Kit.PRIMARY_SOFT; fg = Kit.TEXT; labelColor = Kit.PRIMARY; stroke = 0; label = "Administrateur";
        } else if ("ai".equals(sender)) {
            fill = Kit.SURFACE; fg = Kit.TEXT; labelColor = Kit.MUTED; stroke = Kit.BORDER; label = "Assistant";
        } else {
            fill = Kit.SURFACE; fg = Kit.TEXT; labelColor = Kit.MUTED; stroke = Kit.BORDER; label = "Client";
        }
        LinearLayout b = k.vbox();
        b.setPadding(k.dp(14), k.dp(10), k.dp(14), k.dp(10));
        b.setBackground(k.box(fill, stroke, 16));
        b.addView(k.text(label, 11.5f, labelColor, true));
        b.addView(k.text(body, 15, fg, false), k.top(2));
        if (iso != null && !iso.isEmpty()) {
            b.addView(k.text(when(iso), 11, mine ? 0xB3FFFFFF : Kit.MUTED, false), k.top(4));
        }
        LinearLayout.LayoutParams lp = k.wrap();
        lp.topMargin = k.dp(8);
        lp.gravity = mine ? Gravity.END : Gravity.START;
        if (mine) lp.leftMargin = k.dp(44);
        else lp.rightMargin = k.dp(44);
        list.addView(b, lp);
        return b;
    }

    private boolean appendMessages(LinearLayout list, JSONArray arr, long[] lastId, boolean adminView) {
        boolean added = false;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject m = arr.optJSONObject(i);
            if (m == null) continue;
            long id = m.optLong("id");
            if (id <= lastId[0]) continue;
            addBubble(list, str(m, "sender"), str(m, "body"), str(m, "created_at"), adminView);
            lastId[0] = id;
            added = true;
        }
        return added;
    }

    /** Admin : liste des clients qui ont écrit, ceux à traiter en premier. */
    private void showSupportInbox() {
        final LinearLayout list = k.vbox();
        final StatusBox info = new StatusBox();
        info.loading("Chargement des conversations…");
        content.addView(info.box, k.top(0));
        content.addView(list, k.top(4));
        poller = new Runnable() {
            @Override
            public void run() {
                final Runnable self = this;
                io.execute(() -> {
                    try {
                        final JSONArray arr = api.supportInbox();
                        main.post(() -> {
                            if (!"support".equals(tab) || supportTarget != null || poller != self) return;
                            if (arr.length() == 0) info.warn("Aucun message client pour le moment.");
                            else info.hide();
                            renderInbox(list, arr);
                            main.postDelayed(self, 8000);
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            if (poller != self) return;
                            handleError(e, info);
                            if (api.isLoggedIn()) main.postDelayed(self, 10000);
                        });
                    }
                });
            }
        };
        main.post(poller);
    }

    private void renderInbox(LinearLayout list, JSONArray arr) {
        list.removeAllViews();
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject c = arr.optJSONObject(i);
            if (c == null) continue;
            final String uid = str(c, "user_id");
            String email = str(c, "email");
            final String label = email.isEmpty() ? "Client" : email;
            final boolean pending = c.optBoolean("pending");
            LinearLayout card = k.card();
            card.setClickable(true);
            LinearLayout top = k.hbox();
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(k.text(label, 15, Kit.TEXT, true), k.weight(1));
            if (pending) top.addView(k.pill("À traiter", Kit.AMBER, Kit.AMBER_SOFT), k.wrap());
            card.addView(top);
            String last = str(c, "last_body");
            if (last.length() > 90) last = last.substring(0, 90) + "…";
            card.addView(k.text(last, 13.5f, Kit.MUTED, false), k.top(4));
            card.addView(k.text(when(str(c, "last_at")), 11.5f, Kit.MUTED, false), k.top(4));
            card.setOnClickListener(v -> {
                supportTarget = uid;
                supportLabel = label;
                showTab("support");
            });
            list.addView(card, k.top(i == 0 ? 0 : 10));
        }
    }

    /** Conversation : le client parle à l'assistant IA ; l'admin répond à un client. */
    private void showChat(final String target) {
        final boolean adminView = target != null;
        final LinearLayout list = k.vbox();
        final long[] lastId = {0};
        final boolean[] sending = {false};
        final StatusBox info = new StatusBox();

        if (adminView) {
            TextView back = k.outlineButton("← Toutes les conversations", Kit.PRIMARY);
            back.setOnClickListener(v -> {
                supportTarget = null;
                showTab("support");
            });
            content.addView(back, k.top(0));
        }
        final TextView pill = k.pill("…", Kit.MUTED, 0xFFE9EEEB);
        LinearLayout.LayoutParams pp = k.wrap();
        pp.topMargin = k.dp(adminView ? 12 : 0);
        content.addView(pill, pp);
        content.addView(info.box, k.top(10));
        content.addView(list, k.top(4));

        LinearLayout inputRow = k.hbox();
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText input = k.field(adminView ? "Votre réponse…" : "Écrivez votre message…",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        final TextView send = k.button("Envoyer", Kit.PRIMARY, Color.WHITE);
        inputRow.addView(input, k.weight(1));
        LinearLayout.LayoutParams sp = k.wrap();
        sp.leftMargin = k.dp(8);
        inputRow.addView(send, sp);
        content.addView(inputRow, k.top(14));

        final Runnable doSend = () -> {
            final String text = input.getText().toString().trim();
            if (text.isEmpty() || sending[0]) return;
            sending[0] = true;
            k.busy(send, true);
            input.setText("");
            final List<View> temp = new ArrayList<>();
            temp.add(addBubble(list, adminView ? "admin" : "user", text, null, adminView));
            if (!adminView) temp.add(addBubble(list, "ai", "L'assistant écrit…", null, false));
            scrollToEnd();
            io.execute(() -> {
                try {
                    final JSONArray got;
                    final boolean online;
                    if (adminView) {
                        JSONObject r = api.supportReply(target, text);
                        got = new JSONArray().put(r.optJSONObject("message"));
                        online = true;
                    } else {
                        JSONObject r = api.supportSend(text);
                        JSONArray a = r.optJSONArray("messages");
                        got = a != null ? a : new JSONArray();
                        online = r.optBoolean("admin_online");
                    }
                    main.post(() -> {
                        for (View v : temp) list.removeView(v);
                        sending[0] = false;
                        k.busy(send, false);
                        if (!adminView) setOnlinePill(pill, online);
                        appendMessages(list, got, lastId, adminView);
                        info.hide();
                        scrollToEnd();
                    });
                } catch (Exception e) {
                    main.post(() -> {
                        for (View v : temp) list.removeView(v);
                        sending[0] = false;
                        k.busy(send, false);
                        input.setText(text);
                        handleError(e, info);
                    });
                }
            });
        };
        send.setOnClickListener(v -> doSend.run());
        input.setOnEditorActionListener((v, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                doSend.run();
                return true;
            }
            return false;
        });

        info.loading("Chargement…");
        poller = new Runnable() {
            boolean first = true;

            @Override
            public void run() {
                final Runnable self = this;
                if (sending[0]) {
                    main.postDelayed(self, 4000);
                    return;
                }
                io.execute(() -> {
                    try {
                        final JSONObject d = api.supportHistory(target);
                        main.post(() -> {
                            if (!"support".equals(tab) || poller != self) return;
                            setOnlinePill(pill, d.optBoolean("admin_online"));
                            if (!sending[0]) info.hide();
                            JSONArray arr = d.optJSONArray("messages");
                            if (arr == null) arr = new JSONArray();
                            if (first) {
                                first = false;
                                if (arr.length() == 0 && !adminView) addBubble(list, "ai", SUPPORT_GREETING, null, false);
                                if (arr.length() > 0) scrollToEnd();
                            }
                            if (!sending[0] && appendMessages(list, arr, lastId, adminView)) scrollToEnd();
                            main.postDelayed(self, 5000);
                        });
                    } catch (Exception e) {
                        main.post(() -> {
                            if (poller != self) return;
                            handleError(e, info);
                            if (api.isLoggedIn()) main.postDelayed(self, 8000);
                        });
                    }
                });
            }
        };
        main.post(poller);
    }
}
