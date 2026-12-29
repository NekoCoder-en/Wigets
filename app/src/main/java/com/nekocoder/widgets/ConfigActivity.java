package com.nekocoder.widgets;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;

/** Abre el selector de imágenes y aplica la elegida al widget. */
public class ConfigActivity extends Activity {
    private static final int PICK_IMAGE = 1;
    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        setResult(RESULT_CANCELED, result());

        // La actividad es pública para el launcher: solo acepta widgets propios.
        AppWidgetProviderInfo info =
                AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId);
        if (info == null || !new ComponentName(this, PhotoWidget.class).equals(info.provider)) {
            finish();
            return;
        }
        if (state == null) {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("image/*");
            startActivityForResult(pick, PICK_IMAGE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        Uri uri = data == null ? null : data.getData();
        if (requestCode != PICK_IMAGE || resultCode != RESULT_OK || uri == null) {
            finish();
            return;
        }
        Context app = getApplicationContext();
        PhotoWidget.WORKER.execute(() -> {
            boolean ok = apply(app, uri);
            runOnUiThread(() -> {
                if (ok) {
                    setResult(RESULT_OK, result());
                } else {
                    Toast.makeText(app, R.string.error_image, Toast.LENGTH_LONG).show();
                }
                finish();
            });
        });
    }

    private boolean apply(Context context, Uri uri) {
        File temp = ImageStore.temp(context, widgetId);
        try {
            ImageStore.copyToTemp(context, widgetId, uri);
            // Se dibuja antes de reemplazar, para conservar la imagen anterior si falla.
            WidgetRenderer.render(context, AppWidgetManager.getInstance(context), widgetId, temp);
            if (!temp.renameTo(ImageStore.file(context, widgetId))) {
                throw new IOException("No se pudo guardar la imagen");
            }
            return true;
        } catch (Exception | OutOfMemoryError e) {
            Log.w("Wigets", "No se pudo usar la imagen", e);
            temp.delete();
            return false;
        }
    }

    private Intent result() {
        return new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
    }
}
