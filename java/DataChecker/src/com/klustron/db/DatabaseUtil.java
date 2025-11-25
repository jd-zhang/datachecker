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

    public static String getQuotedTableName(String dbtype, String tb) {
        String quote_tb = tb;
        if (dbtype.startsWith("mysql")) {
            quote_tb = String.format("`%s`", tb);
        } else if(dbtype.startsWith("postgresql") ||
                dbtype.startsWith("sqlserver") ||
                dbtype.startsWith("oracle")) {
            quote_tb = String.format("\"%s\"", tb);
        }
        return quote_tb;
    }

    public static String genFetchAllSql(String dbtype, String table_name, String cols, String orderby) {
        if (orderby == null) {
            orderby = cols;
        }
        String sql = String.format("select %s from %s order by %s",
                                   cols, getQuotedTableName(dbtype, table_name), orderby);
        return sql;
    }

    public static String genFetchAllSql(String dbtype, String table_name,
        List<String> fields, List<String> pkeys, List<String> ukeys) {
        String fstr = String.join(",", fields);
        String orderby = fstr;
        if (pkeys.size() > 0) {
            orderby = String.join(",", pkeys);
            fstr = fixColumnList(fields, pkeys);
        } else if (ukeys.size() > 0) {
            orderby = String.join(",", ukeys);
            fstr = fixColumnList(fields, ukeys);
        }
        return genFetchAllSql(dbtype, table_name, fstr, orderby);
    }

    public static ResultSet getResultSet(Statement st, String dbtype, String table_name, String cols,
                                         String orderby) throws SQLException {
        String sql = genFetchAllSql(dbtype, table_name, cols, orderby);
        st.setFetchSize(20000);
        ResultSet rs = st.executeQuery(sql);
        return rs;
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
            //System.out.printf("fail to get record count for table %s : %s\n", table, ex.toString());
            ex.printStackTrace();
        }
        return -1;
    }

    public static int getRecordCount(Statement st, String table, String dbtype) throws SQLException {
        return getRecordCount(st, getQuotedTableName(dbtype, table));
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

    public static String[] getColumnTypeNameArray(ResultSet rs) {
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

    public static List<String> getColumnTypeNameList(ResultSet rs) {
        String[] arr = getColumnTypeNameArray(rs);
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


    public static Map<String, String> getColumnTypeNameMap(ResultSet rs) {
        String[] names = getColumnNameArray(rs);
        String[] types = getColumnTypeNameArray(rs);
        Map<String, String> typemap = new HashMap<>();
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

    /*
     * Return the map from type_name to type(int)
     */
    public static Map<String, Integer> getTypeNameMap(ResultSet rs) {
        String[] names = getColumnTypeNameArray(rs);
        int[] types = getColumnTypeArray(rs);
        Map<String, Integer> typemap = new HashMap<>();
        for (int i = 0; i < names.length; i++) {
            typemap.put(names[i], types[i]);
        }
        return typemap;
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
        if (df == null) {
            return v;
        }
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
        if (dbtype.startsWith("mysql")) {
           conn = MysqlHelper.getMySQLConnection(host, port, user, pass, db);
        } else if(dbtype.startsWith("postgres")) {
            conn = PostgresqlHelper.getConnection(host, port, user, pass, db);
        } else if (dbtype.startsWith("sqlserver")) {
            conn = SqlServerHelper.getConnection(host, port, user, pass, db);
        } else if (dbtype.startsWith("oracle")) {
            conn = OracleHelper.getConnection(host, port, user, pass, db);
        } else {
            throw new RuntimeException(String.format("database %s not supported yet"));
        }
        return conn;
    }

    public static List<String> getTableNamesList(Statement st, String dbtype) throws Exception {
        List<String> names = null;
        if (dbtype.startsWith("mysql")) {
           names = MysqlHelper.getTableNames(st);
        } else if(dbtype.startsWith("postgresql")) {
            names = PostgresqlHelper.getTableNames(st);
        } else if (dbtype.startsWith("sqlserver")) {
            names = SqlServerHelper.getTableNames(st);
        } else if (dbtype.startsWith("oracle")) {
            names = OracleHelper.getTableNames(st);
        } else {
            throw new RuntimeException(String.format("database %s not supported yet"));
        }
        return names;
    }

    public static ResultSet getEmptyRSFromTable(String dbtype, Statement st, String table) throws Exception {
        String quote_tb = getQuotedTableName(dbtype, table);
        String sql = String.format("select * from %s where 1=0", quote_tb);
        ResultSet rs = st.executeQuery(sql);
        return rs;
    }



    public static List<String> getColumnNameList(Statement st, String table, String dbtype) throws Exception {
        ResultSet rs = getEmptyRSFromTable(dbtype, st, table);
        List<String> columns = getColumnNameList(rs);
        rs.close();
        return columns;
    }

    public static Map<String, Integer> getTypeNameMap(String dbtype, Statement st, String table) throws Exception {
        ResultSet rs = getEmptyRSFromTable(dbtype, st, table);
        Map<String, Integer> tmap = getTypeNameMap(rs);
        rs.close();
        return tmap;
    }

    public static Map<String, String> getColumnTypeNameMap(String dbtype, Statement st, String table) throws Exception {
        ResultSet rs = getEmptyRSFromTable(dbtype, st, table);
        Map<String, String> tmap = getColumnTypeNameMap(rs);
        rs.close();
        return tmap;
    }

    public static Map<String, Integer> getColumnTypeMap(String dbtype, Statement st, String table) throws Exception {
        ResultSet rs = getEmptyRSFromTable(dbtype, st, table);
        Map<String, Integer> tmap = getColumnTypeMap(rs);
        rs.close();
        return tmap;
    }

    /*
     * For Oracle: catalog is usually null, schema is usually user_name(uppercase)
     * For Mysql: catalog=dbname, schema=null (schema=dbname也可以？一般传null)
     * For PostgreSQL:catalog=null,  schema即为schema, public或其他
     * For SQLServer: catalog=dbname, schema为arch名称，比如dbo
     */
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
            ex.printStackTrace();
        }
        return pkeys;
    }

    public static List<String> getPrimaryKeys(Statement st, Map<String, String> pmap, String table) {
        String catalog = pmap.getOrDefault("catalog", null);
        String schema = pmap.getOrDefault("schema", null);
        return getPrimaryKeys(st, catalog, schema, table);
    }

    /*
    * For Oracle: catalog is usually null, schema is usually user_name(uppercase)
    * For Mysql: catalog=dbname, schema=null (schema=dbname也可以？一般传null)
    * For PostgreSQL:catalog=null,  schema即为schema, public或其他
    * For SQLServer: catalog=dbname, schema为arch名称，比如dbo
    */
    public static List<String> getUniqueKeys(Statement st,
        String catalog, String schema, String table) {
        List<String> ukeys = new ArrayList<>();
        try {
            DatabaseMetaData dbmeta = st.getConnection().getMetaData();
            ResultSet rs = dbmeta.getIndexInfo(catalog, schema, table, true,
                                               true);
            while (rs.next()) {
                String colname = rs.getString(9);
                if (colname == null || colname.equals("null")) {
                    continue;
                }
                ukeys.add(rs.getString(9));
            }
            rs.close();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return ukeys;
    }

    public static List<String> getUniqueKeys(Statement st, Map<String, String> pmap, String table) {
        String catalog = pmap.getOrDefault("catalog", null);
        String schema = pmap.getOrDefault("schema", null);
        return getUniqueKeys(st, catalog, schema, table);
    }

    public static void dumpTableToTable(Statement srcSt,
                                        String srcType,
                                        String srcTb0,
                                        List<String> srcCols,
                                        Statement dstSt,
                                        String dstType,
                                        String dstTb0,
                                        List<String> dstCols)
    throws SQLException {
        String srcTb = getQuotedTableName(srcType, srcTb0);
        String dstTb = getQuotedTableName(dstType, dstTb0);
        String srcColStr = String.join(",", srcCols);
        String dstColStr = String.join(",", dstCols);
        String srcSql = String.format("select %s from %s", srcColStr, srcTb);
        String[] arr = new String[dstCols.size()];
        Arrays.fill(arr, "?");
        String repStr = String.join(",", arr);
        String dstSql = String.format("insert into %s(%s) values(%s)",
                                      dstTb, dstColStr, repStr);
        Connection dstCon = dstSt.getConnection();
        PreparedStatement ps = dstCon.prepareStatement(dstSql);
        ResultSet rs = srcSt.executeQuery(srcSql);
        int[] types = DatabaseUtil.getColumnTypeArray(rs);
        while (rs.next()) {
            SqlResultDumper.dumpResultToPreparedStatement(rs, ps, types);
            ps.execute();
        }
        rs.close();
        ps.close();
    }


}
