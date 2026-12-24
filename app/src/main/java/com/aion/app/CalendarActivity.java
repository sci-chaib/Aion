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
 * Description : Monthly calendar view with the alarms of the selected day
 * Responsable(s) :
 * - Lamfannan Salma
 */
public class CalendarActivity extends AppCompatActivity {
    private final Calendar month = Calendar.getInstance();
    private long selectedDay;
    private List<Alarm> all = new ArrayList<>();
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
        selectedDay = AlarmUtils.dayStart(System.currentTimeMillis());

        tvMonth = findViewById(R.id.tvMonth);
        tvSelectedDay = findViewById(R.id.tvSelectedDay);

        // ========== INTERFACE GRAPHIQUE : month grid (GridView) ==========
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

        // ========== INTERFACE GRAPHIQUE : alarms of the selected day (ListView) ==========
        ListView listDay = findViewById(R.id.listDay);
        listDay.setEmptyView(findViewById(R.id.tvEmptyDay));
        alarmAdapter = new AlarmAdapter(this, new ArrayList<>(), new AlarmAdapter.Listener() {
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
                dayAdapter.notifyDataSetChanged();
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

    // ========== MONTH NAVIGATION ==========
    private void changeMonth(int delta) {
        month.add(Calendar.MONTH, delta);
        selectedDay = AlarmUtils.dayStart(month.getTimeInMillis());
        showMonth();
        refreshDayList();
    }

    private void showMonth() {
        tvMonth.setText(capitalize(AlarmUtils.formatDate(month.getTimeInMillis(), "MMMM yyyy")));
        dayAdapter.clear();
        dayAdapter.addAll(buildDays());
        dayAdapter.notifyDataSetChanged();
    }

    private void refreshDayList() {
        tvSelectedDay.setText(capitalize(AlarmUtils.formatDate(selectedDay, "EEEE d MMMM")));
        alarmAdapter.refresh(AlarmUtils.getForDay(all, selectedDay));
    }

    // ========== DATABASE : load alarms (background thread) ==========
    private void refreshAll() {
        AlarmRepository.get(this).getAll(alarms -> {
            all = alarms;
            dayAdapter.notifyDataSetChanged();
            refreshDayList();
        });
    }

    // ========== NAVIGATION (Intent) AND DIALOGS ==========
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
                .setPositiveButton(R.string.btn_delete, (dialog, which) ->
                        AlarmRepository.get(this).delete(alarm, this::refreshAll))
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    // ========== CALENDAR GRID LOGIC ==========
    private List<Long> buildDays() {
        List<Long> days = new ArrayList<>();
        Calendar c = (Calendar) month.clone();
        c.set(Calendar.DAY_OF_MONTH, 1);

        // Week starts on Monday; 0 = empty cell before the 1st
        int offset = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        for (int i = 0; i < offset; i++) days.add(0L);
        int total = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int d = 1; d <= total; d++) {
            c.set(Calendar.DAY_OF_MONTH, d);
            days.add(AlarmUtils.dayStart(c.getTimeInMillis()));
        }
        return days;
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ========== ADAPTER : one day cell ==========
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
            boolean today = day == AlarmUtils.dayStart(System.currentTimeMillis());
            if (selected) {
                tv.setBackgroundResource(R.drawable.bg_day_selected);
                tv.setTextColor(ContextCompat.getColor(getContext(), R.color.white));
            } else {
                tv.setBackground(null);
                tv.setTextColor(ContextCompat.getColor(getContext(),
                        today ? R.color.primary : R.color.text_primary));
            }
            tv.setTypeface(null, (selected || today) ? Typeface.BOLD : Typeface.NORMAL);
            dot.setVisibility(AlarmUtils.hasAlarmOn(all, day) ? View.VISIBLE : View.INVISIBLE);
            return convertView;
        }
    }
}
