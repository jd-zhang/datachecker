package com.klustron;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.klustron.db.CheckResult;
import com.klustron.db.DatabaseUtil;
import com.klustron.db.MysqlHelper;
import com.klustron.db.TDEngineHelperV2;
import com.klustron.db.ThreadUtil;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class TDEngineV2DataChecker {

    public static String getTimeWhere(List<String> cols, String stt, String ett) {
        if (stt.equalsIgnoreCase("NULL") || ett.equalsIgnoreCase("NULL")) {
            return null;
        } else {
            String fcol = cols.get(0);
            return String.format("%s >= '%s' and %s <= '%s'", fcol, stt, fcol, ett);
        }
    }

    public static class SubTableCheckThreadArg {
        LinkedList<String[]> joblist;
        boolean eof;
        boolean shouldStop;

        public SubTableCheckThreadArg(LinkedList<String[]> lst) {
            this.joblist = lst;
            this.eof = false;
            shouldStop = false;
        }

        public synchronized void setEOF(boolean bv) {
            this.eof = bv;
        }

        public synchronized boolean eof() {
            return joblist.isEmpty() && eof;
        }

        public synchronized void addJob(String[] job) {
            joblist.addLast(job);
        }

        public synchronized String[] getJob() {
            if(joblist.isEmpty()) {
                return null;
            } else {
                return joblist.pollFirst();
            }
        }

    }

    public static class SubTableCheckThread_TDEngineKlustron extends Thread {
        // For String[], it is [subtb, sql1, table_name, sql2]
        private SubTableCheckThreadArg arg;
        private TDEngineV2ParserParam param = null;
        private CheckResult retres = null;
        private boolean useStream = false;
        private String name1 = null;
        private String name2 = null;
        private Connection conn1 = null;
        private Connection conn2 = null;
        private Statement st1 = null;
        private Statement st2 = null;

        public SubTableCheckThread_TDEngineKlustron(
                TDEngineV2ParserParam param,
                SubTableCheckThreadArg thrarg,
                CheckResult retres,
                String n1,
                String n2,
                boolean usestream
                ) {
            super();
            this.arg = thrarg;
            this.param = param;
            this.retres = retres;
            this.name1 = n1;
            this.name2 = n2;
            this.useStream = usestream;
            ConnectParam srcparam = param.getSrcParam();
            ConnectParam destparam = param.getDestParam();
            conn1 = TDEngineHelperV2.getTDEngineConnection(srcparam.getHost(), srcparam.getPort(),
                                                   srcparam.getUser(), srcparam.getPassword(),
                                                   srcparam.getDb());

            conn2 = MysqlHelper.getMySQLConnection(destparam.getHost(), destparam.getPort(),
                                                   destparam.getUser(), destparam.getPassword(),
                                                   destparam.getDb());
            try {
                st1 = conn1.createStatement();
                st2 = conn2.createStatement();
            } catch (SQLException ex) {
                // No operation.
            }
        }

        @Override
        public void run() {
            TDEngineV2CheckParam chkparam = param.getCheckParam();
            ResultSet rs1 = null;
            ResultSet rs2 = null;
            try {
                while (true) {
                    if (chkparam.isCheckDebug() && arg.shouldStop) {
                        break;
                    }
                    String[] items = arg.getJob();
                    if (items == null) {
                        if (arg.eof()) {
                            break;
                        } else {
                            ThreadUtil.sleep(200);
                            continue;
                        }
                    }
                    String subtb = items[0];
                    String sql1 = items[1];
                    String tbname = items[2];
                    String sql2 = items[3];
                    if (chkparam.isSqlDebug()) {
                        System.out.printf("checking sub table %s\n", subtb);
                        System.out.printf("sql1:%s\n", sql1);
                        System.out.printf("sql2:%s\n", sql2);
                    }
                    if (useStream) {
                        rs1 = DatabaseUtil.getResultSetStream(st1, sql1, 10000);
                        rs2 = DatabaseUtil.getResultSetStream(st2, sql2);
                    } else {
                        rs1 = DatabaseUtil.getResultSet(st1, sql1);
                        rs2 = DatabaseUtil.getResultSet(st2, sql2);
                    }
                    CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1,
                                                                               subtb,
                                                                               name1,
                                                                               rs2,
                                                                               tbname,
                                                                               name2,
                                                                               chkparam);
                    if (!res.isSame()) {
                        System.out.println(res.getInfo());
                        retres.setSame(res.isSame());
                        if (chkparam.isCheckDebug()) {
                            arg.shouldStop = true;
                        }
                        //retres.setInfo(res.getInfo());
                        //break;
                    }
                    rs1 = null;
                    rs2 = null;
                }
            } catch (SQLException ex) {
                // Nothing to do currently.
            } finally {
                DatabaseUtil.closeResultSet(rs1);
                DatabaseUtil.closeResultSet(rs2);
                DatabaseUtil.closeStatement(st1);
                DatabaseUtil.closeStatement(st2);
                DatabaseUtil.closeConnection(conn1);
                DatabaseUtil.closeConnection(conn2);
            }
        }
    }

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static boolean check_STableStream_TDEngine_Klustron(
        Statement st1, Statement st2, String stable_name,
        String name1, String name2,
        Map<String, List<String>> stablemap, TDEngineV2ParserParam param)
            throws SQLException, IOException, InterruptedException {
        List<String> subtbs = stablemap.get(stable_name);
        String[] tagcols = TDEngineHelperV2.getTagColumnNamesArray(st1, stable_name);
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, stable_name);
        boolean ret = true;
        TDEngineV2CheckParam chkparam = param.getCheckParam();
        int threads = chkparam.getThreadCount();
        LinkedList<String[]> subque = new LinkedList<String[]>();
        SubTableCheckThreadArg subarg = new SubTableCheckThreadArg(subque);
        LinkedList<String[]> streamq = new LinkedList<String[]>();
        SubTableCheckThreadArg streamarg = new SubTableCheckThreadArg(streamq);
        Thread[] thrs = new Thread[threads];
        CheckResult[] chkresarr = new CheckResult[threads];
        for (int i = 0; i < threads; i++) {
            CheckResult res = new CheckResult();
            thrs[i] = new SubTableCheckThread_TDEngineKlustron(
                              param, subarg, res, name1, name2, false);
            chkresarr[i] = res;
            thrs[i].start();
        }
        CheckResult streamres = new CheckResult();
        Thread streamthr = new SubTableCheckThread_TDEngineKlustron(
                                   param, streamarg, streamres, name1, name2, true);
        streamthr.start();
        // Set this currently, because TDEngine V2 does not support stream.
        int streamlimit = Integer.MAX_VALUE;
        for (String subtb: subtbs) {
            if(chkparam.isCheckDebug() && (subarg.shouldStop || streamarg.shouldStop)) {
                break;
            }
            String sql = String.format("select %s from %s", String.join(",", tagcols), subtb);
            if (chkparam.isSqlDebug()) {
                System.out.printf("sql:%s\n", sql);
            }
            ResultSet tmprs = DatabaseUtil.getResultSet(st1, sql);
            String cond = TDEngineHelperV2.generateWhere(tmprs, tagcols);
            tmprs.close();
            List<String> subcols = TDEngineHelperV2.getColumnNamesList(st1, subtb);
            String sql1 = null, sql2 = null;
            String timewhere = getTimeWhere(cols, chkparam.getStartTime(), chkparam.getEndTime());
            int cnt = DatabaseUtil.getRecordCount(st1, subtb);
            if (timewhere == null) {
                sql1 = String.format("select * from %s", subtb);
                sql2 = String.format("select %s from %s where %s order by %s",
                                        String.join(",", subcols), stable_name, cond, subcols.get(0));
            } else {
                sql1 = String.format("select * from %s where %s", subtb, timewhere);
                sql2 = String.format("select %s from %s where %s and %s order by %s",
                                        String.join(",", subcols), stable_name, timewhere, cond, subcols.get(0));
            }
            String[] items = new String[4];
            items[0] = subtb;
            items[1] = sql1;
            items[2] = stable_name;
            items[3] = sql2;
            if (cnt >= streamlimit) {
                streamq.addLast(items);
            } else {
                subque.addLast(items);
            }
        }
        subarg.setEOF(true);
        streamarg.setEOF(true);

        for (int i = 0; i < threads; i++) {
            ThreadUtil.joinThread(thrs[i]);
            if (!chkresarr[i].isSame()) {
                ret = false;
            }
        }
        ThreadUtil.joinThread(streamthr);
        if (!streamres.isSame()) {
            ret = false;
        }
        return ret;
    }

    public static boolean check_RegTableStream_TDEngine_Klustron(Statement st1,
            Statement st2, String table_name,
            String name1, String name2,
            TDEngineV2ParserParam param)
            throws SQLException, IOException, InterruptedException {
        boolean ret = true;
        TDEngineV2CheckParam chkparam = param.getCheckParam();
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1,
                                                                table_name);
        String timewhere = getTimeWhere(cols, chkparam.getStartTime(), chkparam.getEndTime());
        String sql1 = null, sql2 = null;
        if (timewhere == null) {
            sql1 = String.format("select * from %s", table_name);
            sql2 = String.format("select %s from %s order by %s",
                                    String.join(",", cols), table_name,
                                    cols.get(0));
        } else {
            sql1 = String.format("select * from %s where %s", table_name, timewhere);
            sql2 = String.format("select %s from %s where %s order by %s",
                                    String.join(",", cols), table_name, timewhere,
                                    cols.get(0));
        }
        if (chkparam.isSqlDebug()) {
            System.out.printf("sql1:%s\n", sql1);
            System.out.printf("sql2:%s\n", sql2);
        }
        ResultSet rs1 = DatabaseUtil.getResultSetStream(st1, sql1);
        ResultSet rs2 = DatabaseUtil.getResultSetStream(st2, sql2);
        CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1,
                              table_name, name1, rs2, table_name, name2, chkparam);
        if (!res.isSame()) {
            ret = false;
            System.out.println(res.getInfo());
        }
        if (rs1 != null) {
            DatabaseUtil.closeStatement(rs1.getStatement());
            DatabaseUtil.closeResultSet(rs1);
        }
        if (rs2 != null) {
            DatabaseUtil.closeStatement(rs2.getStatement());
            DatabaseUtil.closeResultSet(rs2);
        }
        return ret;
    }

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static void compare_STableStream_TDEngine_Klustron(
        Statement st1, Statement st2, String stable_name,
        String name1, String name2,
        Map<String, List<String>> stablemap, TDEngineV2ParserParam param)
            throws SQLException, IOException, InterruptedException {
        List<String> subtbs = stablemap.get(stable_name);
        TDEngineV2CheckParam chkparam = param.getCheckParam();
        String[] tagcols = TDEngineHelperV2.getTagColumnNamesArray(st1, stable_name);
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, stable_name);
        for (String subtb: subtbs) {
            if (chkparam.isCheckDebug()) {
                System.out.printf("checking table %s\n", subtb);
            }
            String sql = String.format("select %s from %s", String.join(",", tagcols), subtb);
            if (chkparam.isSqlDebug()) {
                System.out.printf("sql:%s\n", sql);
            }
            ResultSet tmprs = DatabaseUtil.getResultSet(st1, sql);
            String cond = TDEngineHelperV2.generateWhere(tmprs, tagcols);
            List<String> subcols = TDEngineHelperV2.getColumnNamesList(st1, subtb);
            String sql1 = null, sql2 = null;
            String timewhere = getTimeWhere(cols, chkparam.getStartTime(), chkparam.getEndTime());
            if (timewhere == null) {
                sql1 = String.format("select * from %s", subtb);
                sql2 = String.format("select %s from %s where %s order by %s",
                                        String.join(",", subcols), stable_name, cond, subcols.get(0));
            } else {
                sql1 = String.format("select * from %s where %s", subtb, timewhere);
                sql2 = String.format("select %s from %s where %s and %s order by %s",
                                        String.join(",", subcols), stable_name, timewhere, cond, subcols.get(0));
            }
            if (chkparam.isSqlDebug()) {
                System.out.printf("sql1:%s\n", sql1);
                System.out.printf("sql2:%s\n", sql2);
            }
            ResultSet rs1 = st1.executeQuery(sql1);
            ResultSet rs2 = st2.executeQuery(sql2);
            TDEngineHelperV2.compare_TDEngine_Klustron(rs1,
                          subtb, name1, rs2, stable_name, name2, chkparam);
            // chkparam.addToTotalMax(cnt);
        }
    }

    public static void compare_RegTableStream_TDEngine_Klustron(Statement st1,
            Statement st2, String table_name,
            String name1, String name2,
            TDEngineV2ParserParam param)
            throws SQLException, IOException, InterruptedException {
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1,
                                                                table_name);
        TDEngineV2CheckParam chkparam = param.getCheckParam();
        String timewhere = getTimeWhere(cols, chkparam.getStartTime(), chkparam.getEndTime());
        String sql1 = null, sql2 = null;
        if (timewhere == null) {
            sql1 = String.format("select * from %s", table_name);
            sql2 = String.format("select %s from %s order by %s",
                                    String.join(",", cols), table_name,
                                    cols.get(0));
        } else {
            sql1 = String.format("select * from %s where %s", table_name, timewhere);
            sql2 = String.format("select %s from %s where %s order by %s",
                                    String.join(",", cols), table_name, timewhere,
                                    cols.get(0));
        }
        ResultSet rs1 = DatabaseUtil.getResultSetStream(st1, sql1);
        ResultSet rs2 = DatabaseUtil.getResultSetStream(st2, sql2);
        TDEngineHelperV2.compare_TDEngine_Klustron(rs1,
                              table_name, name1, rs2, table_name, name2, chkparam);
        if (rs1 != null) {
            DatabaseUtil.closeStatement(rs1.getStatement());
            DatabaseUtil.closeResultSet(rs1);
        }
        if (rs2 != null) {
            DatabaseUtil.closeStatement(rs2.getStatement());
            DatabaseUtil.closeResultSet(rs2);
        }
        //chkparam.addToTotalMax(cnt);
    }

    private static String getCountSQL(String tbname, String stt, String ett, List<String> cols) {
        if (stt.equalsIgnoreCase("NULL") || ett.equalsIgnoreCase("NULL")) {
            return String.format("select count(*) from %s", tbname);
        } else {
            String fcol = cols.get(0);
            return String.format("select count(*) from %s where %s>='%s' and %s<='%s'",
                                 tbname, fcol, stt, fcol, ett);
        }
    }

     // Using stream is much faster than without using stream.
    public static boolean checkTablesNoCDC_Wrapper(Namespace argmap,
            String src, String dest
            ) throws Exception {
        TDEngineV2ParserParam param = TDEngineV2ParserParam.fromNamespace(argmap);
        ConnectParam td_conn_param = null, kl_conn_param = null;
        String name1 = null, name2 = null;
        if (src.equalsIgnoreCase("tdengine")) {
            td_conn_param = param.getSrcParam();
            kl_conn_param = param.getDestParam();
            name1 = "src";
            name2 = "dest";
        } else {
            td_conn_param = param.getDestParam();
            kl_conn_param = param.getSrcParam();
            name1 = "dest";
            name2 = "src";
        }
        Connection conn1 = TDEngineHelperV2.getTDEngineConnection(
                                                                  td_conn_param.getHost(),
                                                                  td_conn_param.getPort(),
                                                                  td_conn_param.getUser(),
                                                                  td_conn_param.getPassword(),
                                                                  td_conn_param.getDb());
        Connection conn2 = MysqlHelper.getMySQLConnection(
                                                          kl_conn_param.getHost(),
                                                          kl_conn_param.getPort(),
                                                          kl_conn_param.getUser(),
                                                          kl_conn_param.getPassword(),
                                                          kl_conn_param.getDb());
        Statement st1 = conn1.createStatement();
        Statement st2 = conn2.createStatement();
        List<String> reglist = new ArrayList<>();
        Map<String, List<String>> stablemap = new HashMap<>();
        TDEngineHelperV2.getTables(st1, reglist, stablemap);
        // System.out.printf("reglist:%s\n", reglist.toString());
        // System.out.printf("stablemap:%s\n", stablemap.toString());
        reglist.addAll(stablemap.keySet());
        boolean ret = true;
        String regex = param.getCheckParam().getTableFilter();
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        long tt1 = System.currentTimeMillis();
        // System.out.printf("check list:%s\n", reglist.toString());
        for (String tb : reglist) {
            if (tb.equalsIgnoreCase(param.getCdcParam().getCdcTable())) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            long t1 = System.currentTimeMillis();
            System.out.printf("checking table %s ...\n", tb);
            List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, tb);
            String sql = getCountSQL(tb, param.getCheckParam().getStartTime(),
                                     param.getCheckParam().getEndTime(), cols);
            int cnt1 = DatabaseUtil.getRecordCountUsingSQL(st1, sql);
            int cnt2 = DatabaseUtil.getRecordCountUsingSQL(st2, sql);
            System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            boolean res = true;
            if (stablemap.containsKey(tb)) {
                res = check_STableStream_TDEngine_Klustron(st1, st2, tb, name1, name2, stablemap, param);
            } else {
                res = check_RegTableStream_TDEngine_Klustron(st1, st2, tb, name1, name2, param);
            }
            if (res) {
                System.out.printf("[%s] records are same!\n", tb);
            }
            long t2 = System.currentTimeMillis();
            System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
            if (!res && param.getCheckParam().isCheckDebug()) {
                break;
            }
        }
        long tt2 = System.currentTimeMillis();
        System.out.printf("total time: %d seconds\n", (tt2-tt1)/1000);
        st1.close();
        st2.close();
        conn1.close();
        conn2.close();
        return ret;
    }

    // Using stream is much faster than without using stream.
   public static boolean compareTablesNoCDC_Wrapper(Namespace argmap,
                                                    String src, String dest) throws Exception {
       TDEngineV2ParserParam param = TDEngineV2ParserParam.fromNamespace(argmap);
       ConnectParam td_conn_param = null, kl_conn_param = null;
       String name1 = null, name2 = null;
       if (src.equalsIgnoreCase("tdengine")) {
           td_conn_param = param.getSrcParam();
           kl_conn_param = param.getDestParam();
           name1 = "src";
           name2 = "dest";
       } else {
           td_conn_param = param.getDestParam();
           kl_conn_param = param.getSrcParam();
           name1 = "dest";
           name2 = "src";
       }
       Connection conn1 = TDEngineHelperV2.getTDEngineConnection(
                                                                 td_conn_param.getHost(),
                                                                 td_conn_param.getPort(),
                                                                 td_conn_param.getUser(),
                                                                 td_conn_param.getPassword(),
                                                                 td_conn_param.getDb());
       Connection conn2 = MysqlHelper.getMySQLConnection(
                                                         kl_conn_param.getHost(),
                                                         kl_conn_param.getPort(),
                                                         kl_conn_param.getUser(),
                                                         kl_conn_param.getPassword(),
                                                         kl_conn_param.getDb());
       Statement st1 = conn1.createStatement();
       Statement st2 = conn2.createStatement();
       List<String> reglist = new ArrayList<>();
       Map<String, List<String>> stablemap = new HashMap<>();
       TDEngineHelperV2.getTables(st1, reglist, stablemap);
       reglist.addAll(stablemap.keySet());
       boolean ret = true;
       String regex = param.getCheckParam().getTableFilter();
       Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
       long tt1 = System.currentTimeMillis();
       for (String tb : reglist) {
           if (tb.equalsIgnoreCase(param.getCdcParam().getCdcTable())) {
               continue;
           }
           if (!pattern.matcher(tb).matches()) {
               continue;
           }
           List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, tb);
           String sql = getCountSQL(tb, param.getCheckParam().getStartTime(),
                                    param.getCheckParam().getEndTime(), cols);
           long t1 = System.currentTimeMillis();
           System.out.printf("checking stable %s ...\n", tb);
           int cnt1 = DatabaseUtil.getRecordCountUsingSQL(st1, sql);
           int cnt2 = DatabaseUtil.getRecordCountUsingSQL(st2, sql);
           System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
           if (cnt1 < 0 || cnt2 < 0) {
               continue;
           }
           if (stablemap.containsKey(tb)) {
               compare_STableStream_TDEngine_Klustron(st1, st2, tb, name1, name2, stablemap, param);
           } else {
               compare_RegTableStream_TDEngine_Klustron(st1, st2, tb, name1, name2, param);
           }
           long t2 = System.currentTimeMillis();
           System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
           if (param.getCheckParam().shouldStop()) {
               break;
           }
       }
       long tt2 = System.currentTimeMillis();
       System.out.printf("total time: %d seconds\n", (tt2-tt1)/1000);
       st1.close();
       st2.close();
       conn1.close();
       conn2.close();
       return ret;
   }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException {
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        CDCParam.setArgumentParser(parser, "192.168.0.15:19702", "192.168.0.21:6030", "tdengine", "device_shenzhen.meter_eu");
        ConnectParam.setArgumentParser(parser, "src", "klustron-test9", 6030, "root", "taosdata", "device_shenzhen");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.15", 19422, "abc", "abc", "device_shenzhen");
        parser.addArgument("--src").help("source").choices("tdengine", "klustron").required(true);
        parser.addArgument("--dest").help("destination").choices("tdengine", "klustron").required(true);
        TDEngineV2CheckParam.setArgumentParser(parser);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static boolean checkTablesNoCDC(Namespace argmap) throws Exception {
        String src = argmap.getString("src");
        String dest = argmap.getString("dest");
        if (src.equalsIgnoreCase(dest)) {
            throw new ArgumentParserException("src and dest can not be same!", null);
        }
        return checkTablesNoCDC_Wrapper(argmap, src, dest);
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("TDEngineV2DataChecker", args);
            // System.out.println(res);
            checkTablesNoCDC(res);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
