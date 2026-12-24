package com.aion.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/*
 * Projet : Aion
 * Fichier : AlarmRepository.java
 * Description : Asynchronous access to the database (background thread) and alarm rescheduling
 * Responsable(s) :
 * - Mainida Yassmine
 */
public class AlarmRepository {
    public interface Callback<T> {
        void onResult(T result);
    }

    // ========== ASYNCHRONOUS PROCESSING : background thread, results posted to the main thread ==========
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static AlarmRepository instance;

    private final Context appContext;
    private final AlarmDao dao;

    private AlarmRepository(Context context) {
        appContext = context.getApplicationContext();
        dao = AppDatabase.getInstance(appContext).alarmDao();
    }

    public static synchronized AlarmRepository get(Context context) {
        if (instance == null) instance = new AlarmRepository(context);
        return instance;
    }

    // ========== DATABASE : CRUD (runs on the background thread) ==========
    public void getAll(Callback<List<Alarm>> callback) {
        IO.execute(() -> {
            List<Alarm> result = dao.getAll();
            MAIN.post(() -> callback.onResult(result));
        });
    }

    public void getById(int id, Callback<Alarm> callback) {
        IO.execute(() -> {
            Alarm result = dao.getById(id);
            MAIN.post(() -> callback.onResult(result));
        });
    }

    public void save(Alarm alarm, Callback<Integer> callback) {
        IO.execute(() -> {
            if (alarm.id == 0) {
                alarm.id = (int) dao.insert(alarm);
            } else {
                dao.update(alarm);
            }
            AlarmScheduler.scheduleNext(appContext, alarm);
            if (callback != null) MAIN.post(() -> callback.onResult(alarm.id));
        });
    }

    public void delete(Alarm alarm, Runnable done) {
        IO.execute(() -> {
            AlarmScheduler.cancel(appContext, alarm.id);
            dao.delete(alarm);
            if (done != null) MAIN.post(done);
        });
    }

    public void setEnabled(Alarm alarm, boolean enabled, Runnable done) {
        IO.execute(() -> {
            alarm.enabled = enabled;
            dao.update(alarm);
            if (enabled) {
                AlarmScheduler.scheduleNext(appContext, alarm);
            } else {
                AlarmScheduler.cancel(appContext, alarm.id);
            }
            if (done != null) MAIN.post(done);
        });
    }
}
