package com.klustron.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class PostgresqlHelper {
    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (Exception ex) {
        }
    }

    public static Connection getConnection(String host,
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

    public static List<String> getTableNames(Statement st) throws SQLException {
        ResultSet rs = st.executeQuery("select tablename from pg_tables where schemaname='public'");
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString(1));
        }
        rs.close();
        return res;
    }

    public static ResultSet getResultSetStream(Statement st, String table_name, String cols,
                                               String orderby) throws SQLException {
        if (orderby == null) {
            orderby = cols;
        }
        String sql = String.format("select %s from \"%s\" order by %s",
                                   cols, table_name, orderby);
        Connection conn = st.getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, ResultSet.TYPE_FORWARD_ONLY,
                                                     ResultSet.CONCUR_READ_ONLY);
        ps.setFetchSize(300);
        ResultSet rs = ps.executeQuery();
        return rs;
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
