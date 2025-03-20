package com.klustron.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import com.taosdata.jdbc.TSDBDriver;

public class TDEngineHelperV2 {
    static {
        try {
            Class.forName("com.taosdata.jdbc.TSDBDriver");
        } catch (Exception ex) {
        }
    }

    public static Connection getTDEngineConnection(String host,
                                                int port,
                                                String user,
                                                String password,
                                                String dbname) {
             String proto = "TAOS";
             Properties props = new Properties();
             props.setProperty("user", user);
             props.setProperty("password", password);
             props.setProperty(TSDBDriver.PROPERTY_KEY_CHARSET, "UTF-8");
             props.setProperty(TSDBDriver.PROPERTY_KEY_LOCALE, "en_US.UTF-8");
             props.setProperty(TSDBDriver.PROPERTY_KEY_TIME_ZONE, "UTC-8");
             String url = "jdbc:" + proto+"://" + host + ":" + port + "/" + dbname;
             try {
                 return DriverManager.getConnection(url, props);
             } catch (Exception ex) {
                 ex.printStackTrace();
                 return null;
             }
         }

    public static List<String> getSTableNames(Connection conn) throws SQLException {
        Statement st = conn.createStatement();
        String sql = "show stables";
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString(1));
        }
        rs.close();
        st.close();
        return res;
    }

    public static Map<String, String> getColumnTypeMap(Connection conn, String tbname) throws SQLException {
        Statement st = conn.createStatement();
        String sql = String.format("describe %s", tbname);
        ResultSet rs = st.executeQuery(sql);
        Map<String, String> res = new HashMap<>();
        while (rs.next()) {
            res.put(rs.getString(1), rs.getString(2));
        }
        rs.close();
        st.close();
        return res;
    }


    public static List<String> getColumnNames(Connection conn, String tbname) throws SQLException {
        Statement st = conn.createStatement();
        String sql = String.format("describe %s", tbname);
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString(1));
        }
        rs.close();
        st.close();
        return res;
    }

    public static List<String> getTagColumnNames(Connection conn, String tbname) throws SQLException {
        Statement st = conn.createStatement();
        String sql = String.format("describe %s", tbname);
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            String note = rs.getString(4);
            if (note != null && note.equalsIgnoreCase("TAG")) {
                res.add(rs.getString(1));
            }
        }
        rs.close();
        st.close();
        return res;
    }

    public static List<String> getSubTableNamesUsingPrefix(Connection conn, String prefix) throws SQLException {
        Statement st = conn.createStatement();
        String sql = String.format("show tables like '%s%%'", prefix);
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
             res.add(rs.getString(1));
        }
        rs.close();
        st.close();
        return res;
    }


}
