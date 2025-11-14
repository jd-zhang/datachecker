package com.klustron.db;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.klustron.ConnectParam;

public class DatabaseUtil {

    public static class ResultSetWithTime {
        public ResultSet res;
        long millis;

        public ResultSetWithTime(ResultSet res, long millis) {
            super();
            this.res = res;
            this.millis = millis;
        }

        public ResultSet getResultSet() {
            return res;
        }

        public void setResultSet(ResultSet res) {
            this.res = res;
        }

        public long getMillis() {
            return millis;
        }

        public void setMillis(long millis) {
            this.millis = millis;
        }
    }

    public static int getRecordCount(Statement st, String table) throws SQLException {
        try {
            ResultSet rs = st.executeQuery(String.format("select count(*) from %s",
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

    public static int getRecourdCount(Statement st, String table, String dbtype) throws SQLException {
        int res = -1;
        if (dbtype.equals("mysql")) {
           res = MysqlHelper.getRecordCount(st, table);
        } else if(dbtype.equals("postgresql")) {
           res = PostgresqlHelper.getRecordCount(st, table);
        } else if (dbtype.equals("sqlserver")) {
           res = SqlServerHelper.getRecordCount(st, table);
        } else {
           res = getRecordCount(st, table);
        }
        return res;
    }

    public static int getRecordCountUsingSQL(Statement st, String sql) throws SQLException {
        try {
            ResultSet rs = st.executeQuery(sql);
            rs.next();
            int res = rs.getInt(1);
            rs.close();
            return res;
        } catch (Exception ex) {
            System.out.println(ex.toString());
        }
        return -1;
    }

    public static String[] getColumnNameArray(ResultSet rs) {
        try {
            ResultSetMetaData rsmeta = rs.getMetaData();
            int cnt = rsmeta.getColumnCount();
            String[] ret = new String[rsmeta.getColumnCount()];
            for (int i = 1; i <= cnt; i++) {
                ret[i-1] = rsmeta.getColumnName(i);
            }
            return ret;
        } catch (Exception ex) {
            return null;
        }
    }

    public static List<String> getColumnNameList(ResultSet rs) {
        String[] arr = getColumnNameArray(rs);
        if (arr == null) {
            return null;
        }
        return Arrays.asList(arr);
    }


    public static int[] getColumnTypeArray(ResultSet rs) {
        try {
            ResultSetMetaData rsmeta = rs.getMetaData();
            int cnt = rsmeta.getColumnCount();
            int[] ret = new int[rsmeta.getColumnCount()];
            for (int i = 1; i <= cnt; i++) {
                ret[i-1] = rsmeta.getColumnType(i);
            }
            return ret;
        } catch (Exception ex) {
            return null;
        }
    }

    public static Map<String, Integer> getColumnTypeNameMap(ResultSet rs) {
        String[] names = getColumnTypeNamesArray(rs);
        int[] types = getColumnTypeArray(rs);
        Map<String, Integer> typemap = new HashMap<>();
        for (int i = 0; i < names.length; i++) {
            typemap.put(names[i], types[i]);
        }
        return typemap;
    }

    public static Map<String, Integer> getColumnTypeMap(ResultSet rs) {
        String[] names = getColumnNameArray(rs);
        int[] types = getColumnTypeArray(rs);
        Map<String, Integer> typemap = new HashMap<>();
        for (int i = 0; i < names.length; i++) {
            typemap.put(names[i], types[i]);
        }
        return typemap;
    }

    public static List<Integer> getColumnTypeList(ResultSet rs) {
        int[] arr = getColumnTypeArray(rs);
        if (arr == null) {
            return null;
        }
        List<Integer> ret = new ArrayList<>();
        for (int i = 0; i < arr.length; i++) {
            ret.add(arr[i]);
        }
        return ret;
    }

    public static String[] getColumnTypeNamesArray(ResultSet rs) {
        try {
            ResultSetMetaData rsmeta = rs.getMetaData();
            int cnt = rsmeta.getColumnCount();
            String[] ret = new String[rsmeta.getColumnCount()];
            for (int i = 1; i <= cnt; i++) {
                ret[i-1] = rsmeta.getColumnTypeName(i);
            }
            return ret;
        } catch (Exception ex) {
            return null;
        }
    }

    public static String fixColumnList(List<String> columns, List<String> orderby) {
        Set<String> orderset = new HashSet<>();
        List<String> canonList = new ArrayList<>();
        for (String field: orderby) {
            orderset.add(field);
            canonList.add(field);
        }
        for (String field: columns) {
            if (orderset.contains(field)) {
                continue;
            }
            canonList.add(field);
        }
        return String.join(",", canonList);
    }

    public static ResultSet getResultSet(Statement st, String sql) {
        ResultSet rs = null;
        try {
            rs = st.executeQuery(sql);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return rs;
    }

    public static ResultSetWithTime getResultSetWithTime(Statement st, String sql) {
        ResultSet rs = null;
        try {
            long t1 = System.currentTimeMillis();
            rs = st.executeQuery(sql);
            rs.setFetchDirection(ResultSet.FETCH_FORWARD);
            rs.setFetchSize(10000);
            long t2 = System.currentTimeMillis();
            return new ResultSetWithTime(rs, t2-t1);
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

    public static ResultSet getResultSetStream(Statement st, String sql)
        throws SQLException {
        ResultSet rs = null;
        try {
            Connection conn = st.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql,
                                                         ResultSet.TYPE_FORWARD_ONLY,
                                                         ResultSet.CONCUR_READ_ONLY);
            ps.setFetchSize(Integer.MIN_VALUE);
            rs = ps.executeQuery();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return rs;
    }

    public static ResultSet getResultSetStream(Statement st, String sql, int fetchsize)
            throws SQLException {
            ResultSet rs = null;
            try {
                Connection conn = st.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql,
                                                             ResultSet.TYPE_FORWARD_ONLY,
                                                             ResultSet.CONCUR_READ_ONLY);
                ps.setFetchSize(fetchsize);
                rs = ps.executeQuery();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            return rs;
        }

    public static ResultSetWithTime getResultSetStreamWithTime(Statement st, String sql)
            throws SQLException {
            ResultSet rs = null;
            try {
                long t1 = System.currentTimeMillis();
                Connection conn = st.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql,
                                                             ResultSet.TYPE_FORWARD_ONLY,
                                                             ResultSet.CONCUR_READ_ONLY);
                rs = ps.executeQuery();
                long t2 = System.currentTimeMillis();
                return new ResultSetWithTime(rs, t2-t1);
            } catch (Exception ex) {
                ex.printStackTrace();
                return null;
            }
        }



    public static double reducePrecision(double v, DecimalFormat df) {
        String str1 = df.format(v);
        return Double.parseDouble(str1);
    }


    public static void closeResultSet(ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch(SQLException ex) {
                // No Op
            }
        }
    }

    public static void closeStatement(Statement st) {
        if (st != null) {
            try {
                st.close();
            } catch(SQLException ex) {
                // No Op
            }
        }
    }

    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch(SQLException ex) {
                // No Op
            }
        }
    }

    public static Statement getStatement(Connection conn) {
        try {
            return conn.createStatement();
        } catch (SQLException ex) {
            return null;
        }
    }

    public static Connection getConnection(ConnectParam cp, String dbtype) {
        Connection conn = null;
        String host = cp.getHost();
        int port = cp.getPort();
        String user = cp.getUser();
        String pass = cp.getPassword();
        String db = cp.getDb();
        if (dbtype.equals("mysql")) {
           conn = MysqlHelper.getMySQLConnection(host, port, user, pass, db);
        } else if(dbtype.equals("postgresql")) {
            conn = PostgresqlHelper.getConnection(host, port, user, pass, db);
        } else if (dbtype.equals("sqlserver")) {
            conn = SqlServerHelper.getConnection(host, port, user, pass, db);
        } else if (dbtype.equals("oracle")) {
            conn = OracleHelper.getConnection(host, port, user, pass, db);
        } else {
            throw new RuntimeException(String.format("database %s not supported yet"));
        }
        return conn;
    }

    public static List<String> getTableNamesList(Statement st, String dbtype) throws Exception {
        List<String> names = null;
        if (dbtype.equals("mysql")) {
           names = MysqlHelper.getTableNames(st);
        } else if(dbtype.equals("postgresql")) {
            names = PostgresqlHelper.getTableNames(st);
        } else if (dbtype.equals("sqlserver")) {
            names = SqlServerHelper.getTableNames(st);
        } else {
            throw new RuntimeException(String.format("database %s not supported yet"));
        }
        return names;
    }

    public static Map<String, Integer> getColumTypeNameMap(String dbtype, Statement st, String table) throws Exception {
        String sql = String.format("select * from %s where 1=0", table);
        if (dbtype.equals("mysql")) {
            sql = String.format("select * from `%s` where 1=0", table);
        } else if(dbtype.equals("postgresql")) {
            sql = String.format("select * from \"%s\" where 1=0", table);
        } else if (dbtype.equals("sqlserver")) {
            sql = String.format("select * from \"%s\" where 1=0", table);
        } else {
            sql = String.format("select * from %s where 1=0", table);
        }
        ResultSet rs = st.executeQuery(sql);
        Map<String, Integer> tmap = DatabaseUtil.getColumnTypeNameMap(rs);
        rs.close();
        return tmap;
    }

    public static Map<String, String> getColumnTypeMap(String dbtype, Statement st, String table) throws Exception {
        String sql = String.format("select * from %s where 1=0", table);
        if (dbtype.equals("mysql")) {
            sql = String.format("select * from `%s` where 1=0", table);
        } else if(dbtype.equals("postgresql")) {
            sql = String.format("select * from \"%s\" where 1=0", table);
        } else if (dbtype.equals("sqlserver")) {
            sql = String.format("select * from \"%s\" where 1=0", table);
        } else {
            sql = String.format("select * from %s where 1=0", table);
        }
        ResultSet rs = st.executeQuery(sql);
        String[] namesArr = getColumnNameArray(rs);
        String[] typesArr = getColumnTypeNamesArray(rs);
        rs.close();
        Map<String, String> tmap = new HashMap<>();
        for (int i = 0; i < namesArr.length; i++) {
            tmap.put(namesArr[i], typesArr[i]);
        }
        return tmap;
    }


    public static List<String> getPrimaryKeys(Statement st,
        String catalog, String schema, String table) {
        List<String> pkeys = new ArrayList<>();
        try {
            DatabaseMetaData dbmeta = st.getConnection().getMetaData();
            ResultSet rs = dbmeta.getPrimaryKeys(catalog, schema, table);

            while (rs.next()) {
                pkeys.add(rs.getString(4));
            }
            rs.close();
        } catch (Exception ex) {

        }
        return pkeys;
    }

    public static List<String> getUniqueKeys(Statement st,
        String catalog, String schema, String table) {
        List<String> ukeys = new ArrayList<>();
        try {
            DatabaseMetaData dbmeta = st.getConnection().getMetaData();
            ResultSet rs = dbmeta.getIndexInfo(catalog, schema, table, true,
                                               true);
            while (rs.next()) {
                ukeys.add(rs.getString(9));
            }
            rs.close();
        } catch (SQLException ex) {

        }
        return ukeys;
    }

}
