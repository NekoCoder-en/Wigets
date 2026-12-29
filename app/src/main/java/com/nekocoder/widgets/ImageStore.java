package com.nekocoder.widgets;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Guarda una copia privada de la imagen elegida para cada widget. */
final class ImageStore {
    private static final long MAX_FILE_BYTES = 20L * 1024 * 1024;

    static File file(Context context, int widgetId) {
        return new File(context.getFilesDir(), "widget_" + widgetId);
    }

    static File temp(Context context, int widgetId) {
        return new File(context.getFilesDir(), "widget_" + widgetId + ".tmp");
    }

    static File copyToTemp(Context context, int widgetId, Uri uri) throws IOException {
        File temp = temp(context, widgetId);
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(temp)) {
            if (in == null) throw new IOException("No se pudo abrir la imagen");
            byte[] buffer = new byte[16 * 1024];
            long total = 0;
            for (int read; (read = in.read(buffer)) != -1; ) {
                total += read;
                if (total > MAX_FILE_BYTES) throw new IOException("Archivo demasiado grande");
                out.write(buffer, 0, read);
            }
        }
        return temp;
    }

    static void delete(Context context, int widgetId) {
        file(context, widgetId).delete();
        temp(context, widgetId).delete();
    }
}
