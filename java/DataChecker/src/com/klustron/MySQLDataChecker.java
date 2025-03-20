package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.regex.Pattern;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.MysqlHelper;
import com.klustron.db.SqlResultComparator;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class MySQLDataChecker {

    public static boolean compareTableDump(Statement st1, Statement st2, String table_name,
                                           long cnt1, long cnt2, long limit)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
        List<String> uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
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

    public static boolean compareTableDumpStream(Statement st1, Statement st2, String table_name)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
        List<String> uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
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
    public static SqlResultComparator.CheckResult checkTable(Statement st1, Statement st2,
                                                                 String table_name, long cnt1,
                                                                 long cnt2, long limit, BatchParam bparam)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
        List<String> uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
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
        SqlResultComparator.CheckResult res = new SqlResultComparator.CheckResult(true, "No records");
        while (curoff < max) {
            ResultSet rs1 = MysqlHelper.getResultSet(st1, table_name, cols, orderby, limit, curoff);
            ResultSet rs2 = MysqlHelper.getResultSet(st2, table_name, cols, orderby, limit, curoff);
            curoff += limit;
            res = SqlResultComparator.check_MySQL_Klustron(rs1, rs2, bparam);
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
    public static SqlResultComparator.CheckResult checkTableStream(Statement st1, Statement st2,
                                                                 String table_name, BatchParam bparam)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
        List<String> uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
        String cols = String.join(",", columns);
        String orderby = cols;
        if (primaries.size() > 0) {
            orderby = String.join(",", primaries);
        } else if (uniqs.size() > 0) {
            orderby = String.join(",", uniqs);
        }
        ResultSet rs1 = null, rs2 = null;
        SqlResultComparator.CheckResult res = null;
        try {
            rs1 = MysqlHelper.getResultSetStream(st1, table_name, cols,
                                                 orderby);
            rs2 = MysqlHelper.getResultSetStream(st2, table_name, cols,
                                                 orderby);
            res = SqlResultComparator.check_MySQL_Klustron(rs1, rs2, bparam);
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
    public static SqlResultComparator.CheckResult diffTableStream(
        Statement st1, Statement st2, String table_name,
        BatchParam bparam, DiffParam dparam)
            throws SQLException, IOException, InterruptedException {
        List<String> columns = MysqlHelper.getColumnNames(st1, table_name);
        List<String> primaries = MysqlHelper.getPrimaryKeyList(st1, table_name);
        List<String> uniqs = MysqlHelper.getUniqueKeyList(st1, table_name);
        String cols = String.join(",", columns);
        String orderby = cols;
        if (primaries.size() > 0) {
            orderby = String.join(",", primaries);
        } else if (uniqs.size() > 0) {
            orderby = String.join(",", uniqs);
        }
        ResultSet rs1 = null, rs2 = null;
        SqlResultComparator.CheckResult res = null;
        try {
            rs1 = MysqlHelper.getResultSetStream(st1, table_name, cols,
                                                 orderby);
            rs2 = MysqlHelper.getResultSetStream(st2, table_name, cols,
                                                 orderby);
            int cnt = SqlResultComparator.compare_MySQL_Klustron(rs1, rs2, bparam, dparam);
            if (cnt == 0) {
                res = new SqlResultComparator.CheckResult(true, "Records are same");
            } else {
                res = new SqlResultComparator.CheckResult(false, "Found different records");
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

    public static boolean compareTablesNoCDCDump(Namespace argmap) throws Exception {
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
        boolean ret = true;
        for (String tb : tables) {
            long t1 = System.currentTimeMillis();
            System.out.printf("checking table %s ...\n", tb);
            int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            boolean same = compareTableDumpStream(st1, st2, tb);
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
    public static boolean compareTablesNoCDC(Namespace argmap) throws Exception {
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
        //List<String> tables = new ArrayList<>();
        //tables.add("supp_order_info_interface");
        boolean ret = true;
        long tt1 = System.currentTimeMillis();
        long tnum1 = 0, tnum2 = 0;
        boolean checkdebug = argmap.getBoolean("checkdebug");
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        int batch_cnt = argmap.getInt("batch_count");
        int batch_sleep = argmap.getInt("batch_interval");
        BatchParam bparam = new BatchParam(batch_cnt, batch_sleep, checkdebug);
        for (String tb : tables) {
            if (tb.equalsIgnoreCase(argmap.getString("cdctable"))) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            long t1 = System.currentTimeMillis();
            if (checkdebug) {
                System.out.printf("checking table %s ...\n", tb);
            }
            int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            if (cnt1 >= 0) {
                tnum1 += cnt1;
            }
            if (cnt2 >= 0) {
                tnum2 += cnt2;
            }
            if (checkdebug || cnt1 < 0 || cnt2 < 0) {
                System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            }
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            // SqlResultComparator.CheckResult res = compareTableStream(st1, st2, tb);
            SqlResultComparator.CheckResult res = checkTableStream(st1, st2, tb, bparam);
            if (res != null) {
                if (!res.isSame()) {
                    ret = false;
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                } else if (checkdebug) {
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                }
            } else {
                ret = false;
            }
            long t2 = System.currentTimeMillis();
            if (checkdebug) {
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
        List<String> tables = MysqlHelper.getTableNames(st1);
        //List<String> tables = new ArrayList<>();
        //tables.add("supp_order_info_interface");
        boolean ret = true;
        long tt1 = System.currentTimeMillis();
        long tnum1 = 0, tnum2 = 0;
        boolean checkdebug = argmap.getBoolean("checkdebug");
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        int batch_cnt = argmap.getInt("batch_count");
        int batch_sleep = argmap.getInt("batch_interval");
        int table_diff = argmap.getInt("table_diff_max");
        int total_diff = argmap.getInt("total_diff_max");
        BatchParam bparam = new BatchParam(batch_cnt, batch_sleep, checkdebug);
        DiffParam dparam = new DiffParam(table_diff, total_diff);
        for (String tb : tables) {
            if (tb.equalsIgnoreCase(argmap.getString("cdctable"))) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            long t1 = System.currentTimeMillis();
            if (checkdebug) {
                System.out.printf("checking table %s ...\n", tb);
            }
            int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            if (cnt1 >= 0) {
                tnum1 += cnt1;
            }
            if (cnt2 >= 0) {
                tnum2 += cnt2;
            }
            if (checkdebug || cnt1 < 0 || cnt2 < 0) {
                System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            }
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            // SqlResultComparator.CheckResult res = compareTableStream(st1, st2, tb);
            SqlResultComparator.CheckResult res = diffTableStream(st1, st2, tb, bparam, dparam);
            if (res != null) {
                if (!res.isSame()) {
                    ret = false;
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                } else if (checkdebug) {
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                }
            } else {
                ret = false;
            }
            long t2 = System.currentTimeMillis();
            if (checkdebug) {
                System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
            }
            if (dparam.shouldStop()) {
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
        parser.addArgument("--cdc").help("cdc addresses").setDefault("192.168.0.16:18001");
        parser.addArgument("--metadbs").help("meta addresses").setDefault("192.168.0.16:3306");
        parser.addArgument("--job_name").help("job name").setDefault("mysql");
        parser.addArgument("--dump_tables").help("tables to dump").setDefault("cdcdb.*");
        parser.addArgument("--cdctable").help("the cdc dump state table name").setDefault("kunlun_cdc_dump_state");
        parser.addArgument("--src_host").help("source host/ip").setDefault("192.168.0.22");
        parser.addArgument("--src_port").help("source port")
            .type(Integer.class).setDefault(3306);
        parser.addArgument("--src_user").help("source user").setDefault("root");
        parser.addArgument("--src_pass").help("source password").setDefault("james123");
        parser.addArgument("--src_db").help("source database name").setDefault("tayy_test");
        parser.addArgument("--dest_host").help("destination host/ip").setDefault("192.168.0.18");
        parser.addArgument("--dest_port").help("destination port(MySQL protocol)")
            .type(Integer.class).setDefault(47137);
        parser.addArgument("--dest_user").help("destination user").setDefault("clustmgr");
        parser.addArgument("--dest_pass").help("destination password").setDefault("clustmgr_pwd");
        parser.addArgument("--dest_db").help("klustron database name").setDefault("tayy_test");
        parser.addArgument("--src").help("source").choices("mysql", "proxysql", "klustron").required(true);
        parser.addArgument("--dest").help("destination").choices("mysql", "proxysql", "klustron").required(true);
        parser.addArgument("--threads").help("max threads used for comparison")
        .type(Integer.class).setDefault(4);
        parser.addArgument("--skipcdc").help("whether to skip cdc").action(storeTrue());
        parser.addArgument("--debug").help("whether to turn on all debug").action(storeTrue());
        parser.addArgument("--cdcdebug").help("whether to turn on cdc operation debug").action(storeTrue());
        parser.addArgument("--checkdebug").help("whether to turn on check operation debug").action(storeTrue());
        parser.addArgument("--batch_count").help("The records checked in a batch").type(Integer.class).setDefault(-1);
        parser.addArgument("--batch_interval").help("The interval between batches").type(Integer.class).setDefault(-1);
        parser.addArgument("--table_diff_max").help("Max different records shown for a table").type(Integer.class).setDefault(10);
        parser.addArgument("--total_diff_max").help("Max different records shown in total").type(Integer.class).setDefault(100);
        parser.addArgument("--table_filter").help("tables for check, use regular expression").setDefault(".*");
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("MySQLDataChecker", args);
            // System.out.println(res);
            diffTablesNoCDC(res);
            // compareTablesNoCDCDump(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
