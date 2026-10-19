package com.jayanidukaushalya.myticketsbyhewas.data.local;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import com.jayanidukaushalya.myticketsbyhewas.util.QrCodeUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Keeps generated ticket QR codes as PNG files in the app's internal storage
 * (files/ticket_qr), so a ticket opens with the saved image instead of
 * regenerating it every time.
 */
public final class QrImageStore {

    public interface Callback {
        void onLoaded(@Nullable Bitmap bitmap);
    }

    private static final String DIR_NAME = "ticket_qr";
    private static final Executor IO_EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private QrImageStore() {
    }

    public static void load(Context context, String ticketId, int sizePx, Callback callback) {
        Context appContext = context.getApplicationContext();
        IO_EXECUTOR.execute(() -> {
            File file = fileFor(appContext, ticketId);
            Bitmap bitmap = file.exists() ? BitmapFactory.decodeFile(file.getAbsolutePath()) : null;

            if (bitmap == null) {
                bitmap = QrCodeUtils.generateQrBitmap(ticketId, sizePx);
                if (bitmap != null) save(file, bitmap);
            }

            Bitmap result = bitmap;
            MAIN_HANDLER.post(() -> callback.onLoaded(result));
        });
    }

    public static void clear(Context context) {
        Context appContext = context.getApplicationContext();
        IO_EXECUTOR.execute(() -> {
            File[] files = directory(appContext).listFiles();
            if (files == null) return;
            for (File file : files) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        });
    }

    public static File directory(Context context) {
        File dir = new File(context.getFilesDir(), DIR_NAME);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    private static File fileFor(Context context, String ticketId) {
        String safeName = ticketId.replaceAll("[^A-Za-z0-9_-]", "_");
        return new File(directory(context), safeName + ".png");
    }

    private static void save(File file, Bitmap bitmap) {
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }
}
