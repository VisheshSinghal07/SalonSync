package com.example.salonsync;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shows salon photos stored as Base64 without stalling the screen. */
final class SalonImages {
    private static final int MAX_SIZE = 1024;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    // Sized in kilobytes.
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(16 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount() / 1024;
        }
    };

    private SalonImages() {}

    static void show(ImageView view, String encoded) {
        view.setTag(encoded);
        Bitmap cached = encoded == null ? null : CACHE.get(encoded);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        view.setImageResource(R.drawable.salon);
        if (encoded == null || encoded.length() <= 100) return;

        WORKER.execute(() -> {
            Bitmap bitmap = decode(encoded);
            if (bitmap == null) return;
            CACHE.put(encoded, bitmap);
            MAIN.post(() -> {
                // The row may have been reused for another salon meanwhile.
                if (encoded.equals(view.getTag())) view.setImageBitmap(bitmap);
            });
        });
    }

    private static Bitmap decode(String encoded) {
        try {
            byte[] bytes = Base64.decode(encoded, Base64.DEFAULT);
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
            options.inSampleSize = 1;
            while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > MAX_SIZE) {
                options.inSampleSize *= 2;
            }
            options.inJustDecodeBounds = false;
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Shrinks a picked photo so it does not bloat the database. */
    static Bitmap shrink(Bitmap bitmap) {
        int longest = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (longest <= MAX_SIZE) return bitmap;
        return Bitmap.createScaledBitmap(bitmap,
                bitmap.getWidth() * MAX_SIZE / longest, bitmap.getHeight() * MAX_SIZE / longest, true);
    }
}
