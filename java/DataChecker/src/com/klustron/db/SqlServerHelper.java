package com.klustron.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SqlServerHelper {

    static {
        try {
        Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (Exception ex) {
            // nothing to do
        }
    }

    public static Connection getConnection(String host, int port, String user,
                                           String pass,String db) throws Exception {
           String url = String.format("jdbc:sqlserver://%s:%d;databaseName=%s;user=%s;password=%s;encrypt=false",
                                      host, port, db, user, pass);
           Connection conn = DriverManager.getConnection(url);
           return conn;
       }

    public static List<String> getTableNames(Statement st) throws SQLException {
        ResultSet rs = st.executeQuery(
            "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE = 'BASE TABLE' AND TABLE_SCHEMA = 'dbo'");
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString(1));
        }
        rs.close();
        return res;
    }

    public static int getRecordCount(Statement st, String table) throws SQLException {
        try {
            ResultSet rs = st.executeQuery(String.format("select count(*) from \"%s\"",
                                                         table));
            rs.next();
            int res = rs.getInt(1);
            rs.close();
            return res;
        } catch (Exception ex) {
            System.out.printf("fail to get record count for table %s : %s\n", table, ex.toString());
        }
        return -1;
    }

}
