package com.klustron.db;

import java.sql.Connection;
import java.sql.DriverManager;

public class OracleHelper {

    static {
        try {
        Class.forName("oracle.jdbc.OracleDriver");
        } catch (Exception ex) {
            // nothing to do
        }
    }

    public static Connection getConnection(String host, int port,
                                                 String user, String pass,
                                                 String db) {
        String url = String.format("jdbc:oracle:thin:@//%s:%d/%s?useUnicode=true&characterEncoding=UTF-8&oracle.jdbc.defaultNChar=true", host, port, db);
        try {
            Connection conn = DriverManager.getConnection(url, user, pass);
            return conn;
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }
}
