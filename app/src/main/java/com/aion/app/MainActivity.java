package com.aion.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import java.util.Calendar;

/*
 * Projet : Aion
 * Fichier : MainActivity.java
 * Description : Home screen: alarm list, options menu, popup menu, delete confirmation
 * Responsable(s) :
 * - Lamfannan Salma
 */
public class MainActivity extends AppCompatActivity {
    private AlarmAdapter adapter;
    private TextView tvSummary;

    // ========== NAVIGATION : result of the edit screen ==========
    private final ActivityResultLauncher<Intent> editLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() != RESULT_OK) return;
                refresh();
                long next = result.getData() == null ? -1
                        : result.getData().getLongExtra(AlarmEditActivity.EXTRA_NEXT, -1);
                if (next > 0) {
                    String duration = AlarmUtils.formatDuration(this, next - System.currentTimeMillis());
                    Toast.makeText(this, getString(R.string.alarm_in, duration), Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
                }
            });

    // ========== ANDROID API : notification permission (Android 13+) ==========
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) Toast.makeText(this, R.string.notif_permission_denied, Toast.LENGTH_LONG).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsActivity.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        tvSummary = findViewById(R.id.tvSummary);

        // ========== INTERFACE GRAPHIQUE : alarm list ==========
        ListView list = findViewById(R.id.listAlarms);
        list.setEmptyView(findViewById(R.id.tvEmpty));

        adapter = new AlarmAdapter(this, new java.util.ArrayList<>(), new AlarmAdapter.Listener() {
            @Override
            public void onEdit(Alarm alarm) {
                openEdit(alarm.id);
            }

            @Override
            public void onDelete(Alarm alarm) {
                confirmDelete(alarm);
            }

            @Override
            public void onToggle(Alarm alarm) {
                updateSummary();
            }
        });
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            Alarm alarm = adapter.getItem(position);
            if (alarm != null) openEdit(alarm.id);
        });

        findViewById(R.id.fabAdd).setOnClickListener(v -> openCreate());

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    // ========== DATABASE : load alarms (background thread) ==========
    private void refresh() {
        AlarmRepository.get(this).getAll(alarms -> {
            adapter.refresh(alarms);
            updateSummary();
        });
    }

    private void updateSummary() {
        int active = 0;
        for (int i = 0; i < adapter.getCount(); i++) {
            Alarm a = adapter.getItem(i);
            if (a != null && a.enabled) active++;
        }
        tvSummary.setText(getString(R.string.summary_active, active));
    }

    // ========== NAVIGATION (Intent) ==========
    private void openCreate() {
        Intent i = new Intent(this, AlarmEditActivity.class);
        i.putExtra(AlarmEditActivity.EXTRA_MODE, AlarmEditActivity.MODE_CREATE);
        editLauncher.launch(i);
    }

    private void openEdit(int alarmId) {
        Intent i = new Intent(this, AlarmEditActivity.class);
        i.putExtra(AlarmEditActivity.EXTRA_MODE, AlarmEditActivity.MODE_EDIT);
        i.putExtra(AlarmEditActivity.EXTRA_ALARM_ID, alarmId);
        editLauncher.launch(i);
    }

    // ========== DIALOGS : delete confirmation (AlertDialog) ==========
    private void confirmDelete(Alarm alarm) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(R.string.dialog_delete_message)
                .setPositiveButton(R.string.btn_delete, (dialog, which) ->
                        AlarmRepository.get(this).delete(alarm, this::refresh))
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    // ========== ANDROID API : test ring (service + ring screen) ==========
    private void testRinging() {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);
        String label = getString(R.string.ring_test_label);
        ContextCompat.startForegroundService(this,
                AlarmRingService.ringIntent(this, 0, label, hour, minute));
        startActivity(AlarmRingActivity.intent(this, 0, label, hour, minute));
    }

    // ========== MENUS : options menu ==========
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_calendar) {
            startActivity(new Intent(this, CalendarActivity.class));
            return true;
        } else if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_test_ring) {
            testRinging();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
