package com.klustron.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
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
                                           String pass,String db) {
           String url = String.format("jdbc:sqlserver://%s:%d;databaseName=%s;user=%s;password=%s;encrypt=false",
                                      host, port, db, user, pass);
           try {
               Connection conn = DriverManager.getConnection(url);
               return conn;
           } catch (Exception ex) {
               ex.printStackTrace();
               return null;
           }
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

    public static List<String> getPrimaryKeys(Statement st, String owner, String table) throws Exception {
        String sql = String.format("exec sp_pkeys @table_name='%s', @table_owner='%s'", table, owner);
        ResultSet rs = st.executeQuery(sql);
        List<String> pkeys = new ArrayList<>();
        while (rs.next()) {
            pkeys.add(rs.getString(4));
        }
        rs.close();
        return pkeys;
    }

    public static List<String> getUniqueKeys(Statement st, String owner, String table) throws Exception {
        String sqlfmt = "SELECT "
                + "    i.name AS unique_name, "
                + "    STRING_AGG(c.name, ', ') WITHIN GROUP (ORDER BY ic.key_ordinal) AS columns "
                + "FROM sys.tables t "
                + "JOIN sys.schemas s ON t.schema_id = s.schema_id "
                + "JOIN sys.indexes i ON t.object_id = i.object_id "
                + "JOIN sys.index_columns ic ON i.object_id = ic.object_id AND i.index_id = ic.index_id "
                + "JOIN sys.columns c ON ic.object_id = c.object_id AND ic.column_id = c.column_id "
                + "WHERE "
                + "    t.name = '%s' "
                + "    AND s.name = '%s' "
                + "    AND i.is_unique = 1 "
                + "    AND i.is_primary_key = 0  "
                + "    AND ic.is_included_column = 0 "
                + "GROUP BY i.name";
        List<String> ukeys = new ArrayList<>();
        String sql = String.format(sqlfmt, table, owner);
        ResultSet rs = st.executeQuery(sql);
        if (rs.next()) {
            String flist = rs.getString(2);
            String[] farr = flist.split(",");
            for(String f: farr) {
                ukeys.add(f);
            }
        }
        rs.close();
        return ukeys;
    }

}
