package com.aion.app;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/*
 * Projet : Aion
 * Fichier : AlarmDao.java
 * Description : Room DAO: SQL queries on the alarms table
 * Responsable(s) :
 * - Mainida Yassmine
 */
@Dao
public interface AlarmDao {
    // ========== DATABASE : CRUD QUERIES (Room) ==========
    @Query("SELECT * FROM alarms ORDER BY hour, minute")
    List<Alarm> getAll();

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    Alarm getById(int id);

    @Insert
    long insert(Alarm alarm);

    @Update
    void update(Alarm alarm);

    @Delete
    void delete(Alarm alarm);
}
