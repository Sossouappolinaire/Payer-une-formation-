package bj.sebpay.app;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** Outils image : photo du téléphone -> JPEG réduit en base64, et base64 -> image. */
final class Photo {

    /** Image du téléphone -> JPEG réduit (1600 px max, < 900 Ko) en base64. */
    static String encoder(ContentResolver cr, Uri uri) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = cr.openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        int big = Math.max(o.outWidth, o.outHeight);
        if (big <= 0) throw new Api.ApiException("Image illisible.");
        int sample = 1;
        while (big / sample > 2000) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = cr.openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, o2);
        }
        if (bmp == null) throw new Api.ApiException("Image illisible.");
        int rot = 0;
        try (InputStream in = cr.openInputStream(uri)) {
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

    static Bitmap decoder(String base64) {
        try {
            byte[] b = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) {
            return null;
        }
    }

    private Photo() {}
}
