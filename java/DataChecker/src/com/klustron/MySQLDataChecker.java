package com.klustron;

import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import com.klustron.db.CheckResult;
import com.klustron.db.DatabaseUtil;
import com.klustron.db.KlustronHelper;
import com.klustron.db.MysqlHelper;
import com.klustron.db.SqlResultComparator;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class MySQLDataChecker {


    public static boolean compareTableDump(Statement st1, Statement st2, String table_name,
                                           long cnt1, long cnt2, long limit, String src)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = null, uniqs = null;
        if (src.equalsIgnoreCase("mysql")) {
            primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
            uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
        } else if (src.equalsIgnoreCase("klustron")) {
            primaries = KlustronHelper.getPrimaryKeyList(st1, table_name);
            uniqs = KlustronHelper.getUniqueKeyList(st1, table_name);
        } else {
            throw new RuntimeException(String.format("bad src:%s", src));
        }
        String cols = String.join(",", columns);
        String orderby = cols;
        if (primaries.size() > 0) {
            orderby = String.join(",", primaries);
            cols = DatabaseUtil.fixColumnList(columns, primaries);
        } else if (uniqs.size() > 0) {
            orderby = String.join(",", uniqs);
            cols = DatabaseUtil.fixColumnList(columns, uniqs);
        }
        String file1 = "__records1";
        String file2 = "__records2";
        boolean withcol = true;
        MysqlHelper.dumpTableToFile(st1, table_name, cols, orderby, cnt1, limit, file1, withcol);
        MysqlHelper.dumpTableToFile(st2, table_name, cols, orderby, cnt2, limit, file2, withcol);
        String osName = System.getProperty("os.name");
        String util = "diff";
        if (osName.toUpperCase().contains("WINDOWS")) {
            util = "D:\\cygwin64\\bin\\diff.exe";
        }
        ProcessBuilder proc = new ProcessBuilder(util, file1, file2);
        proc.redirectOutput(Redirect.INHERIT);
        proc.redirectError(Redirect.INHERIT);
        Process pb = proc.start();
        int retv = pb.waitFor();
        return (retv == 0);
    }

    public static boolean diffTableDumpStream(Statement st1, Statement st2, String table_name, String src)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = null, uniqs = null;
        if (src.equalsIgnoreCase("mysql")) {
            primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
            uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
        } else if (src.equalsIgnoreCase("klustron")) {
            primaries = KlustronHelper.getPrimaryKeyList(st1, table_name);
            uniqs = KlustronHelper.getUniqueKeyList(st1, table_name);
        } else {
            throw new RuntimeException(String.format("bad src:%s", src));
        }
        String cols = String.join(",", columns);
        String orderby = cols;
        if (primaries.size() > 0) {
            orderby = String.join(",", primaries);
            cols = DatabaseUtil.fixColumnList(columns, primaries);
        } else if (uniqs.size() > 0) {
            orderby = String.join(",", uniqs);
            cols = DatabaseUtil.fixColumnList(columns, uniqs);
        }
        String file1 = "__records1";
        String file2 = "__records2";
        boolean withcol = false;
        MysqlHelper.dumpTableToFileStream(st1, table_name, cols, orderby, file1, withcol);
        MysqlHelper.dumpTableToFileStream(st2, table_name, cols, orderby, file2, withcol);
        String osName = System.getProperty("os.name");
        String util = "diff";
        if (osName.toUpperCase().contains("WINDOWS")) {
            util = "D:\\cygwin64\\bin\\diff.exe";
        }
        ProcessBuilder proc = new ProcessBuilder(util, file1, file2);
        proc.redirectOutput(Redirect.INHERIT);
        proc.redirectError(Redirect.INHERIT);
        Process pb = proc.start();
        int retv = pb.waitFor();
        return (retv == 0);
    }

    // This does not use stream, but use offset/limit, but it is very slow.
    // it takes 2300+ seconds to compare 64 million records table.
    @Deprecated
    public static CheckResult checkTable(Statement st1, Statement st2,
                                          String table_name, long cnt1,
                                          long cnt2, long limit,
                                          CommonCheckParam param, String src)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = null, uniqs = null;
        if (src.equalsIgnoreCase("mysql")) {
            primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
            uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
        } else if (src.equalsIgnoreCase("klustron")) {
            primaries = KlustronHelper.getPrimaryKeyList(st1, table_name);
            uniqs = KlustronHelper.getUniqueKeyList(st1, table_name);
        } else {
            throw new RuntimeException(String.format("bad src:%s", src));
        }
        String cols = String.join(",", columns);
        String orderby = cols;
        if (primaries.size() > 0) {
            orderby = String.join(",", primaries);
            cols = DatabaseUtil.fixColumnList(columns, primaries);
        } else if (uniqs.size() > 0) {
            orderby = String.join(",", uniqs);
            cols = DatabaseUtil.fixColumnList(columns, uniqs);
        }

        long max = cnt1;
        if (cnt2 > max) {
            max = cnt2;
        }
        long curoff = 0;
        CheckResult res = new CheckResult(true, "No records");
        while (curoff < max) {
            ResultSet rs1 = MysqlHelper.getResultSet(st1, table_name, cols, orderby, limit, curoff);
            ResultSet rs2 = MysqlHelper.getResultSet(st2, table_name, cols, orderby, limit, curoff);
            curoff += limit;
            res = SqlResultComparator.check_MySQL_Klustron(rs1, rs2, param);
            rs1.close();
            rs2.close();
            if (!res.isSame()) {
                break;
            }
        }
