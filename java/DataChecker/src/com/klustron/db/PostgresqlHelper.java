package com.klustron.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

public class PostgresqlHelper {
    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (Exception ex) {
        }
    }

    public static Connection getPostgresConnection(String host,
                                                int port,
                                                String user,
                                                String password,
                                                String dbname) {
        String proto = "postgresql";
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", password);
        String url = "jdbc:" + proto+"://" + host + ":" + port + "/" + dbname;
        try {
            return DriverManager.getConnection(url, props);
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
     }
}
