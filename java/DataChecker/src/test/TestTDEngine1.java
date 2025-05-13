package test;

import java.io.File;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import com.klustron.TDEngineV2CheckParam;
import com.klustron.db.DatabaseUtil;
import com.klustron.db.MysqlHelper;
import com.klustron.db.TDEngineHelperV2;
import com.klustron.db.TDEngineHelperV2.LimitArg;
import com.taosdata.jdbc.TSDBDriver;

public class TestTDEngine1 {

    public static void test1() throws Exception {
        Class.forName("com.taosdata.jdbc.TSDBDriver");

        Properties connProps = new Properties();
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_CHARSET, "UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_LOCALE, "en_US.UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_TIME_ZONE, "UTC-8");

        String jdbcUrl = "jdbc:TAOS://klustron-test4:6030/test?user=root&password=taosdata";
        Connection conn = DriverManager.getConnection(jdbcUrl, connProps);
        Statement st = conn.createStatement();
        // ResultSet rs = st.executeQuery("select count(*) as cnt from meters");
        // rs.next();
        // int cnt = rs.getInt(1);
        // System.out.printf("record count of super table meters:%d\n", cnt);
        ResultSet rs = st.executeQuery("select * from meters");
        ResultSetMetaData rsmeta = rs.getMetaData();
        int cnt = rs.getMetaData().getColumnCount();
        for (int i = 1; i <= cnt; i++) {
            System.out.printf("column:%d type:%s\n", i, rsmeta.getColumnTypeName(i));
        }
        rs.close();
        st.close();
        conn.close();

    }

    public static void test2() throws Exception {
        Class.forName("com.taosdata.jdbc.TSDBDriver");

        Properties connProps = new Properties();
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_CHARSET, "UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_LOCALE, "en_US.UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_TIME_ZONE, "UTC-8");

        String jdbcUrl = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
        Connection conn = DriverManager.getConnection(jdbcUrl, connProps);
        Statement st = conn.createStatement();
        List<String> stables = TDEngineHelperV2.getSTableNames(st);
        System.out.printf("stables:%s\n", stables.toString());
        st.close();
        conn.close();

    }

    public static void test3() throws Exception {
        Class.forName("com.taosdata.jdbc.TSDBDriver");

        Properties connProps = new Properties();
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_CHARSET, "UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_LOCALE, "en_US.UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_TIME_ZONE, "UTC-8");

        String jdbcUrl = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
        Connection conn = DriverManager.getConnection(jdbcUrl, connProps);
        Statement st = conn.createStatement();
        List<String> stables = TDEngineHelperV2.getSTableNames(st);
        for (String tb: stables) {
            System.out.printf("columnMap of %s\n", tb);
            Map<String, String> colmap = TDEngineHelperV2.getColumnTypeMap(st, tb);
            for (Map.Entry<String, String> entry: colmap.entrySet()) {
                System.out.printf("%s : %s\n", entry.getKey(), entry.getValue());
            }
        }
        st.close();
        conn.close();
    }

    public static void test4() throws Exception {
        Class.forName("com.taosdata.jdbc.TSDBDriver");

        Properties connProps = new Properties();
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_CHARSET, "UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_LOCALE, "en_US.UTF-8");
        connProps.setProperty(TSDBDriver.PROPERTY_KEY_TIME_ZONE, "UTC-8");

        String jdbcUrl = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
        Connection conn = DriverManager.getConnection(jdbcUrl, connProps);
        Statement st = conn.createStatement();
        List<String> stables = TDEngineHelperV2.getSTableNames(st);
        for (String tb: stables) {
            List<String> cols = TDEngineHelperV2.getColumnNamesList(st, tb);
            Map<String, String> colmap = TDEngineHelperV2.getColumnTypeMap(st, tb);
            int i = 0;
            System.out.printf("table name:%s\n", tb);
            System.out.printf("colum list:%s\n", String.join(",", cols));
            for (String col: cols) {
                System.out.printf("column %d : %s -> %s\n", i, col, colmap.get(col));
                i++;
            }
        }
        st.close();
        conn.close();
    }

    public static void test5() throws Exception {
        Class.forName("com.taosdata.jdbc.TSDBDriver");

        Properties connProps1 = new Properties();
        connProps1.setProperty(TSDBDriver.PROPERTY_KEY_CHARSET, "UTF-8");
        connProps1.setProperty(TSDBDriver.PROPERTY_KEY_LOCALE, "en_US.UTF-8");
        connProps1.setProperty(TSDBDriver.PROPERTY_KEY_TIME_ZONE, "UTC-8");
        String jdbcUrl1 = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
        Connection conn1 = DriverManager.getConnection(jdbcUrl1, connProps1);
        Statement st = conn1.createStatement();
        String tbname = "meter_tj";
        String sttime = "2022-01-01 00:00:00.000";
        String ettime = "2022-01-31 23:59:59.999";
        List<String> colnames1 = TDEngineHelperV2.getColumnNamesList(st, tbname);
        String fcol = colnames1.get(0);
        String sqlstr = String.format("select %s from %s where %s >= '%s' and %s <= '%s' order by %s",
                                      String.join(",", colnames1), tbname,
                                      fcol, sttime, fcol, ettime, fcol);
        String jdbcurl2 = "jdbc:mysql://192.168.0.21:47002/device_shenzhen?user=abc&password=abc";
        Connection conn2 = DriverManager.getConnection(jdbcurl2);
        st.close();

        Statement st1 = conn1.createStatement();
        ResultSet rs1 = st1.executeQuery(sqlstr);

        Statement st2 = conn2.createStatement();
        ResultSet rs2 = st2.executeQuery(sqlstr);

        long t1 = System.currentTimeMillis();
        int limit = 100;
        TDEngineV2CheckParam param = new TDEngineV2CheckParam();
        int diff = TDEngineHelperV2.compare_TDEngine_Klustron(rs1,
                  tbname, "src", rs2, tbname, "dest", param, new LimitArg(1), new LimitArg(limit));
        if (diff == 0) {
            System.out.printf("Records are same\n");
        } else if (diff >= limit) {
            System.out.printf("Diff records found, only show %d diffs\n", limit);
        }
        long t2 = System.currentTimeMillis();
        System.out.printf("time: %d milliseconds\n", (t2-t1));

        rs1.close();
        st1.close();
        rs2.close();
        st2.close();
        conn1.close();
        conn2.close();
    }

    public static void test6() throws Exception {
         // String jdbcUrl1 = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
        String host="klustron-test9";
        int port = 6030;
        String user="root";
        String password="taosdata";
        String dbname = "device_shenzhen";
        Connection conn1 = TDEngineHelperV2.getTDEngineConnection(host, port, user, password, dbname);
        String tbname = "meter_tj";
        String sttime = "2022-01-01 00:00:00.000";
        String ettime = "2022-01-31 23:59:59.999";
        Statement st = conn1.createStatement();
        List<String> colnames1 = TDEngineHelperV2.getColumnNamesList(st, tbname);
        String fcol = colnames1.get(0);
        String sqlstr = String.format("select %s from %s where %s >= '%s' and %s <= '%s' order by %s",
                                      String.join(",", colnames1), tbname,
                                      fcol, sttime, fcol, ettime, fcol);
        String jdbcurl2 = "jdbc:mysql://192.168.0.21:47002/device_shenzhen?user=abc&password=abc";
        Connection conn2 = DriverManager.getConnection(jdbcurl2);
        st.close();

        Statement st1 = conn1.createStatement();
        ResultSet rs1 = st1.executeQuery(sqlstr);

        Statement st2 = conn2.createStatement();
        ResultSet rs2 = st2.executeQuery(sqlstr);

        long t1 = System.currentTimeMillis();
        // This test should be changed.
        com.klustron.db.CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1,
                                              null, "src", rs2, null, "dest", null, new LimitArg(1));
        System.out.println(res.getInfo());
        long t2 = System.currentTimeMillis();
        System.out.printf("time: %d milliseconds\n", (t2-t1));

        rs1.close();
        st1.close();
        rs2.close();
        st2.close();
        conn1.close();
        conn2.close();
    }

    public static void test7() throws Exception {
        // String jdbcUrl1 = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
       String host="kunlun-test10";
       int port = 6030;
       String user="root";
       String password="taosdata";
       String dbname = "log";
       Connection conn1 = TDEngineHelperV2.getTDEngineConnection(host, port, user, password, dbname);
       String sqlstr = "describe dn";
       Statement st1 = conn1.createStatement();
       ResultSet rs1 = st1.executeQuery(sqlstr);
       ResultSetMetaData rsmeta = rs1.getMetaData();
       int cnt = rsmeta.getColumnCount();
       for (int i = 1; i <= cnt; i++) {
           System.out.printf("column name:%s, column type name:%s\n", rsmeta.getColumnName(i),
                             rsmeta.getColumnTypeName(i));
       }
       while (rs1.next()) {
           for (int i = 1; i <= cnt; i++) {
               System.out.printf("%s ", rs1.getString(i));
           }
           System.out.println();
       }
       rs1.close();
       st1.close();
       conn1.close();
   }

    public static void test8() throws Exception {
        // String jdbcUrl1 = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
       String host="klustron-test9";
       int port = 6030;
       String user="root";
       String password="taosdata";
       String dbname = "device_shenzhen";
       Connection conn1 = TDEngineHelperV2.getTDEngineConnection(host, port, user, password, dbname);
       String sqlstr = "show tables like 'meter_eu%'";
       Statement st1 = conn1.createStatement();
       ResultSet rs1 = st1.executeQuery(sqlstr);
       ResultSetMetaData rsmeta = rs1.getMetaData();
       int cnt = rsmeta.getColumnCount();
       for (int i = 1; i <= cnt; i++) {
           System.out.printf("column name:%s, column type name:%s\n", rsmeta.getColumnName(i),
                             rsmeta.getColumnTypeName(i));
       }
       while (rs1.next()) {
           for (int i = 1; i <= cnt; i++) {
               System.out.printf("%s ", rs1.getString(i));
           }
           System.out.println();
       }
       rs1.close();
       st1.close();
       conn1.close();
   }

    public static void test9(String stablename) throws Exception {
        // String jdbcUrl1 = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
       String host="klustron-test9";
       int port = 6030;
       String user="root";
       String password="taosdata";
       String dbname = "device_shenzhen";
       Connection conn1 = TDEngineHelperV2.getTDEngineConnection(host, port, user, password, dbname);
       String stable = "meter_eu";
       Statement st = conn1.createStatement();
       String[] tagcols = TDEngineHelperV2.getTagColumnNamesArray(st, stable);
       String tagcolstr = String.join(",", tagcols);
       System.out.println(tagcolstr);
       List<String> subtbs = TDEngineHelperV2.getSubTableNamesUsingPrefix(st, stable);
       for(String tb: subtbs) {
           System.out.printf(" == tag valeus for %s ==\n", tb);
           String sql = String.format("select %s from %s", tagcolstr, tb);
           ResultSet rs = st.executeQuery(sql);
           ResultSetMetaData rsmeta = rs.getMetaData();
           int colcnt = rsmeta.getColumnCount();
           if (rs.next()) {
               //for (int i = 1; i <= colcnt; i++) {
               //    System.out.printf("%s ", rs.getString(i));
               //}
               //System.out.println();
               System.out.printf("condition:%s\n", TDEngineHelperV2.generateWhere(rs, tagcols));
           }
           rs.close();
       }
       System.out.println();
       conn1.close();
   }

    public static void test10sub(String host, int port, String user, String password, String dbname, PrintStream ps) throws Exception {
        // String jdbcUrl1 = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
       Connection conn1 = TDEngineHelperV2.getTDEngineConnection(host, port, user, password, dbname);
       Statement st = conn1.createStatement();
       List<String> reglist = new ArrayList<>();
       Map<String, List<String>> stablemap = new HashMap<>();
       TDEngineHelperV2.getTables(st, reglist, stablemap);
       ps.println("==== regular table list ====");
       for (String tb:reglist) {
           ps.println(tb);
       }
       ps.println("==== super table ====");
       for (Map.Entry<String, List<String>> entry : stablemap.entrySet()) {
           ps.println("stable name:" + entry.getKey());
           List<String> tblist = entry.getValue();
           int i = 0;
           for (String tb: tblist) {
               ps.printf("%s ", tb);
               i++;
               if (i % 15 == 0) {
                   ps.println();
               }
           }
           ps.println();
       }
       ps.close();
       st.close();
       conn1.close();
   }


    public static void test10() throws Exception {
        PrintStream ps = new PrintStream(new File("table_list"));
        test10sub("klustron-test9", 6030, "root", "taosdata", "device_shenzhen", ps);
        test10sub("kunlun-test10", 6030, "root", "taosdata", "log", System.out);
    }

    public static void test11() throws Exception {
         Connection conn1 = TDEngineHelperV2.getTDEngineConnection("klustron-test9",
                                                                   6030, "root", "taosdata", "device_shenzhen");
         Connection conn2 = MysqlHelper.getMySQLConnection("192.168.0.18", 47002, "abc", "abc", "device_shenzhen");
         Statement st1 = conn1.createStatement();
         Statement st2 = conn2.createStatement();
         ResultSet rs1 = st1.executeQuery("select *  from meter_tj where receive_time='2021-12-20 16:21:23.512000'");
         ResultSet rs2 = st2.executeQuery("select *  from meter_tj where receive_time='2021-12-20 16:21:23.512000'");
         int[] coltypes = DatabaseUtil.getColumnTypeArray(rs1);
         String[] colnames = DatabaseUtil.getColumnNameArray(rs1);
         rs1.next();
         rs2.next();
         //String fmt = String.format("0.%sE0", "#".repeat(14));
         //DecimalFormat df = new DecimalFormat(fmt);
         boolean same = TDEngineHelperV2.checkRecord_TDEngine_Klustron(rs1, rs2, coltypes, colnames, 10, true);

         rs1.close();
         rs2.close();
         st1.close();
         st2.close();
         conn1.close();
         conn2.close();
    }

    public static void test12(String stablename) throws Exception {
        // String jdbcUrl1 = "jdbc:TAOS://klustron-test9:6030/device_shenzhen?user=root&password=taosdata";
       String host="klustron-test9";
       int port = 6030;
       String user="root";
       String password="taosdata";
       String dbname = "device_shenzhen";
       Connection conn1 = TDEngineHelperV2.getTDEngineConnection(host, port, user, password, dbname);
       Statement st = conn1.createStatement();
       List<String> subtbs = TDEngineHelperV2.getSubTableNamesUsingPrefix(st, stablename);
       int max = 0, min = Integer.MAX_VALUE;
       for(String tb: subtbs) {
           System.out.printf(" == tag valeus for %s ==\n", tb);
           String sql = "select count(*) from " + tb;
           int cnt1 = DatabaseUtil.getRecordCountUsingSQL(st, sql);
           if (cnt1 > max) {
               max = cnt1;
           }
           if (cnt1 < min) {
               min = cnt1;
           }
           System.out.printf("[%s] %d\n", tb, cnt1);
       }
       System.out.printf("count:%s, max:%d, min:%d\n", subtbs.size(), max, min);
       System.out.println();
       st.close();
       conn1.close();
   }


    public static void main(String[] args) throws Exception {
       // test6();
        // test5();
       // test7();
      //  test8();
       //test9("meter_eu");
       // test10();
        test12("meter_tj");
    }

}
