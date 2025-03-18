package com.klustron.db;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;

public class SqlResultDumper {

    public static void DumpResultToStream(ResultSet rs,
                                          PrintStream ps, boolean withcol) throws SQLException {
        ResultSetMetaData rsmeta = rs.getMetaData();
        String[] columns = DatabaseUtil.getColumnNameArray(rs);
        String colstr = String.join(",", columns);
        int cnt = rsmeta.getColumnCount();
        while (rs.next()) {
            if (withcol) {
                ps.printf("<%s>: ", colstr);
            }
            for (int i = 1; i <= cnt; i++) {
                if (i > 1) {
                    ps.print(",");
                }
                ps.print(rs.getString(i));
            }
            ps.println();
        }
    }

    public static void DumpResultToFile(ResultSet rs,
                                        String path,
                                        boolean withcol) {
        try {
            PrintStream ps = new PrintStream(new FileOutputStream(new File(path)));
            DumpResultToStream(rs, ps, withcol);
            ps.close();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    public static void DumpResultToFile(Connection conn,
                                        String sql,
                                        String path,
                                        boolean withcol) {
        try {
            PrintStream ps = new PrintStream(new FileOutputStream(new File(path)));
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);
            DumpResultToStream(rs, ps, withcol);
            ps.close();
            rs.close();
            st.close();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    public static void test1() throws Exception {
        File curFile = new File(".");
        System.out.printf("current directory:%s%n", curFile.getAbsolutePath());
        Connection conn = MysqlHelper.getMySQLConnection("192.168.0.16",
               3306, "cdcuser", "cdcpasswd", "cdcdb");
        DumpResultToFile(conn, "select * from t1", "dump1", true);
        conn.close();
    }

    public static void test2() throws Exception {
        File curFile = new File(".");
        System.out.printf("current directory:%s%n", curFile.getAbsolutePath());
        Connection conn = MysqlHelper.getMySQLConnection("192.168.0.16",
               3306, "cdcuser", "cdcpasswd", "cdcdb");
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery("select * from t1");
        String[] columns = DatabaseUtil.getColumnNameArray(rs);
        rs.next();
        String str1 = SqlResultHelper.getRecordAsString(rs, columns, false);
        System.out.printf("str1:%s\n", str1);
        rs.next();
        String str2 = SqlResultHelper.getRecordAsString(rs, columns, true);
        System.out.printf("str2:%s\n", str2);
        rs.close();
        st.close();
        conn.close();
    }


    public static void main(String[] args) throws Exception {
        test2();
    }
}
