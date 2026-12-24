package com.aion.app;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.NumberPicker;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;

/*
 * Projet : Aion
 * Fichier : AlarmEditActivity.java
 * Description : Create / edit an alarm: time wheels, dates, label, repeat rule, alert type
 * Responsable(s) :
 * - Mainida Yassmine
 */
public class AlarmEditActivity extends AppCompatActivity {
    // ========== NAVIGATION : Intent extras ==========
    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_ALARM_ID = "alarmId";
    public static final String EXTRA_DATE = "date";
    public static final String EXTRA_NEXT = "nextTrigger";
    public static final String MODE_CREATE = "create";
    public static final String MODE_EDIT = "edit";

    private Alarm alarm;
    private NumberPicker npAmPm;
    private NumberPicker npHour;
    private NumberPicker npMinute;
    private boolean is24;
    private TextView tvEndDate;
    private TextView btnSave;
    private EditText etLabel;
    private EditText etInterval;
    private ChipGroup chipDates;
    private Spinner spRepeat;
    private Spinner spNotif;
    private RadioGroup rgType;
    private View layoutInterval;
    private View layoutEnd;
    private View layoutNotif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_edit);

        // ========== NAVIGATION : data received by Intent ==========
        String mode = getIntent().getStringExtra(EXTRA_MODE);
        boolean editing = MODE_EDIT.equals(mode);
        int alarmId = getIntent().getIntExtra(EXTRA_ALARM_ID, 0);
        alarm = newAlarmDefaults(getIntent().getLongExtra(EXTRA_DATE, 0L));

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle(editing ? R.string.title_edit : R.string.title_create);
        toolbar.setNavigationOnClickListener(v -> cancel());

        npAmPm = findViewById(R.id.npAmPm);
        npHour = findViewById(R.id.npHour);
        npMinute = findViewById(R.id.npMinute);
        is24 = AlarmUtils.is24h(this);
        tvEndDate = findViewById(R.id.tvEndDate);
        btnSave = findViewById(R.id.btnSave);
        etLabel = findViewById(R.id.etLabel);
        etInterval = findViewById(R.id.etInterval);
        chipDates = findViewById(R.id.chipDates);
        spRepeat = findViewById(R.id.spRepeat);
        spNotif = findViewById(R.id.spNotif);
        rgType = findViewById(R.id.rgType);
        layoutInterval = findViewById(R.id.layoutInterval);
        layoutEnd = findViewById(R.id.layoutEnd);
        layoutNotif = findViewById(R.id.layoutNotif);

        setupSpinners();
        setupPickers();
        bindValues();
        setupListeners();

        // ========== DATABASE : load the alarm to edit (background thread) ==========
        if (editing && alarmId != 0) {
            AlarmRepository.get(this).getById(alarmId, loaded -> {
                if (loaded != null) {
                    alarm = loaded.copy();
                    bindValues();
                }
            });
        }
    }

    // ========== DEFAULT VALUES ==========
    private Alarm newAlarmDefaults(long date) {
        Alarm a = new Alarm();
        if (date > 0) {
            a.dates.add(AlarmUtils.dayStart(date));
        } else {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.HOUR_OF_DAY, 1);
            a.hour = c.get(Calendar.HOUR_OF_DAY);
            a.minute = c.get(Calendar.MINUTE);
            a.dates.add(AlarmUtils.dayStart(c.getTimeInMillis()));
        }
        a.notifOffset = getSharedPreferences(SettingsActivity.PREFS, Context.MODE_PRIVATE)
                .getInt(SettingsActivity.KEY_NOTIF, 0);
        return a;
    }

    // ========== INTERFACE GRAPHIQUE : spinners and listeners ==========
    private void setupSpinners() {
        ArrayAdapter<CharSequence> repeatAdapter = ArrayAdapter.createFromResource(
                this, R.array.repeat_options, android.R.layout.simple_spinner_item);
        repeatAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spRepeat.setAdapter(repeatAdapter);

        ArrayAdapter<CharSequence> notifAdapter = ArrayAdapter.createFromResource(
                this, R.array.notif_options, android.R.layout.simple_spinner_item);
        notifAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spNotif.setAdapter(notifAdapter);
    }

    private void bindValues() {
        etLabel.setText(alarm.label);
        etInterval.setText(String.valueOf(alarm.repeatInterval));
        spRepeat.setSelection(alarm.repeatType);
        spNotif.setSelection(alarm.notifOffset);
        if (alarm.alertType == Alarm.ALERT_NOTIF) rgType.check(R.id.rbNotif);
        else if (alarm.alertType == Alarm.ALERT_BOTH) rgType.check(R.id.rbBoth);
        else rgType.check(R.id.rbRing);
        updateTime();
        renderDates();
        updateEndDate();
        updateVisibility();
    }

    private void setupListeners() {
        // Clock-dial alternative (TimePickerDialog) under the wheels
        findViewById(R.id.btnClockView).setOnClickListener(v -> new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    alarm.hour = hourOfDay;
                    alarm.minute = minute;
                    updateTime();
                }, alarm.hour, alarm.minute, is24).show());

        findViewById(R.id.btnAddDate).setOnClickListener(v -> pickDate(0L, date -> {
            if (!alarm.dates.contains(date)) alarm.dates.add(date);
            renderDates();
        }));

        spRepeat.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                alarm.repeatType = position;
                updateVisibility();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        findViewById(R.id.btnEndDate).setOnClickListener(v -> pickDate(alarm.endDate, date -> {
            alarm.endDate = date;
            updateEndDate();
        }));
        findViewById(R.id.btnClearEnd).setOnClickListener(v -> {
            alarm.endDate = 0L;
            updateEndDate();
        });

        rgType.setOnCheckedChangeListener((group, checkedId) -> updateVisibility());

        findViewById(R.id.btnCancel).setOnClickListener(v -> cancel());
        btnSave.setOnClickListener(v -> save());
    }

    // ========== TIME WHEEL PICKER (NumberPicker) ==========
    private void updateTime() {
        if (is24) {
            npHour.setValue(alarm.hour);
        } else {
            npHour.setValue(alarm.hour % 12 == 0 ? 12 : alarm.hour % 12);
            npAmPm.setValue(alarm.hour < 12 ? 0 : 1);
        }
        npMinute.setValue(alarm.minute);
    }

    private void setupPickers() {
        NumberPicker.Formatter twoDigits = v -> String.format(Locale.ENGLISH, "%02d", v);

        if (is24) {
            npAmPm.setVisibility(View.GONE);
            npHour.setMinValue(0);
            npHour.setMaxValue(23);
        } else {
            npHour.setMinValue(1);
            npHour.setMaxValue(12);
            npAmPm.setMinValue(0);
            npAmPm.setMaxValue(1);
            npAmPm.setDisplayedValues(new String[]{"AM", "PM"});
            npAmPm.setWrapSelectorWheel(false);
        }
        npHour.setFormatter(twoDigits);
        npHour.setWrapSelectorWheel(true);
        npMinute.setMinValue(0);
        npMinute.setMaxValue(59);
        npMinute.setFormatter(twoDigits);
        npMinute.setWrapSelectorWheel(true);

        NumberPicker.OnValueChangeListener listener = (picker, oldVal, newVal) -> readPickers();
        for (NumberPicker p : new NumberPicker[]{npAmPm, npHour, npMinute}) {
            p.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
            p.setOnValueChangedListener(listener);

            // Makes the formatter apply from the first display, not only after a scroll
            View child = p.getChildAt(0);
            if (child instanceof EditText) ((EditText) child).setFilters(new InputFilter[0]);
            if (Build.VERSION.SDK_INT >= 29) {
                p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 30,
                        getResources().getDisplayMetrics()));
                p.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            }
        }
    }

    private void readPickers() {
        if (is24) {
            alarm.hour = npHour.getValue();
        } else {
            boolean pm = npAmPm.getValue() == 1;
            alarm.hour = npHour.getValue() % 12 + (pm ? 12 : 0);
        }
        alarm.minute = npMinute.getValue();
    }

    // ========== DISPLAY ==========
    private void renderDates() {
        chipDates.removeAllViews();
        ArrayList<Long> sorted = new ArrayList<>(alarm.dates);
        Collections.sort(sorted);
        for (final long date : sorted) {
            Chip chip = new Chip(this);
            chip.setText(AlarmUtils.formatDate(date, "EEE d MMM yyyy"));
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                alarm.dates.remove(Long.valueOf(date));
                renderDates();
            });
            chipDates.addView(chip);
        }
    }

    private void updateEndDate() {
        if (alarm.endDate == 0L) {
            tvEndDate.setText(R.string.no_end_date);
        } else {
            tvEndDate.setText(getString(R.string.until_date,
                    AlarmUtils.formatDate(alarm.endDate, "d MMM yyyy")));
        }
    }

    private void updateVisibility() {
        layoutInterval.setVisibility(alarm.repeatType == 1 ? View.VISIBLE : View.GONE);
        layoutEnd.setVisibility(alarm.repeatType == 0 ? View.GONE : View.VISIBLE);
        layoutNotif.setVisibility(rgType.getCheckedRadioButtonId() == R.id.rbRing
                ? View.GONE : View.VISIBLE);
    }

    // ========== DIALOGS : DatePickerDialog ==========
    private interface DateCallback {
        void onDate(long dayStart);
    }

    private void pickDate(long initial, DateCallback callback) {
        Calendar c = Calendar.getInstance();
        if (initial > 0) c.setTimeInMillis(initial);
        new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            callback.onDate(AlarmUtils.dayStart(picked.getTimeInMillis()));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    // ========== ACTIONS : validation, then DATABASE save ==========
    private void cancel() {
        setResult(RESULT_CANCELED);
        finish();
    }

    private void save() {
        String label = etLabel.getText().toString().trim();
        if (label.isEmpty()) {
            etLabel.setError(getString(R.string.err_label));
            etLabel.requestFocus();
            return;
        }
        if (alarm.dates.isEmpty()) {
            Toast.makeText(this, R.string.err_dates, Toast.LENGTH_SHORT).show();
            return;
        }
        if (alarm.repeatType == 1) {
            int n;
            try {
                n = Integer.parseInt(etInterval.getText().toString().trim());
            } catch (NumberFormatException e) {
                n = 0;
            }
            if (n < 1) {
                etInterval.setError(getString(R.string.err_interval));
                etInterval.requestFocus();
                return;
            }
            alarm.repeatInterval = n;
        }
        if (alarm.repeatType != 0 && alarm.endDate > 0
                && alarm.endDate < Collections.min(alarm.dates)) {
            Toast.makeText(this, R.string.err_end, Toast.LENGTH_SHORT).show();
            return;
        }

        alarm.label = label;
        alarm.notifOffset = spNotif.getSelectedItemPosition();
        int checked = rgType.getCheckedRadioButtonId();
        if (checked == R.id.rbNotif) alarm.alertType = Alarm.ALERT_NOTIF;
        else if (checked == R.id.rbBoth) alarm.alertType = Alarm.ALERT_BOTH;
        else alarm.alertType = Alarm.ALERT_RING;
        alarm.enabled = true;

        // The alarm must ring in the future
        final long next = AlarmUtils.nextOccurrence(alarm, System.currentTimeMillis());
        if (next < 0) {
            Toast.makeText(this, R.string.err_past, Toast.LENGTH_LONG).show();
            return;
        }

        // ========== DATABASE : save (background thread), then close the screen ==========
        btnSave.setEnabled(false);
        AlarmRepository.get(this).save(alarm, id -> {
            Intent data = new Intent();
            data.putExtra(EXTRA_ALARM_ID, id);
            data.putExtra(EXTRA_NEXT, next);
            setResult(RESULT_OK, data);
            finish();
        });
    }
}
