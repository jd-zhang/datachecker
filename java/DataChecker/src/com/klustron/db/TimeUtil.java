package com.klustron.db;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TimeUtil {
    private static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static String getCurrentTimeString() {
        LocalDateTime now = LocalDateTime.now();
        String retstr = now.format(formatter);
        return retstr;
    };

}