//      the following is just for debug.
//      String[] colnames = DatabaseUtil.getColumnNameArray(rs1);
//      String[] coltypenames = DatabaseUtil.getColumnTypeNamesArray(rs1);
//      for (int i = 0; i < colnames.length; i++) {
//            System.out.printf("%s: %s\n", colnames[i], coltypenames[i]);
//        }
        return res;
    }

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static CheckResult checkTableStream(Statement st1, Statement st2,
                                               String table_name, CommonCheckParam param,
                                               String src)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = null, uniqs = null;
        if (src.equalsIgnoreCase("mysql")) {
            primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
            uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
        } else if (src.equalsIgnoreCase("klustron")) {
            primaries = KlustronHelper.getPrimaryKeyList(st1, table_name);
            uniqs = KlustronHelper.getUniqueKeyList(st1, table_name);
        } else {
            throw new RuntimeException(String.format("bad src:%s", src));
        }
        String cols = String.join(",", columns);
        String orderby = cols;
        if (primaries.size() > 0) {
            orderby = String.join(",", primaries);
        } else if (uniqs.size() > 0) {
            orderby = String.join(",", uniqs);
        }
        ResultSet rs1 = null, rs2 = null;
        CheckResult res = null;
        try {
            rs1 = MysqlHelper.getResultSetStream(st1, table_name, cols,
                                                 orderby);
            rs2 = MysqlHelper.getResultSetStream(st2, table_name, cols,
                                                 orderby);
            res = SqlResultComparator.check_MySQL_Klustron(rs1, rs2, param);
        } catch (Exception ex) {
            // No op
        }
        if (rs1 != null) {
            Statement pst1 = rs1.getStatement();
            rs1.close();
            pst1.close();
        }
        if (rs2 != null) {
            Statement pst2 = rs2.getStatement();
            rs2.close();
            pst2.close();
        }
        return res;
    }

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static CheckResult diffTableStream(
        Statement st1, Statement st2, String table_name,
        CommonCheckParam param, String src)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = null, uniqs = null;
        if (src.equalsIgnoreCase("mysql")) {
            primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
            uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
        } else if (src.equalsIgnoreCase("klustron")) {
            primaries = KlustronHelper.getPrimaryKeyList(st1, table_name);
            uniqs = KlustronHelper.getUniqueKeyList(st1, table_name);
        } else {
            throw new RuntimeException(String.format("bad src:%s", src));
        }
        String cols = String.join(",", columns);
        String orderby = cols;
        if (primaries.size() > 0) {
            orderby = String.join(",", primaries);
        } else if (uniqs.size() > 0) {
            orderby = String.join(",", uniqs);
        }
        ResultSet rs1 = null, rs2 = null;
        CheckResult res = null;
        try {
            rs1 = MysqlHelper.getResultSetStream(st1, table_name, cols,
                                                 orderby);
            rs2 = MysqlHelper.getResultSetStream(st2, table_name, cols,
                                                 orderby);
            int cnt = SqlResultComparator.compare_MySQL_Klustron(rs1, rs2, param);
            if (cnt == 0) {
                res = new CheckResult(true, "Records are same");
            } else {
                res = new CheckResult(false, "Found different records");
            }
        } catch (Exception ex) {
            // No op
        }
        if (rs1 != null) {
            Statement pst1 = rs1.getStatement();
            rs1.close();
            pst1.close();
        }
        if (rs2 != null) {
            Statement pst2 = rs2.getStatement();
            rs2.close();
            pst2.close();
        }
        return res;
    }

    public static boolean diffTablesNoCDCDump(Namespace argmap) throws Exception {
        Connection conn1 = MysqlHelper.getMySQLConnection(
               argmap.getString("src_host"), argmap.getInt("src_port"),
               argmap.getString("src_user"), argmap.getString("src_pass"),
               argmap.getString("src_db"));
        Connection conn2 = MysqlHelper.getMySQLConnection(
               argmap.getString("dest_host"), argmap.getInt("dest_port"),
               argmap.getString("dest_user"), argmap.getString("dest_pass"),
               argmap.getString("dest_db"));
        Statement st1 = conn1.createStatement();
        Statement st2 = conn2.createStatement();
        List<String> tables = MysqlHelper.getTableNames(st1);
        String src = argmap.getString("src");
        boolean ret = true;
        for (String tb : tables) {
            long t1 = System.currentTimeMillis();
            System.out.printf("checking table %s ...\n", tb);
            int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            boolean same = diffTableDumpStream(st1, st2, tb, src);
            if (same) {
                System.out.printf("[%s] records are same\n", tb);
            } else {
                ret = false;
            }
            long t2 = System.currentTimeMillis();
            System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
        }
        st1.close();
        st2.close();
        conn1.close();
        conn2.close();
        return ret;
    }

    // Using stream is much faster than without using stream.
    public static boolean checkTablesNoCDC(Namespace argmap) throws Exception {
        Connection conn1 = MysqlHelper.getMySQLConnection(
               argmap.getString("src_host"), argmap.getInt("src_port"),
               argmap.getString("src_user"), argmap.getString("src_pass"),
               argmap.getString("src_db"));
        Connection conn2 = MysqlHelper.getMySQLConnection(
               argmap.getString("dest_host"), argmap.getInt("dest_port"),
               argmap.getString("dest_user"), argmap.getString("dest_pass"),
               argmap.getString("dest_db"));
        Statement st1 = conn1.createStatement();
        Statement st2 = conn2.createStatement();
        List<String> tables = MysqlHelper.getTableNames(st1);
        String src = argmap.getString("src");
        //List<String> tables = new ArrayList<>();
        //tables.add("supp_order_info_interface");
        boolean ret = true;
        long tt1 = System.currentTimeMillis();
        long tnum1 = 0, tnum2 = 0;
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        CommonCheckParam param = CommonCheckParam.fromNamespace(argmap);
        for (String tb : tables) {
            if (tb.equalsIgnoreCase(argmap.getString("cdctable"))) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            long t1 = System.currentTimeMillis();
            if (param.isCheckDebug()) {
                System.out.printf("checking table %s ...\n", tb);
            }
            int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            if (param.isCheckDebug() || cnt1 < 0 || cnt2 < 0) {
                System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            }
            if (cnt1 >= 0) {
                tnum1 += cnt1;
            }
            if (cnt2 >= 0) {
                tnum2 += cnt2;
            }
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            // SqlResultComparator.CheckResult res = compareTableStream(st1, st2, tb);
            CheckResult res = checkTableStream(st1, st2, tb, param, src);
            if (res != null) {
                if (!res.isSame()) {
                    ret = false;
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                } else if (param.isCheckDebug()) {
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                }
            } else {
                ret = false;
            }
            long t2 = System.currentTimeMillis();
            if (param.isCheckDebug()) {
                System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
            }
        }
        long tt2 = System.currentTimeMillis();
        System.out.printf("total time: %d seconds\n", (tt2-tt1)/1000);
        System.out.printf("total records checked in source:%d, total records checked in dest:%d\n", tnum1, tnum2);
        st1.close();
        st2.close();
        conn1.close();
        conn2.close();
        return ret;
    }

    public static void checkTableList(CommonParserParam param) throws Exception {
        ConnectParam src = param.getSrcParam();
        ConnectParam dst = param.getDestParam();
        Connection conn1 = MysqlHelper.getMySQLConnection(src.getHost(),
            src.getPort(), src.getUser(), src.getPassword(), src.getDb());
        Connection conn2 = MysqlHelper.getMySQLConnection(dst.getHost(),
            dst.getPort(), dst.getUser(), dst.getPassword(), dst.getDb());
        Statement st1 = conn1.createStatement();
        Statement st2 = conn2.createStatement();
        List<String> tables1 = MysqlHelper.getTableNames(st1);
        Set<String> set1 = new TreeSet<>(tables1);
        List<String> tables2 = MysqlHelper.getTableNames(st2);
        Set<String> set2 = new TreeSet<>(tables2);
        List<String> only1 = new ArrayList<>();
        for (String n:set1) {
            if (!set2.contains(n)) {
                only1.add(n);
            }
        }
        List<String> only2 = new ArrayList<>();
        for (String n:set2) {
            if (!set1.contains(n)) {
                only2.add(n);
            }
        }
        System.out.printf("%d tables in src, %d tables in dst\n", set1.size(), set2.size());
        if (only1.size() > 0) {
            System.out.printf("%d table(s) only in src:%s\n", only1.size(), only1.toString());
        }
        if (only2.size() > 0) {
            System.out.printf("%d table(s) only in dst:%s\n", only2.size(), only2.toString());
        }
        if (only1.isEmpty() && only2.isEmpty()) {
            System.out.printf("table lists are same\n");
        }
        DatabaseUtil.closeStatement(st1);
        DatabaseUtil.closeStatement(st2);
        DatabaseUtil.closeConnection(conn1);
        DatabaseUtil.closeConnection(conn2);
    }

    // Using stream is much faster than without using stream.
    public static boolean diffTablesNoCDC(Namespace argmap) throws Exception {
        Connection conn1 = MysqlHelper.getMySQLConnection(
               argmap.getString("src_host"), argmap.getInt("src_port"),
               argmap.getString("src_user"), argmap.getString("src_pass"),
               argmap.getString("src_db"));
        Connection conn2 = MysqlHelper.getMySQLConnection(
               argmap.getString("dest_host"), argmap.getInt("dest_port"),
               argmap.getString("dest_user"), argmap.getString("dest_pass"),
               argmap.getString("dest_db"));
        Statement st1 = conn1.createStatement();
        Statement st2 = conn2.createStatement();
        String src = argmap.getString("src");
        List<String> tables = MysqlHelper.getTableNames(st1);
        //List<String> tables = new ArrayList<>();
        //tables.add("supp_order_info_interface");
        boolean ret = true;
        long tt1 = System.currentTimeMillis();
        long tnum1 = 0, tnum2 = 0;
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        CommonCheckParam param = CommonCheckParam.fromNamespace(argmap);
        for (String tb : tables) {
            if (tb.equalsIgnoreCase(argmap.getString("cdctable"))) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            long t1 = System.currentTimeMillis();
            if (param.isCheckDebug()) {
                System.out.printf("checking table %s ...\n", tb);
            }
            int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            if (param.isCheckDebug() || cnt1 < 0 || cnt2 < 0) {
                System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            }
            if (cnt1 >= 0) {
                tnum1 += cnt1;
            }
            if (cnt2 >= 0) {
                tnum2 += cnt2;
            }
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            // SqlResultComparator.CheckResult res = compareTableStream(st1, st2, tb);
            CheckResult res = diffTableStream(st1, st2, tb, param, src);
            if (res != null) {
                if (!res.isSame()) {
                    ret = false;
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                } else if (param.isCheckDebug()) {
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                }
            } else {
                ret = false;
            }
            long t2 = System.currentTimeMillis();
            if (param.isCheckDebug()) {
                System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
            }
            if (param.shouldStop()) {
                System.out.printf("Too many different records found, stop now!\n");
                break;
            }
        }
        long tt2 = System.currentTimeMillis();
        System.out.printf("total time: %d seconds\n", (tt2-tt1)/1000);
        System.out.printf("total records checked in source:%d, total records checked in dest:%d\n", tnum1, tnum2);
        st1.close();
        st2.close();
        conn1.close();
        conn2.close();
        return ret;
    }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        CDCParam.setArgumentParser(parser, "192.168.0.16:18001", "192.168.0.16:3306", "mysql", "cdcdb.*");
        ConnectParam.setArgumentParser(parser, "src", "192.168.0.22", 3306, "root", "james123", "tayy_test");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.18", 47137, "clustmgr", "clustmgr_pwd", "tayy_test");
        parser.addArgument("--src").help("source").choices("mysql", "proxysql", "klustron").required(true);
        parser.addArgument("--dest").help("destination").choices("mysql", "proxysql", "klustron").required(true);
        CommonCheckParam.setArgumentParser(parser);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void wrapper(Namespace res) {
        try {
            CommonParserParam param = CommonParserParam.fromNamespace(res);
            if (param.getCheckParam().onlyTalbes()) {
                checkTableList(param);
            } else {
                checkTablesNoCDC(res);
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("MySQLDataChecker", args);
            // System.out.println(res);
            //diffTablesNoCDC(res);
            wrapper(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
