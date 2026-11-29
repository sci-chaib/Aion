package com.aion.app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;

import java.util.ArrayList;
import java.util.List;

/*
 * Projet : Aion
 * Fichier : AlarmAdapter.java
 * Description : ArrayAdapter qui affiche une alarme dans la liste (heure, libellé, dates,
 *               prochaine sonnerie, interrupteur, PopupMenu Modifier/Supprimer)
 * Responsable(s) :
 * - Mainida Yassmine
 */
public class AlarmAdapter extends ArrayAdapter<Alarm> {

    public interface Listener {
        void onEdit(Alarm alarm);
        void onDelete(Alarm alarm);
        void onToggle(Alarm alarm);
    }

    private final Listener listener;

    public AlarmAdapter(Context context, List<Alarm> alarms, Listener listener) {
        super(context, 0, new ArrayList<>(alarms));
        this.listener = listener;
    }

    /** Remplace les données et actualise l'affichage. */
    public void refresh(List<Alarm> alarms) {
        clear();
        addAll(alarms);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_alarm, parent, false);
        }
        final Alarm alarm = getItem(position);
        if (alarm == null) return convertView;

        TextView tvTime = convertView.findViewById(R.id.tvTime);
        TextView tvLabel = convertView.findViewById(R.id.tvLabel);
        TextView tvDates = convertView.findViewById(R.id.tvDates);
        TextView tvNext = convertView.findViewById(R.id.tvNext);
        SwitchCompat sw = convertView.findViewById(R.id.switchEnabled);
        ImageButton btnMore = convertView.findViewById(R.id.btnMore);

        tvTime.setText(FakeData.formatTime(getContext(), alarm.hour, alarm.minute));
        tvLabel.setText(alarm.label);
        tvDates.setText(buildInfo(alarm));
        tvNext.setText(FakeData.nextRingText(getContext(), alarm));
        convertView.setAlpha(alarm.enabled ? 1f : 0.55f);

        // on retire l'écouteur avant setChecked (les vues sont recyclées)
        sw.setOnCheckedChangeListener(null);
        sw.setChecked(alarm.enabled);
        sw.setOnCheckedChangeListener((button, checked) -> {
            alarm.enabled = checked;
            notifyDataSetChanged();
            listener.onToggle(alarm);
        });

        btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(getContext(), v);
            popup.getMenuInflater().inflate(R.menu.menu_alarm_item, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_edit) {
                    listener.onEdit(alarm);
                } else if (item.getItemId() == R.id.action_delete) {
                    listener.onDelete(alarm);
                }
                return true;
            });
            popup.show();
        });
        return convertView;
    }

    private String buildInfo(Alarm a) {
        Context c = getContext();
        String[] repeats = c.getResources().getStringArray(R.array.repeat_options);
        String repeat = a.repeatType == 1
                ? c.getString(R.string.repeat_n_days, a.repeatInterval)
                : repeats[a.repeatType];
        String type;
        if (a.alertType == Alarm.ALERT_NOTIF) type = c.getString(R.string.alert_notif);
        else if (a.alertType == Alarm.ALERT_BOTH) type = c.getString(R.string.alert_both);
        else type = c.getString(R.string.alert_ring);
        return FakeData.datesSummary(a) + " · " + repeat + " · " + type;
    }
}
