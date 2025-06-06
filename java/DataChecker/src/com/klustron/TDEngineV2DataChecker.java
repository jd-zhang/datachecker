package com.klustron;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.klustron.db.CheckResult;
import com.klustron.db.DatabaseUtil;
import com.klustron.db.DatabaseUtil.ResultSetWithTime;
import com.klustron.db.MysqlHelper;
import com.klustron.db.TDEngineHelperV2;
import com.klustron.db.ThreadUtil;
import com.klustron.db.TimeUtil;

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
        LinkedList<Object[]> joblist;
        boolean eof;
        boolean shouldStop;

        public SubTableCheckThreadArg(LinkedList<Object[]> lst) {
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

        public synchronized Object[] getJob() {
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
        LimitArg dupArg = null, reccntArg = null;
        private CheckResult retres = null;
        private boolean useStream = false;
        private String name1 = null, name2 = null;
        private ConnectParam connparam1 = null, connparam2 = null;
        private Connection conn1 = null, conn2 = null;
        private Statement st1 = null, st2 = null;
        private LongPair timepair;

        public SubTableCheckThread_TDEngineKlustron(
                TDEngineV2ParserParam param,
                LimitArg darg,
                LimitArg reccntArg,
                SubTableCheckThreadArg thrarg,
                CheckResult retres,
                String n1,
                String n2,
                ConnectParam cparam1,
                ConnectParam cparam2,
                LongPair pair,
                boolean usestream
                ) {
            super();
            this.arg = thrarg;
            this.param = param;
            this.dupArg = darg;
            this.reccntArg = reccntArg;
            this.retres = retres;
            this.name1 = n1;
            this.name2 = n2;
            this.connparam1 = cparam1;
            this.connparam2 = cparam2;
            this.timepair = pair;
            this.useStream = usestream;
            conn1 = TDEngineHelperV2.getTDEngineConnection(connparam1.getHost(), connparam1.getPort(),
                                                           connparam1.getUser(), connparam1.getPassword(),
                                                           connparam1.getDb());

            conn2 = MysqlHelper.getMySQLConnection(connparam2.getHost(), connparam2.getPort(),
                                                   connparam2.getUser(), connparam2.getPassword(),
                                                   connparam2.getDb());
            try {
                conn1.setReadOnly(true);
                st1 = conn1.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
                conn2.setReadOnly(true);
                st2 = conn2.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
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
                    Object[] items = arg.getJob();
                    if (items == null) {
                        if (arg.eof()) {
                            break;
                        } else {
                            ThreadUtil.sleep(200);
                            continue;
                        }
                    }
                    String subtb = (String)items[0];
                    String sql1 = (String)items[1];
                    String tbname = (String)items[2];
                    String sql2 = (String)items[3];
                    if (chkparam.isSqlDebug()) {
                        System.out.printf("checking sub table %s\n", subtb);
                        System.out.printf("sql1:%s\n", sql1);
                        System.out.printf("sql2:%s\n", sql2);
                    }
                    ResultSetWithTime res1 = null, res2 = null;
                    if (useStream) {
                        res1 = DatabaseUtil.getResultSetStreamWithTime(st1, sql1);
                        res2 = DatabaseUtil.getResultSetStreamWithTime(st2, sql2);
                    } else {
                        res1 = DatabaseUtil.getResultSetWithTime(st1, sql1);
                        res2 = DatabaseUtil.getResultSetWithTime(st2, sql2);
                    }
                    if (res1 != null) {
                        rs1 = res1.getResultSet();
                        timepair.incrFirstSync(res1.getMillis());
                    }
                    if (res2 != null) {
                        rs2 = res2.getResultSet();
                        timepair.incrSecondSync(res2.getMillis());
                    }
                    CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1,
                                                                               subtb,
                                                                               name1,
                                                                               rs2,
                                                                               tbname,
                                                                               name2,
                                                                               chkparam,
                                                                               this.dupArg);
                    reccntArg.incrCurrentSync(res.getNum());
                    if (!res.isSame()) {
                        System.out.printf("[%s] %s",
                                          TimeUtil.getCurrentTimeString(), res.getInfo());
                        retres.setSame(res.isSame());
                        if (chkparam.isCheckDebug()) {
                            arg.shouldStop = true;
                        }
                        //retres.setInfo(res.getInfo());
                        //break;
                    }
                    if (useStream) {
                        DatabaseUtil.closeStatement(rs1.getStatement());
                    }
                    DatabaseUtil.closeResultSet(rs1);
                    rs1 = null;
                    if (useStream) {
                        DatabaseUtil.closeStatement(rs2.getStatement());
                    }
                    DatabaseUtil.closeResultSet(rs2);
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
        ConnectParam cparam1, ConnectParam cparam2,
        Statement st1, Statement st2, String stable_name,
        String name1, String name2,
        Map<String, List<String>> stablemap,
        TDEngineV2ParserParam param,
        Map<String, Integer> pcfgMap,
        LimitArg reccntArg)
            throws SQLException, IOException, InterruptedException {
        // List<String> subtbs = stablemap.get(stable_name);
        List<String> subtbs = TDEngineHelperV2.getSubTableNamesUsingPrefix(st1, stable_name);
        String[] tagcols = TDEngineHelperV2.getTagColumnNamesArray(st1, stable_name);
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, stable_name);
        boolean ret = true;
        TDEngineV2CheckParam chkparam = param.getCheckParam();
        int threads = chkparam.getThreadCount();
        LinkedList<Object[]> subque = new LinkedList<Object[]>();
        SubTableCheckThreadArg subarg = new SubTableCheckThreadArg(subque);
        LinkedList<Object[]> streamq = new LinkedList<Object[]>();
        SubTableCheckThreadArg streamarg = new SubTableCheckThreadArg(streamq);
        Thread[] thrs = new Thread[threads];
        CheckResult[] chkresarr = new CheckResult[threads];
        LimitArg dupArg = new LimitArg(param.getCheckParam().getTableDupMax());
        LongPair timepair = new LongPair();
        ProgressBar pbar = null;
        if (pcfgMap.containsKey(stable_name)) {
            pbar = new ProgressBar(stable_name, pcfgMap.get(stable_name) , reccntArg, timepair);
            pbar.startProcessBar();
        }

        for (int i = 0; i < threads; i++) {
            CheckResult res = new CheckResult();
            thrs[i] = new SubTableCheckThread_TDEngineKlustron(
                              param, dupArg, reccntArg, subarg, res, name1,
                              name2, cparam1, cparam2, timepair, false);
            chkresarr[i] = res;
            thrs[i].start();
        }
        CheckResult streamres = new CheckResult();
        Thread streamthr = new SubTableCheckThread_TDEngineKlustron(
                                   param, dupArg, reccntArg, streamarg, streamres,
                                   name1, name2, cparam1, cparam2, timepair, true);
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
        if (pbar != null) {
            reccntArg.setEnough(true);
            pbar.stopProcessBar();
        }
        if (param.getCheckParam().isCheckDebug()) {
            System.out.printf("[%s] tdengine query time:%d, klustron query time:%d\n",
                              stable_name, timepair.getFirst(), timepair.getSecond());
        }
        return ret;
    }

    public static class SubTableCheckInmemThread_TDEngineKlustron extends Thread {
        // For String[], it is [subtb, sql1, table_name, sql2]
        private SubTableCheckThreadArg arg;
        private TDEngineV2ParserParam param = null;
        LimitArg dupArg = null, reccntArg = null;
        private CheckResult retres = null;
        private boolean useStream = false;
        private String name1 = null, name2 = null;
        private ConnectParam connparam1 = null;
        private Connection conn1 = null;
        private Statement st1 = null;
        private LongPair timepair;

        public SubTableCheckInmemThread_TDEngineKlustron(
                TDEngineV2ParserParam param,
                LimitArg reccntArg,
                SubTableCheckThreadArg thrarg,
                CheckResult retres,
                String n1,
                String n2,
                ConnectParam cparam1,
                LongPair pair,
                boolean usestream
                ) {
            super();
            this.arg = thrarg;
            this.param = param;
            this.reccntArg = reccntArg;
            this.retres = retres;
            this.name1 = n1;
            this.name2 = n2;
            this.connparam1 = cparam1;
            this.timepair = pair;
            this.useStream = usestream;
            conn1 = TDEngineHelperV2.getTDEngineConnection(connparam1.getHost(), connparam1.getPort(),
                                                           connparam1.getUser(), connparam1.getPassword(),
                                                           connparam1.getDb());
            try {
                conn1.setReadOnly(true);
                st1 = conn1.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
            } catch (SQLException ex) {
                // No operation.
            }
        }

        @Override
        public void run() {
            TDEngineV2CheckParam chkparam = param.getCheckParam();
            ResultSet rs1 = null;
            try {
                while (true) {
                    if (chkparam.isCheckDebug() && arg.shouldStop) {
                        break;
                    }
                    Object[] items = arg.getJob();
                    if (items == null) {
                        if (arg.eof()) {
                            break;
                        } else {
                            ThreadUtil.sleep(200);
                            continue;
                        }
                    }
                    String subtb = (String)items[0];
                    String sql1 = (String)items[1];
                    String tbname = (String)items[2];
                    Map<Timestamp, List<Object>> records = (Map<Timestamp, List<Object>>)items[3];
                    if (chkparam.isSqlDebug()) {
                        System.out.printf("checking sub table %s\n", subtb);
                        System.out.printf("sql1:%s\n", sql1);
                    }
                    ResultSetWithTime res1 = null;
                    if (useStream) {
                        res1 = DatabaseUtil.getResultSetStreamWithTime(st1, sql1);
                    } else {
                        res1 = DatabaseUtil.getResultSetWithTime(st1, sql1);
                    }
                    if (res1 != null) {
                        rs1 = res1.getResultSet();
                        timepair.incrFirstSync(res1.getMillis());
                    }
                    CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1,
                                                                               subtb,
                                                                               name1,
                                                                               records,
                                                                               tbname,
                                                                               name2,
                                                                               chkparam);
                    reccntArg.incrCurrentSync(res.getNum());
                    if (!res.isSame()) {
                        System.out.printf("[%s] %s",
                                          TimeUtil.getCurrentTimeString(), res.getInfo());
                        retres.setSame(res.isSame());
                        if (chkparam.isCheckDebug()) {
                            arg.shouldStop = true;
                        }
                        //retres.setInfo(res.getInfo());
                        //break;
                    }
                    if (useStream) {
                        DatabaseUtil.closeStatement(rs1.getStatement());
                    }
                    DatabaseUtil.closeResultSet(rs1);
                    rs1 = null;
                }
            } catch (SQLException ex) {
                // Nothing to do currently.
            } finally {
                DatabaseUtil.closeResultSet(rs1);
                DatabaseUtil.closeStatement(st1);
                DatabaseUtil.closeConnection(conn1);
            }
        }
    }

    public static boolean check_STableStream_TDEngine_Klustron_Inmem_MT(ConnectParam cparam1,
                                                                     ConnectParam cparam2,
                                                                     Statement st1,
                                                                     Statement st2,
                                                                     String stable_name,
                                                                     String name1,
                                                                     String name2,
                                                                     Map<String, List<String>> stablemap,
                                                                     TDEngineV2ParserParam param,
                                                                     Map<String, Integer> pcfgMap,
                                                                     LimitArg reccntArg)
        throws SQLException,
        IOException,
        InterruptedException {
        List<String> subtbs = TDEngineHelperV2.getSubTableNamesUsingPrefix(st1,
                                                                           stable_name);
        List<String> tagcols = TDEngineHelperV2.getTagColumnNamesList(st1,
                                                                      stable_name);
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1,
                                                                stable_name);
        TDEngineV2CheckParam chkparam = param.getCheckParam();
        String timewhere = getTimeWhere(cols, chkparam.getStartTime(),
                                        chkparam.getEndTime());
        LimitArg dupArg = new LimitArg(param.getCheckParam().getTableDupMax());
        String klsql = null;
        if (timewhere == null) {
            klsql = String.format("select %s from %s", String.join(",", cols),
                                  stable_name);
        } else {
            klsql = String.format("select %s from %s where %s",
                                  String.join(",", cols), stable_name,
                                  timewhere);
        }
        if (chkparam.isSqlDebug()) {
            System.out.printf("klustron sql:%s\n", klsql);
        }
        Map<String, Integer> typemap = TDEngineHelperV2.getColumnTypeMap(st1,
                                                                         stable_name);
        Map<List<Object>, Map<Timestamp, List<Object>>> records = TDEngineHelperV2.getResultAsMap(st2,
                                                                                                  klsql,
                                                                                                  typemap,
                                                                                                  cols,
                                                                                                  tagcols,
                                                                                                  new ArrayList<String>(),
                                                                                                  dupArg,
                                                                                                  name2,
                                                                                                  true);
        int threads = chkparam.getThreadCount();
        LinkedList<Object[]> subque = new LinkedList<Object[]>();
        SubTableCheckThreadArg subarg = new SubTableCheckThreadArg(subque);
        LinkedList<Object[]> streamq = new LinkedList<Object[]>();
        SubTableCheckThreadArg streamarg = new SubTableCheckThreadArg(streamq);
        Thread[] thrs = new Thread[threads];
        CheckResult[] chkresarr = new CheckResult[threads];
        LongPair timepair = new LongPair();
        ProgressBar pbar = null;
        if (pcfgMap.containsKey(stable_name)) {
            pbar = new ProgressBar(stable_name, pcfgMap.get(stable_name),
                                   reccntArg, timepair);
            pbar.startProcessBar();
        }
        for (int i = 0; i < threads; i++) {
            CheckResult res = new CheckResult();
            thrs[i] = new SubTableCheckInmemThread_TDEngineKlustron(
                              param, reccntArg, subarg, res, name1,
                              name2, cparam1, timepair, false);
            chkresarr[i] = res;
            thrs[i].start();
        }
        for (String subtb: subtbs) {
            String sql = String.format("select %s from %s", String.join(",", tagcols), subtb);
            if (chkparam.isSqlDebug()) {
                System.out.printf("sql:%s\n", sql);
            }
            ResultSet tmprs = DatabaseUtil.getResultSet(st1, sql);
            boolean hasrec = tmprs.next();
            if (!hasrec) {
                throw new RuntimeException("tmprs should has at least one record!");
            }
            Map<String, Integer> tmptypemap = DatabaseUtil.getColumnTypeMap(tmprs);
            List<Object> tagkey = TDEngineHelperV2.getValueListFromResultSet(tmprs,
                                      tagcols, null, tmptypemap, false);
//            if (chkparam.isCheckDebug()) {
//                System.out.printf("checking sub table:%s, tagkey:%s\n", subtb, tagkey.toString());
//            }
            tmprs.close();
            String sql1 = null;
            if (timewhere == null) {
                sql1 = String.format("select * from %s", subtb);
            } else {
                sql1 = String.format("select * from %s where %s", subtb, timewhere);
            }
            Object[] items = new Object[4];
            items[0] = subtb;
            items[1] = sql1;
            items[2] = stable_name;
            items[3] = records.get(tagkey);
            subque.addLast(items);
        }
        subarg.setEOF(true);
        streamarg.setEOF(true);
        boolean ret = true;
        for (int i = 0; i < threads; i++) {
            ThreadUtil.joinThread(thrs[i]);
            if (!chkresarr[i].isSame()) {
                ret = false;
            }
        }
        if (pbar != null) {
            reccntArg.setEnough(true);
            pbar.stopProcessBar();
        }
        if (param.getCheckParam().isCheckDebug()) {
            System.out.printf("[%s] tdengine query time:%d\n",
                              stable_name, timepair.getFirst());
        }
        return ret;
    }

    public static boolean check_STableStream_TDEngine_Klustron_Inmem(
         ConnectParam cparam1, ConnectParam cparam2,
         Statement st1, Statement st2, String stable_name,
         String name1, String name2,
        Map<String, List<String>> stablemap,
        TDEngineV2ParserParam param,
        Map<String, Integer> pcfgMap,
        LimitArg reccntArg) throws SQLException, IOException, InterruptedException {
        List<String> subtbs = TDEngineHelperV2.getSubTableNamesUsingPrefix(st1, stable_name);
        List<String> tagcols = TDEngineHelperV2.getTagColumnNamesList(st1, stable_name);
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, stable_name);
        TDEngineV2CheckParam chkparam = param.getCheckParam();
        LimitArg dupArg = new LimitArg(param.getCheckParam().getTableDupMax());
        String timewhere = getTimeWhere(cols, chkparam.getStartTime(), chkparam.getEndTime());
        String klsql = null;
        if (timewhere == null) {
            klsql = String.format("select %s from %s", String.join(",", cols), stable_name);
        } else {
            klsql = String.format("select %s from %s where %s", String.join(",", cols), stable_name, timewhere);
        }
        if (chkparam.isSqlDebug()) {
            System.out.printf("klustron sql:%s\n", klsql);
        }
        Map<String, Integer> typemap = TDEngineHelperV2.getColumnTypeMap(st1, stable_name);
        Map<List<Object>, Map<Timestamp, List<Object>>> records = TDEngineHelperV2.getResultAsMap(st2,
                 klsql, typemap, cols, tagcols, new ArrayList<String>(), dupArg, name2, true);
        CheckResult res = null;
        LongPair timepair = new LongPair();
        ProgressBar pbar = null;
        if (pcfgMap.containsKey(stable_name)) {
            pbar = new ProgressBar(stable_name, pcfgMap.get(stable_name) , reccntArg, timepair);
            pbar.startProcessBar();
        }
        for (String subtb: subtbs) {
            String sql = String.format("select %s from %s", String.join(",", tagcols), subtb);
            if (chkparam.isSqlDebug()) {
                System.out.printf("sql:%s\n", sql);
            }
            ResultSet tmprs = DatabaseUtil.getResultSet(st1, sql);
            boolean hasrec = tmprs.next();
            if (!hasrec) {
                throw new RuntimeException("tmprs should has at least one record!");
            }
            Map<String, Integer> tmptypemap = DatabaseUtil.getColumnTypeMap(tmprs);
            List<Object> tagkey = TDEngineHelperV2.getValueListFromResultSet(tmprs,
                                      tagcols, null, tmptypemap, false);
            if (chkparam.isCheckDebug()) {
                System.out.printf("checking sub table:%s, tagkey:%s\n", subtb, tagkey.toString());
            }
            tmprs.close();
            String sql1 = null;
            if (timewhere == null) {
                sql1 = String.format("select * from %s", subtb);
            } else {
                sql1 = String.format("select * from %s where %s", subtb, timewhere);
            }
            ResultSet rs = DatabaseUtil.getResultSet(st1, sql1);
            res =  TDEngineHelperV2.check_TDEngine_Klustron(rs, subtb, name1,
                                                            records.get(tagkey), stable_name, name2, chkparam);
            reccntArg.incrCurrentSync(res.getNum());
            if (!res.isSame()) {
                System.out.println(res.getInfo());
                break;
            }
        }
        if (pbar != null) {
            reccntArg.setEnough(true);
            pbar.stopProcessBar();
        }
        return res.isSame();
    }

    public static boolean check_RegTableStream_TDEngine_Klustron(Statement st1,
            Statement st2, String table_name,
            String name1, String name2,
            TDEngineV2ParserParam param,
            Map<String, Integer> pcfgMap,
            LimitArg reccntArg)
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
        // TDEngine v2 does not support stream.
        ResultSet rs1 = DatabaseUtil.getResultSet(st1, sql1);
        ResultSet rs2 = DatabaseUtil.getResultSetStream(st2, sql2);
        LimitArg dupArg = new LimitArg(chkparam.getTableDupMax());
        CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1,
                              table_name, name1, rs2, table_name, name2, chkparam, dupArg);
        if (!res.isSame()) {
            ret = false;
            System.out.println(res.getInfo());
        }
        if (rs1 != null) {
            DatabaseUtil.closeResultSet(rs1);
        }
        if (rs2 != null) {
            Statement rst2 = rs2.getStatement();
            DatabaseUtil.closeResultSet(rs2);
            DatabaseUtil.closeStatement(rst2);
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
        return;
    }

    public static void compare_RegTableStream_TDEngine_Klustron(Statement st1,
            Statement st2, String table_name,
            String name1, String name2,
            TDEngineV2ParserParam param)
            throws SQLException, IOException, InterruptedException {
        return;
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
        Statement st1 = conn1.createStatement();

        List<String> reglist = new ArrayList<>();
        Map<String, List<String>> stablemap = new HashMap<>();
        List<String> stables = TDEngineHelperV2.getSTableNames(st1);
        for (String stbname: stables) {
            stablemap.put(stbname, new ArrayList<>());
        }
        //TDEngineHelperV2.getTables(st1, reglist, stablemap);
        // if (param.getCheckParam().isCheckDebug()) {
        //    System.out.printf("regular tables:%d\n", reglist.size());
        //    for (Map.Entry<String,List<String>> ent: stablemap.entrySet()) {
        //        System.out.printf("sub tables in %s: %d\n", ent.getKey(), ent.getValue().size());
        //    }
        // }
        // System.out.printf("reglist:%s\n", reglist.toString());
        // System.out.printf("stablemap:%s\n", stablemap.toString());
        reglist.addAll(stablemap.keySet());
        boolean ret = true;
        String regex = param.getCheckParam().getTableFilter();
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        long tt1 = System.currentTimeMillis();
        // System.out.printf("check list:%s\n", reglist.toString());
        Map<String, Integer> pcfgMap = param.getCheckParam().getProcessConfigMap();
        int inmemlimit = argmap.getInt("inmem_limit");
        for (String tb : reglist) {
            if (tb.equalsIgnoreCase(param.getCdcParam().getCdcTable())) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            Connection conn2 = MysqlHelper.getMySQLConnection(
                                                              kl_conn_param.getHost(),
                                                              kl_conn_param.getPort(),
                                                              kl_conn_param.getUser(),
                                                              kl_conn_param.getPassword(),
                                                              kl_conn_param.getDb());
            Statement st2 = conn2.createStatement();
            long t1 = System.currentTimeMillis();
            System.out.printf("[%s] checking table %s ...\n",
                              TimeUtil.getCurrentTimeString(), tb);
            List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, tb);
            String sql = getCountSQL(tb, param.getCheckParam().getStartTime(),
                                     param.getCheckParam().getEndTime(), cols);
            int cnt1 = DatabaseUtil.getRecordCountUsingSQL(st1, sql);
            int cnt2 = DatabaseUtil.getRecordCountUsingSQL(st2, sql);
            System.out.printf("[%s][%s] records in source:%d, records in target:%d\n",
                              TimeUtil.getCurrentTimeString(), tb, cnt1, cnt2);
            if (cnt1 <= 0 || cnt2 <= 0) {
                DatabaseUtil.closeStatement(st2);
                DatabaseUtil.closeConnection(conn2);
                continue;
            }
            boolean res = true;
            LimitArg reccntArg = new LimitArg(cnt1, param.getCheckParam().isCheckDebug());
            if (stablemap.containsKey(tb)) {
                if(cnt1 <= inmemlimit) {
                    res = check_STableStream_TDEngine_Klustron_Inmem_MT(td_conn_param, kl_conn_param,
                                                           st1, st2, tb, name1, name2,
                                                           stablemap, param, pcfgMap,
                                                           reccntArg);
                } else {
                    res = check_STableStream_TDEngine_Klustron(td_conn_param, kl_conn_param,
                                                               st1, st2, tb, name1, name2,
                                                               stablemap, param, pcfgMap,
                                                               reccntArg);
                }
            } else {
                res = check_RegTableStream_TDEngine_Klustron(st1, st2, tb, name1,
                                                             name2,param, pcfgMap,
                                                             reccntArg);
            }
            if (res) {
                System.out.printf("[%s][%s] records are same!\n",
                                  TimeUtil.getCurrentTimeString(), tb);
            }
            long t2 = System.currentTimeMillis();
            DatabaseUtil.closeStatement(st2);
            DatabaseUtil.closeConnection(conn2);
            System.out.printf("[%s][%s] taking %d milliseconds\n",
                              TimeUtil.getCurrentTimeString(), tb, (t2-t1));
            if (!res && param.getCheckParam().isCheckDebug()) {
                break;
            }
        }
        long tt2 = System.currentTimeMillis();
        System.out.printf("[%s] total time: %d seconds\n",
                          TimeUtil.getCurrentTimeString(), (tt2-tt1)/1000);
        DatabaseUtil.closeStatement(st1);
        DatabaseUtil.closeConnection(conn1);

        return ret;
    }

    // Using stream is much faster than without using stream.
   public static boolean compareTablesNoCDC_Wrapper(Namespace argmap,
                                                    String src, String dest) throws Exception {
       return false;
   }

    public static boolean checkTablesNoCDC(Namespace argmap) throws Exception {
        String src = argmap.getString("src");
        String dest = argmap.getString("dest");
        if (src.equalsIgnoreCase(dest)) {
            throw new ArgumentParserException("src and dest can not be same!", null);
        }
        return checkTablesNoCDC_Wrapper(argmap, src, dest);
    }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException {
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        CDCParam.setArgumentParser(parser, "192.168.0.15:19702", "192.168.0.21:6030", "tdengine", "device_shenzhen.meter_eu");
        ConnectParam.setArgumentParser(parser, "src", "klustron-test9", 6030, "root", "taosdata", "device_shenzhen");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.15", 19422, "abc", "abc", "device_shenzhen");
        parser.addArgument("--src").help("source").choices("tdengine", "klustron").required(true);
        parser.addArgument("--dest").help("destination").choices("tdengine", "klustron").required(true);
        parser.addArgument("--inmem_limit").help("The limit for inmem comparison").type(Integer.class).setDefault(10000000);
        TDEngineV2CheckParam.setArgumentParser(parser);
        Namespace res = parser.parseArgs(args);
        return res;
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
