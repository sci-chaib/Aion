package com.aion.app;

import androidx.room.TypeConverter;

import java.util.ArrayList;

/*
 * Projet : Aion
 * Fichier : Converters.java
 * Description : Room type converter: list of dates <-> text
 * Responsable(s) :
 * - Mainida Yassmine
 */
public class Converters {
    // ========== DATABASE : TYPE CONVERSION (Room) ==========
    @TypeConverter
    public static String fromDates(ArrayList<Long> dates) {
        if (dates == null || dates.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < dates.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(dates.get(i));
        }
        return sb.toString();
    }

    @TypeConverter
    public static ArrayList<Long> toDates(String value) {
        ArrayList<Long> list = new ArrayList<>();
        if (value == null || value.isEmpty()) return list;
        for (String part : value.split(",")) {
            try {
                list.add(Long.parseLong(part.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return list;
    }
}
