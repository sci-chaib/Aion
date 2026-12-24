package com.aion.app;

import android.app.AlarmManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.IntentCompat;

/*
 * Projet : Aion
 * Fichier : SettingsActivity.java
 * Description : Settings: ringtone, snooze, vibration, time format, theme, permissions
 * Responsable(s) :
 * - Khatib Salma
 */
public class SettingsActivity extends AppCompatActivity {
    // ========== PREFERENCES (SharedPreferences keys) ==========
    public static final String PREFS = "aion_prefs";
    public static final String KEY_FORMAT_24 = "format24";
    public static final String KEY_VIBRATION = "vibration";
    public static final String KEY_SNOOZE = "snooze_index";
    public static final String KEY_RINGTONE_URI = "ringtone_uri";
    public static final String KEY_RINGTONE_NAME = "ringtone_name";
    public static final String KEY_NOTIF = "notif_index";
    public static final String KEY_THEME = "theme_mode";

    private static final int[] SNOOZE_MINUTES = {5, 10, 15};

    private SharedPreferences prefs;
    private TextView tvRingtone;

    // ========== ANDROID API : ringtone pickers (system list / audio file) ==========
    private final ActivityResultLauncher<Intent> systemPicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                Uri uri = IntentCompat.getParcelableExtra(result.getData(),
                        RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri.class);
                if (uri == null) return;
                Ringtone r = RingtoneManager.getRingtone(this, uri);
                String name = r == null ? getString(R.string.ringtone_system_default) : r.getTitle(this);
                saveRingtone(uri.toString(), name);
            });

    private final ActivityResultLauncher<String[]> filePicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try {
                    // Keeps access to the chosen file after a restart
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException ignored) {
                }
                saveRingtone(uri.toString(), queryFileName(uri));
            });

    // ========== THEME AND SHARED HELPERS ==========
    public static void applyTheme(Context ctx) {
        int mode = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, 0);
        AppCompatDelegate.setDefaultNightMode(mode == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                : mode == 2 ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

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

        tvRingtone = findViewById(R.id.tvRingtone);
        showRingtoneName();
        tvRingtone.setOnClickListener(v -> chooseRingtoneSource());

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
            applyTheme(this);
        });

        findViewById(R.id.btnPermissions).setOnClickListener(v -> showPermissions());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    // ========== INTERFACE GRAPHIQUE : spinners ==========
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

    // ========== RINGTONE ==========
    private void showRingtoneName() {
        String name = prefs.getString(KEY_RINGTONE_NAME, "");
        tvRingtone.setText(name.isEmpty() ? getString(R.string.ringtone_system_default) : name);
    }

    private void saveRingtone(String uri, String name) {
        prefs.edit().putString(KEY_RINGTONE_URI, uri).putString(KEY_RINGTONE_NAME, name).apply();
        showRingtoneName();
    }

    private void chooseRingtoneSource() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.set_ringtone)
                .setItems(R.array.ringtone_sources, (dialog, which) -> {
                    if (which == 0) {
                        saveRingtone("", "");
                    } else if (which == 1) {
                        Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
                        i.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM);
                        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, false);
                        i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
                        String current = prefs.getString(KEY_RINGTONE_URI, "");
                        if (!current.isEmpty()) {
                            i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(current));
                        }
                        systemPicker.launch(i);
                    } else {
                        filePicker.launch(new String[]{"audio/*"});
                    }
                })
                .show();
    }

    private String queryFileName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int index = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return c.getString(index);
            }
        } catch (Exception ignored) {
        }
        return getString(R.string.ringtone_custom_file);
    }

    // ========== PERMISSIONS (status + shortcuts to system settings) ==========
    private boolean canScheduleExact() {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        return am.canScheduleExactAlarms();
    }

    private boolean ignoresBatteryOptimization() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private String status(boolean ok) {
        return getString(ok ? R.string.perm_allowed : R.string.perm_denied);
    }

    private void showPermissions() {
        String message = getString(R.string.perm_line_notif, status(NotificationManagerCompat.from(this).areNotificationsEnabled()))
                + "\n" + getString(R.string.perm_line_exact, status(canScheduleExact()))
                + "\n" + getString(R.string.perm_line_battery, status(ignoresBatteryOptimization()))
                + "\n\n" + getString(R.string.perm_hint);

        new AlertDialog.Builder(this)
                .setTitle(R.string.perm_title)
                .setMessage(message)
                .setPositiveButton(R.string.perm_btn_notif, (d, w) -> {
                    Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    openSettings(i);
                })
                .setNeutralButton(R.string.perm_btn_exact, (d, w) -> {
                    Intent i = Build.VERSION.SDK_INT >= 31
                            ? new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName()))
                            : appDetails();
                    openSettings(i);
                })
                .setNegativeButton(R.string.perm_btn_battery, (d, w) ->
                        openSettings(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)))
                .show();
    }

    private Intent appDetails() {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()));
    }

    private void openSettings(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            startActivity(appDetails());
        }
    }
}
