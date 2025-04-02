package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.klustron.db.CheckResult;
import com.klustron.db.DatabaseUtil;
import com.klustron.db.MysqlHelper;
import com.klustron.db.TDEngineHelperV2;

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

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static boolean check_STableStream_TDEngine_Klustron(
        Statement st1, Statement st2, String stable_name,
        Map<String, List<String>> stablemap, TDEngineV2CheckParam param)
            throws SQLException, IOException, InterruptedException {
        List<String> subtbs = stablemap.get(stable_name);
        String[] tagcols = TDEngineHelperV2.getTagColumnNamesArray(st1, stable_name);
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, stable_name);
        boolean ret = true;
        for (String subtb: subtbs) {
            if (param.isCheckDebug()) {
                System.out.printf("checking table %s\n", subtb);
            }
            String sql = String.format("select %s from %s", String.join(",", tagcols), subtb);
            if (param.isSqlDebug()) {
                System.out.printf("sql:%s\n", sql);
            }
            ResultSet tmprs = DatabaseUtil.getResultSet(st1, sql);
            String cond = TDEngineHelperV2.generateWhere(tmprs, tagcols);
            tmprs.close();
            List<String> subcols = TDEngineHelperV2.getColumnNamesList(st1, subtb);
            String sql1 = null, sql2 = null;
            String timewhere = getTimeWhere(cols, param.getStartTime(), param.getEndTime());
            if (timewhere == null) {
                sql1 = String.format("select * from %s", subtb);
                sql2 = String.format("select %s from %s where %s order by %s",
                                        String.join(",", subcols), stable_name, cond, subcols.get(0));
            } else {
                sql1 = String.format("select * from %s where %s", subtb, timewhere);
                sql2 = String.format("select %s from %s where %s and %s order by %s",
                                        String.join(",", subcols), stable_name, timewhere, cond, subcols.get(0));
            }
            if (param.isSqlDebug()) {
                System.out.printf("sql1:%s\n", sql1);
                System.out.printf("sql2:%s\n", sql2);
            }
            ResultSet rs1 = st1.executeQuery(sql1);
            ResultSet rs2 = st2.executeQuery(sql2);
            CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1, subtb, rs2, stable_name, param);
            if (!res.isSame()) {
                ret = false;
                System.out.println(res.getInfo());
                break; // just for debugging.
            }
        }
        return ret;
    }

    public static boolean check_RegTableStream_TDEngine_Klustron(Statement st1,
            Statement st2, String table_name, TDEngineV2CheckParam param)
            throws SQLException, IOException, InterruptedException {
        boolean ret = true;
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1,
                                                                table_name);
        String timewhere = getTimeWhere(cols, param.getStartTime(), param.getEndTime());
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
        if (param.isSqlDebug()) {
            System.out.printf("sql1:%s\n", sql1);
            System.out.printf("sql2:%s\n", sql2);
        }
        ResultSet rs1 = st1.executeQuery(sql1);
        ResultSet rs2 = st2.executeQuery(sql2);
        CheckResult res = TDEngineHelperV2.check_TDEngine_Klustron(rs1,
                              table_name, rs2, table_name, param);
        if (!res.isSame()) {
            ret = false;
            System.out.println(res.getInfo());
        }
        return ret;
    }

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static void compare_STableStream_TDEngine_Klustron(
        Statement st1, Statement st2, String stable_name,
        Map<String, List<String>> stablemap, TDEngineV2CheckParam param)
            throws SQLException, IOException, InterruptedException {
        List<String> subtbs = stablemap.get(stable_name);
        String[] tagcols = TDEngineHelperV2.getTagColumnNamesArray(st1, stable_name);
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, stable_name);
        for (String subtb: subtbs) {
            if (param.isCheckDebug()) {
                System.out.printf("checking table %s\n", subtb);
            }
            String sql = String.format("select %s from %s", String.join(",", tagcols), subtb);
            if (param.isSqlDebug()) {
                System.out.printf("sql:%s\n", sql);
            }
            ResultSet tmprs = DatabaseUtil.getResultSet(st1, sql);
            String cond = TDEngineHelperV2.generateWhere(tmprs, tagcols);
            List<String> subcols = TDEngineHelperV2.getColumnNamesList(st1, subtb);
            String sql1 = null, sql2 = null;
            String timewhere = getTimeWhere(cols, param.getStartTime(), param.getEndTime());
            if (timewhere == null) {
                sql1 = String.format("select * from %s", subtb);
                sql2 = String.format("select %s from %s where %s order by %s",
                                        String.join(",", subcols), stable_name, cond, subcols.get(0));
            } else {
                sql1 = String.format("select * from %s where %s", subtb, timewhere);
                sql2 = String.format("select %s from %s where %s and %s order by %s",
                                        String.join(",", subcols), stable_name, timewhere, cond, subcols.get(0));
            }
            if (param.isSqlDebug()) {
                System.out.printf("sql1:%s\n", sql1);
                System.out.printf("sql2:%s\n", sql2);
            }
            ResultSet rs1 = st1.executeQuery(sql1);
            ResultSet rs2 = st2.executeQuery(sql2);
            int cnt = TDEngineHelperV2.compare_TDEngine_Klustron(rs1,
                          subtb, rs2, stable_name, param);
            param.addToTotalMax(cnt);
        }
    }

    public static void compare_RegTableStream_TDEngine_Klustron(Statement st1,
            Statement st2, String table_name, TDEngineV2CheckParam param)
            throws SQLException, IOException, InterruptedException {
        List<String> cols = TDEngineHelperV2.getColumnNamesList(st1,
                                                                table_name);
        String timewhere = getTimeWhere(cols, param.getStartTime(), param.getEndTime());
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
        ResultSet rs1 = st1.executeQuery(sql1);
        ResultSet rs2 = st2.executeQuery(sql2);
        int cnt = TDEngineHelperV2.compare_TDEngine_Klustron(rs1,
                              table_name, rs2, table_name, param);
        param.addToTotalMax(cnt);
    }

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static CheckResult checkTableStream_Klustron_TDEngine(
        Statement st1, Statement st2, String table_name, TDEngineV2CheckParam param)
            throws SQLException, IOException, InterruptedException {
        return null;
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
    public static boolean checkTablesNoCDC_TDEngineToKlustron(Namespace argmap) throws Exception {
        Connection conn1 = TDEngineHelperV2.getTDEngineConnection(
               argmap.getString("src_host"), argmap.getInt("src_port"),
               argmap.getString("src_user"), argmap.getString("src_pass"),
               argmap.getString("src_db"));
        Connection conn2 = MysqlHelper.getMySQLConnection(
               argmap.getString("dest_host"), argmap.getInt("dest_port"),
               argmap.getString("dest_user"), argmap.getString("dest_pass"),
               argmap.getString("dest_db"));
        Statement st1 = conn1.createStatement();
        Statement st2 = conn2.createStatement();
        List<String> reglist = new ArrayList<>();
        Map<String, List<String>> stablemap = new HashMap<>();
        TDEngineHelperV2.getTables(st1, reglist, stablemap);
        // System.out.printf("reglist:%s\n", reglist.toString());
        // System.out.printf("stablemap:%s\n", stablemap.toString());
        reglist.addAll(stablemap.keySet());
        boolean ret = true;
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        long tt1 = System.currentTimeMillis();
        TDEngineV2CheckParam param = TDEngineV2CheckParam.fromNamespace(argmap);
        // System.out.printf("check list:%s\n", reglist.toString());
        for (String tb : reglist) {
            if (tb.equalsIgnoreCase(argmap.getString("cdctable"))) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            long t1 = System.currentTimeMillis();
            System.out.printf("checking table %s ...\n", tb);
            List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, tb);
            String sql = getCountSQL(tb, param.getStartTime(), param.getEndTime(), cols);
            int cnt1 = DatabaseUtil.getRecordCountUsingSQL(st1, sql);
            int cnt2 = DatabaseUtil.getRecordCountUsingSQL(st2, sql);
            System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            boolean res = true;
            if (stablemap.containsKey(tb)) {
                res = check_STableStream_TDEngine_Klustron(st1, st2, tb, stablemap, param);
            } else {
                res = check_RegTableStream_TDEngine_Klustron(st1, st2, tb, param);
            }
            if (res) {
                System.out.printf("[%s] records are same!\n", tb);
            }
            long t2 = System.currentTimeMillis();
            System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
            if (!res) { // for debugging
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
   public static boolean compareTablesNoCDC_TDEngineToKlustron(Namespace argmap) throws Exception {
       Connection conn1 = TDEngineHelperV2.getTDEngineConnection(
              argmap.getString("src_host"), argmap.getInt("src_port"),
              argmap.getString("src_user"), argmap.getString("src_pass"),
              argmap.getString("src_db"));
       Connection conn2 = MysqlHelper.getMySQLConnection(
              argmap.getString("dest_host"), argmap.getInt("dest_port"),
              argmap.getString("dest_user"), argmap.getString("dest_pass"),
              argmap.getString("dest_db"));
       Statement st1 = conn1.createStatement();
       Statement st2 = conn2.createStatement();
       List<String> reglist = new ArrayList<>();
       Map<String, List<String>> stablemap = new HashMap<>();
       TDEngineHelperV2.getTables(st1, reglist, stablemap);
       reglist.addAll(stablemap.keySet());
       boolean ret = true;
       String regex = argmap.getString("table_filter");
       Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
       long tt1 = System.currentTimeMillis();
       TDEngineV2CheckParam param = TDEngineV2CheckParam.fromNamespace(argmap);
       for (String tb : reglist) {
           if (tb.equalsIgnoreCase(argmap.getString("cdctable"))) {
               continue;
           }
           if (!pattern.matcher(tb).matches()) {
               continue;
           }
           List<String> cols = TDEngineHelperV2.getColumnNamesList(st1, tb);
           String sql = getCountSQL(tb, param.getStartTime(), param.getEndTime(), cols);
           long t1 = System.currentTimeMillis();
           System.out.printf("checking stable %s ...\n", tb);
           int cnt1 = DatabaseUtil.getRecordCountUsingSQL(st1, sql);
           int cnt2 = DatabaseUtil.getRecordCountUsingSQL(st2, sql);
           System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
           if (cnt1 < 0 || cnt2 < 0) {
               continue;
           }
           if (stablemap.containsKey(tb)) {
               compare_STableStream_TDEngine_Klustron(st1, st2, tb, stablemap, param);
           } else {
               compare_RegTableStream_TDEngine_Klustron(st1, st2, tb, param);
           }
           long t2 = System.currentTimeMillis();
           System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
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
    public static boolean ckeckTablesNoCDC_KlustronToTDEngine(Namespace argmap) throws Exception {
        return false;
    }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        parser.addArgument("--cdc").help("cdc addresses").setDefault("192.168.0.15:19702");
        parser.addArgument("--metadbs").help("meta addresses").setDefault("192.168.0.21:6030");
        parser.addArgument("--job_name").help("job name").setDefault("tdengine");
        parser.addArgument("--dump_tables").help("tables to dump").setDefault("device_shenzhen.meter_eu");
        parser.addArgument("--cdctable").help("the cdc dump state table name").setDefault("kunlun_cdc_dump_state");
        parser.addArgument("--src_host").help("source host/ip").setDefault("klustron-test9");
        parser.addArgument("--src_port").help("source port")
            .type(Integer.class).setDefault(6030);
        parser.addArgument("--src_user").help("source user").setDefault("root");
        parser.addArgument("--src_pass").help("source password").setDefault("taosdata");
        parser.addArgument("--src_db").help("source database name").setDefault("device_shenzhen");
        parser.addArgument("--dest_host").help("destination host/ip").setDefault("192.168.0.15");
        parser.addArgument("--dest_port").help("destination port(MySQL protocol)")
            .type(Integer.class).setDefault(19422);
        parser.addArgument("--dest_user").help("destination user").setDefault("abc");
        parser.addArgument("--dest_pass").help("destination password").setDefault("abc");
        parser.addArgument("--dest_db").help("klustron database name").setDefault("device_shenzhen");
        parser.addArgument("--src").help("source").choices("tdengine", "klustron").required(true);
        parser.addArgument("--dest").help("destination").choices("tdengine", "klustron").required(true);
        parser.addArgument("--threads").help("max threads used for comparison")
        .type(Integer.class).setDefault(4);
        parser.addArgument("--skipcdc").help("whether to skip cdc").action(storeTrue());
        parser.addArgument("--debug").help("whether to turn on all debug").action(storeTrue());
        parser.addArgument("--cdcdebug").help("whether to turn on cdc operation debug").action(storeTrue());
        parser.addArgument("--checkdebug").help("whether to turn on check operation debug").action(storeTrue());
        parser.addArgument("--sqldebug").help("whether to turn on check sql debug").action(storeTrue());
        parser.addArgument("--stop_on_first").help("whether to turn on check operation debug").action(storeTrue());
        parser.addArgument("--start_time").help("start time(inclusive)").setDefault("NULL");
        parser.addArgument("--end_time").help("end time(inclusive)").setDefault("NULL");
        parser.addArgument("--batch_count").help("The records checked in a batch").type(Integer.class).setDefault(-1);
        parser.addArgument("--batch_interval").help("The interval between batches").type(Integer.class).setDefault(-1);
        parser.addArgument("--table_diff_max").help("Max different records shown for a table").type(Integer.class).setDefault(10);
        parser.addArgument("--total_diff_max").help("Max different records shown in total").type(Integer.class).setDefault(100);
        parser.addArgument("--table_filter").help("tables for check, use regular expression").setDefault(".*");
        parser.addArgument("--double_precision").help("The double precision").type(Integer.class).setDefault(15);

        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static boolean checkTablesNoCDC(Namespace argmap) throws Exception {
        String src = argmap.getString("src");
        String dest = argmap.getString("dest");
        if (src.equalsIgnoreCase(dest)) {
            throw new ArgumentParserException("src and dest can not be same!", null);
        }
        if (src.equalsIgnoreCase("tdengine")) {
            return checkTablesNoCDC_TDEngineToKlustron(argmap);
        } else {
            return ckeckTablesNoCDC_KlustronToTDEngine(argmap);
        }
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
