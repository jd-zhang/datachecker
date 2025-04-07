package com.klustron.db;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public class MysqlHelper {
    public static String[][] supportCharsets = {
            {"ascii","US-ASCII"},
            {"big5","Big5"},
            {"gbk","GBK"},
            {"sjis","SJIS"},
            {"cp932","Cp932"},
            {"gb2312"," EUC_CN"},
            {"ujis","EUC_JP"},
            {"euckr","EUC_KR"},
            {"latin1","Cp1252"},
            {"latin2","ISO8859_2"},
            {"greek","ISO8859_7"},
            {"hebrew","ISO8859_8"},
            {"cp866","Cp866"},
            {"tis620","TIS620"},
            {"cp1250","Cp1250"},
            {"cp1251","Cp1251"},
            {"cp1257","Cp1257"},
            {"macroman","MacRoman"},
            {"macce","MacCentralEurope"},
            {"utf8mb4","UTF-8"},
            {"ucs2","UnicodeBig"}
    };
    public static Map<String, Charset> charsetMap = new HashMap<>();
    static {
        try {
            Class.forName("org.myql.jdbc.Driver");
        } catch (Exception ex) {
        }
    }
    static {
        for (int i = 0; i < supportCharsets.length; i++) {
            String[] pair = supportCharsets[i];
            try {
                Charset cset = Charset.forName(pair[1]);
                charsetMap.put(pair[0], cset);
            } catch(Exception ex) {
                 // No operations currently.
            }
        }
    }

    public static Connection getMySQLConnection(String host,
                                                int port,
                                                String user,
                                                String password,
                                                String dbname) {
             String proto = "mysql";
             Properties props = new Properties();
             props.setProperty("user", user);
             props.setProperty("password", password);
             props.setProperty("jdbcCompliantTruncation", "false");
             // temporary solution, to avoid timezone issue in old versions, like 5.7.
             props.setProperty("serverTimezone", "Asia/Shanghai");
             String url = "jdbc:" + proto+"://" + host + ":" + port + "/" + dbname;
             try {
                 return DriverManager.getConnection(url, props);
             } catch (Exception ex) {
                 ex.printStackTrace();
                 return null;
             }
         }


        public static List<String> getPrimaryKeyList(Statement st, String table) throws SQLException {
            ResultSet rs = st.executeQuery(String.format("show keys from %s where key_name='PRIMARY'", table));
            List<String> res = new ArrayList<>();
            while (rs.next()) {
               res.add(rs.getString("Column_name"));
            }
            rs.close();
            return res;
        }

        public static List<String> getUniqueKeyList(Statement st, String table) throws SQLException {
            ResultSet rs = st.executeQuery(String.format("show keys from %s where non_unique=0", table));
            List<String> res = new ArrayList<>();
            while (rs.next()) {
               res.add(rs.getString("Column_name"));
            }
            rs.close();
            return res;
        }

        public static List<String> getColumnNames(Statement st, String table) throws SQLException {
            ResultSet rs = st.executeQuery(String.format("select * from %s limit 1", table));
            List<String> res = DatabaseUtil.getColumnNameList(rs);
            rs.close();
            return res;
        }

        public static List<String> getTableNames(Statement st) throws SQLException {
            ResultSet rs = st.executeQuery("show tables");
            List<String> res = new ArrayList<>();
            while (rs.next()) {
                res.add(rs.getString(1));
            }
            rs.close();
            return res;
        }

        public static void dumpTableToFile(Statement st, String table_name, String cols,
                                           String orderby, long count, long limit, String outfile,
                                           boolean withcol) throws IOException, SQLException {
            if (orderby == null) {
                orderby = cols;
            }
            PrintStream ps = new PrintStream(new FileOutputStream(new File(outfile)));
            long curoff = 0;
            while (curoff < count) {
                String sql = String.format("select %s from %s order by %s limit %d offset %d",
                                           cols, table_name, orderby, limit, curoff);
                ResultSet rs = st.executeQuery(sql);
                curoff += limit;
                SqlResultDumper.DumpResultToStream(rs, ps, withcol);
                rs.close();
            }
            ps.close();
        }

        public static void dumpTableToFileStream(Statement st, String table_name, String cols,
                                           String orderby, String outfile,
                                           boolean withcol) throws IOException, SQLException {
            if (orderby == null) {
                orderby = cols;
            }
            PrintStream fps = new PrintStream(new FileOutputStream(new File(outfile)));
            String sql = String.format("select %s from %s order by %s",
                                       cols, table_name, orderby);
            Connection conn = st.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql,
                                                         ResultSet.TYPE_FORWARD_ONLY,
                                                         ResultSet.CONCUR_READ_ONLY);
            ps.setFetchSize(Integer.MIN_VALUE);
            ResultSet rs = ps.executeQuery();
            SqlResultDumper.DumpResultToStream(rs, fps, withcol);
            rs.close();
            ps.close();
            fps.close();
        }

        public static ResultSet getResultSet(Statement st, String table_name, String cols,
                                           String orderby, long limit, long offset) throws SQLException {
            if (orderby == null) {
                orderby = cols;
            }
            String sql = String.format("select %s from %s order by %s limit %d offset %d",
                                       cols, table_name, orderby, limit, offset);
            ResultSet rs = st.executeQuery(sql);
            return rs;
        }

        public static ResultSet getResultSet(Statement st, String table_name, String cols,
                                                   String orderby) throws SQLException {
                    if (orderby == null) {
                        orderby = cols;
                    }
                    String sql = String.format("select %s from %s order by %s",
                                               cols, table_name, orderby);
                    st.setFetchSize(20000);
                    ResultSet rs = st.executeQuery(sql);
                    return rs;
                }

        public static ResultSet getResultSetStream(Statement st, String table_name, String cols,
                                             String orderby) throws SQLException {
              if (orderby == null) {
                  orderby = cols;
              }
              String sql = String.format("select %s from %s order by %s",
                                         cols, table_name, orderby);
              Connection conn = st.getConnection();
              PreparedStatement ps = conn.prepareStatement(sql, ResultSet.TYPE_FORWARD_ONLY,
                                                           ResultSet.CONCUR_READ_ONLY);
              ps.setFetchSize(Integer.MIN_VALUE);
              ResultSet rs = ps.executeQuery();
              return rs;
          }


        public static Map<String, String> getDefaultCollation(Statement st) throws SQLException {
            String sql = "show charset";
            ResultSet rs = st.executeQuery(sql);
            Map<String, String> resmap = new HashMap<>();
            while (rs.next()) {
                String name1 = rs.getString(1);
                String name2 = rs.getString(3);
                resmap.put(name1, name2);
            }
            rs.close();
            return resmap;
        }

        public static Map<String, String> getColumnCollation(Statement st,
              String dbname, String table_name) throws SQLException {
            String sql = String.format("select COLUMN_NAME, CHARACTER_SET_NAME, COLLATION_NAME, "
                    + "COLUMN_TYPE from information_schema.columns where table_name='%s' and table_schema='%s'",
                      table_name, dbname);
            Map<String, String> resmap = new HashMap<>();
            ResultSet rs = st.executeQuery(sql);
            while (rs.next()) {
                String name1 = rs.getString(1);
                String name2 = rs.getString(3);
                if (rs.wasNull()) {
                    continue;
                }
                resmap.put(name1, name2);
            }
            rs.close();
            return resmap;
        }
}
