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
                                                 String db) throws Exception {
        String url = String.format("jdbc:oracle:thin:@//%s:%d/%s", host, port, db);
        Connection conn = DriverManager.getConnection(url, user, pass);
        return conn;
    }
}
