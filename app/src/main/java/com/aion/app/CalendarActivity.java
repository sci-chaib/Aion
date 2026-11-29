package com.aion.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.GridView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/*
 * Projet : Aion
 * Fichier : CalendarActivity.java
 * Description : Vue calendrier mensuel (style Google Agenda) : jours avec alarmes signalés,
 *               liste des alarmes du jour sélectionné, ajout d'une alarme pour ce jour
 * Responsable(s) :
 * - Mainida Yassmine
 */
public class CalendarActivity extends AppCompatActivity {

    private final Calendar month = Calendar.getInstance();   // toujours le 1er du mois affiché
    private long selectedDay;
    private DayAdapter dayAdapter;
    private AlarmAdapter alarmAdapter;
    private TextView tvMonth;
    private TextView tvSelectedDay;

    private final ActivityResultLauncher<Intent> editLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) refreshAll();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle(R.string.title_calendar);
        toolbar.setNavigationOnClickListener(v -> finish());

        month.set(Calendar.DAY_OF_MONTH, 1);
        selectedDay = FakeData.dayStart(System.currentTimeMillis());

        tvMonth = findViewById(R.id.tvMonth);
        tvSelectedDay = findViewById(R.id.tvSelectedDay);

        GridView grid = findViewById(R.id.gridDays);
        dayAdapter = new DayAdapter(buildDays());
        grid.setAdapter(dayAdapter);
        grid.setOnItemClickListener((parent, view, position, id) -> {
            Long day = dayAdapter.getItem(position);
            if (day == null || day == 0L) return;
            selectedDay = day;
            dayAdapter.notifyDataSetChanged();
            refreshDayList();
        });

        ListView listDay = findViewById(R.id.listDay);
        listDay.setEmptyView(findViewById(R.id.tvEmptyDay));
        alarmAdapter = new AlarmAdapter(this, FakeData.getForDay(selectedDay), new AlarmAdapter.Listener() {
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
                dayAdapter.notifyDataSetChanged();   // met à jour les points
            }
        });
        listDay.setAdapter(alarmAdapter);
        listDay.setOnItemClickListener((parent, view, position, id) -> {
            Alarm alarm = alarmAdapter.getItem(position);
            if (alarm != null) openEdit(alarm.id);
        });

        findViewById(R.id.btnPrev).setOnClickListener(v -> changeMonth(-1));
        findViewById(R.id.btnNext).setOnClickListener(v -> changeMonth(1));
        findViewById(R.id.btnAddForDay).setOnClickListener(v -> {
            Intent i = new Intent(this, AlarmEditActivity.class);
            i.putExtra(AlarmEditActivity.EXTRA_MODE, AlarmEditActivity.MODE_CREATE);
            i.putExtra(AlarmEditActivity.EXTRA_DATE, selectedDay);
            editLauncher.launch(i);
        });

        showMonth();
        refreshDayList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAll();
    }

    private void changeMonth(int delta) {
        month.add(Calendar.MONTH, delta);
        selectedDay = FakeData.dayStart(month.getTimeInMillis());
        showMonth();
        refreshDayList();
    }

    private void showMonth() {
        tvMonth.setText(capitalize(FakeData.formatDate(month.getTimeInMillis(), "MMMM yyyy")));
        dayAdapter.clear();
        dayAdapter.addAll(buildDays());
        dayAdapter.notifyDataSetChanged();
    }

    private void refreshDayList() {
        tvSelectedDay.setText(capitalize(FakeData.formatDate(selectedDay, "EEEE d MMMM")));
        alarmAdapter.refresh(FakeData.getForDay(selectedDay));
    }

    private void refreshAll() {
        dayAdapter.notifyDataSetChanged();
        refreshDayList();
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
                    refreshAll();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    /** Cases du mois : 0 = case vide avant le 1er (semaine commençant le lundi). */
    private List<Long> buildDays() {
        List<Long> days = new ArrayList<>();
        Calendar c = (Calendar) month.clone();
        c.set(Calendar.DAY_OF_MONTH, 1);
        int offset = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        for (int i = 0; i < offset; i++) days.add(0L);
        int total = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int d = 1; d <= total; d++) {
            c.set(Calendar.DAY_OF_MONTH, d);
            days.add(FakeData.dayStart(c.getTimeInMillis()));
        }
        return days;
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Adapter d'une case de jour : numéro + point si une alarme existe. */
    private class DayAdapter extends ArrayAdapter<Long> {

        DayAdapter(List<Long> days) {
            super(CalendarActivity.this, 0, days);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = getLayoutInflater().inflate(R.layout.item_day, parent, false);
            }
            TextView tv = convertView.findViewById(R.id.tvDay);
            View dot = convertView.findViewById(R.id.dot);
            Long item = getItem(position);
            long day = item == null ? 0L : item;

            if (day == 0L) {
                tv.setText("");
                tv.setBackground(null);
                dot.setVisibility(View.INVISIBLE);
                return convertView;
            }

            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(day);
            tv.setText(String.valueOf(c.get(Calendar.DAY_OF_MONTH)));

            boolean selected = day == selectedDay;
            boolean today = day == FakeData.dayStart(System.currentTimeMillis());
            if (selected) {
                tv.setBackgroundResource(R.drawable.bg_day_selected);
                tv.setTextColor(ContextCompat.getColor(getContext(), R.color.white));
            } else {
                tv.setBackground(null);
                tv.setTextColor(ContextCompat.getColor(getContext(),
                        today ? R.color.primary : R.color.text_primary));
            }
            tv.setTypeface(null, (selected || today) ? Typeface.BOLD : Typeface.NORMAL);
            dot.setVisibility(FakeData.hasAlarmOn(day) ? View.VISIBLE : View.INVISIBLE);
            return convertView;
        }
    }
}
