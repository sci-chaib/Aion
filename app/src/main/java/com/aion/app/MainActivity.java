package com.aion.app;

import android.content.Intent;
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

import java.util.ArrayList;

/*
 * Projet : Aion
 * Fichier : MainActivity.java
 * Description : Écran d'accueil - liste des alarmes (ListView + adapter), menu d'options,
 *               PopupMenu, confirmation de suppression (AlertDialog)
 * Responsable(s) :
 * - Mainida Yassmine
 */
public class MainActivity extends AppCompatActivity {

    private AlarmAdapter adapter;
    private TextView tvSummary;

    private final ActivityResultLauncher<Intent> editLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    refresh();
                    Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsActivity.applyTheme(this);   // thème clair / sombre enregistré
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        tvSummary = findViewById(R.id.tvSummary);
        ListView list = findViewById(R.id.listAlarms);
        list.setEmptyView(findViewById(R.id.tvEmpty));

        adapter = new AlarmAdapter(this, FakeData.getAll(), new AlarmAdapter.Listener() {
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
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();   // reflète aussi un changement de format 12h/24h dans les paramètres
    }

    private void refresh() {
        adapter.refresh(FakeData.getAll());
        updateSummary();
    }

    private void updateSummary() {
        int active = 0;
        for (Alarm a : FakeData.getAll()) {
            if (a.enabled) active++;
        }
        tvSummary.setText(getString(R.string.summary_active, active));
    }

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

    private void confirmDelete(Alarm alarm) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(R.string.dialog_delete_message)
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    FakeData.delete(alarm.id);
                    refresh();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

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
            ArrayList<Alarm> all = FakeData.getAll();
            Intent i = new Intent(this, AlarmRingActivity.class);
            i.putExtra(AlarmRingActivity.EXTRA_ALARM_ID, all.isEmpty() ? 0 : all.get(0).id);
            startActivity(i);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
