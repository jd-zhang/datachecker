package com.klustron.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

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

    public static List<String> getTableNames(Statement st) throws SQLException {
        ResultSet rs = st.executeQuery(
            "SELECT table_name FROM user_tables");
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString(1));
        }
        rs.close();
        return res;
    }
}
