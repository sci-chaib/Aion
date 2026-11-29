package com.aion.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

/*
 * Projet : Aion
 * Fichier : SettingsActivity.java
 * Description : Paramètres (sonnerie, report, vibration, format 12h/24h, notifications,
 *               autorisations) enregistrés dans SharedPreferences
 * Responsable(s) :
 * - Lamfannan Salma
 */
public class SettingsActivity extends AppCompatActivity {

    public static final String PREFS = "aion_prefs";
    public static final String KEY_FORMAT_24 = "format24";
    public static final String KEY_VIBRATION = "vibration";
    public static final String KEY_SNOOZE = "snooze_index";
    public static final String KEY_RINGTONE = "ringtone_index";
    public static final String KEY_NOTIF = "notif_index";
    public static final String KEY_THEME = "theme_mode";   // 0 système, 1 clair, 2 sombre

    private static final int[] SNOOZE_MINUTES = {5, 10, 15};

    private SharedPreferences prefs;

    /** Applique le thème choisi (clair / sombre / système). */
    public static void applyTheme(Context ctx) {
        int mode = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, 0);
        AppCompatDelegate.setDefaultNightMode(mode == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                : mode == 2 ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    /** Durée de report en minutes (lue dans les paramètres). */
    public static int snoozeMinutes(Context ctx) {
        int index = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SNOOZE, 1);
        return SNOOZE_MINUTES[Math.max(0, Math.min(index, SNOOZE_MINUTES.length - 1))];
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle(R.string.title_settings);
        toolbar.setNavigationOnClickListener(v -> finish());

        setupSpinner(R.id.spRingtone, R.array.ringtone_options, KEY_RINGTONE, 0);
        setupSpinner(R.id.spSnooze, R.array.snooze_options, KEY_SNOOZE, 1);
        setupSpinner(R.id.spNotifDefault, R.array.notif_options, KEY_NOTIF, 0);

        SwitchCompat swVibration = findViewById(R.id.swVibration);
        swVibration.setChecked(prefs.getBoolean(KEY_VIBRATION, true));
        swVibration.setOnCheckedChangeListener((b, checked) ->
                prefs.edit().putBoolean(KEY_VIBRATION, checked).apply());

        RadioGroup rgFormat = findViewById(R.id.rgFormat);
        rgFormat.check(prefs.getBoolean(KEY_FORMAT_24, true) ? R.id.rb24 : R.id.rb12);
        rgFormat.setOnCheckedChangeListener((group, checkedId) ->
                prefs.edit().putBoolean(KEY_FORMAT_24, checkedId == R.id.rb24).apply());

        RadioGroup rgTheme = findViewById(R.id.rgTheme);
        int theme = prefs.getInt(KEY_THEME, 0);
        rgTheme.check(theme == 1 ? R.id.rbThemeLight : theme == 2 ? R.id.rbThemeDark : R.id.rbThemeSystem);
        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int mode = checkedId == R.id.rbThemeLight ? 1 : checkedId == R.id.rbThemeDark ? 2 : 0;
            prefs.edit().putInt(KEY_THEME, mode).apply();
            applyTheme(this);   // l'écran se recrée automatiquement avec le nouveau thème
        });

        findViewById(R.id.btnPermissions).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.perm_title)
                        .setMessage(R.string.perm_message)
                        .setPositiveButton(R.string.btn_ok, null)
                        .show());

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void setupSpinner(int viewId, int arrayId, final String key, int defaultIndex) {
        Spinner spinner = findViewById(viewId);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, arrayId, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(prefs.getInt(key, defaultIndex));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                prefs.edit().putInt(key, position).apply();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }
}
