package io.github.aug769.coach;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.widget.Toast;

/** Raccourci « Ajouter le widget » : demande à l'écran d'accueil de le poser. */
public class AddWidget extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        AppWidgetManager m = getSystemService(AppWidgetManager.class);
        if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, PositionWidget.class), null, null))
            Toast.makeText(this, "Appui long sur l'écran d'accueil, puis Widgets, puis Coach échecs", Toast.LENGTH_LONG).show();
        finish();
    }
}
