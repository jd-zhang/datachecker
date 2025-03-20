package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.MysqlHelper;
import com.klustron.db.SqlResultComparator;
import com.klustron.db.TDEngineHelperV2;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class TDEngineDataChecker {

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static SqlResultComparator.CheckResult checkTableStream_TDEngine_Klustron(
        Statement st1, Statement st2, String table_name, String start, String end)
            throws SQLException, IOException, InterruptedException {
        Connection conn1 = st1.getConnection();
        List<String> colnames1 = TDEngineHelperV2.getColumnNames(conn1, table_name);
        String fcol = colnames1.get(0);
        String collist = String.join(",", colnames1);
        String sqlstr = String.format("select %s from %s where %s >= '%s' and %s <= '%s' order by %s",
                                      collist, table_name,
                                      fcol, start, fcol, end, collist);
        System.out.printf("Query: %s\n", sqlstr);
        ResultSet rs1 = st1.executeQuery(sqlstr);
        ResultSet rs2 = st2.executeQuery(sqlstr);
        SqlResultComparator.CheckResult res = SqlResultComparator.check_TDEngine_Klustron(rs1, rs2, null);
        rs1.close();
        rs2.close();
        return res;
    }

    // This use stream to read records, it is much faster.
    // it takes 225 seconds to compare 64 million records.
    public static SqlResultComparator.CheckResult compareTableStream_Klustron_TDEngine(
        Statement st1, Statement st2, String table_name, String start, String end)
            throws SQLException, IOException, InterruptedException {
        return null;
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
        List<String> tables = TDEngineHelperV2.getSTableNames(conn1);
        boolean ret = true;
        long tt1 = System.currentTimeMillis();
        for (String tb : tables) {
            long t1 = System.currentTimeMillis();
            System.out.printf("checking table %s ...\n", tb);
            // int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            // int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            // System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            SqlResultComparator.CheckResult res = checkTableStream_TDEngine_Klustron(
                                                      st1, st2, tb, argmap.getString("start"),
                                                      argmap.getString("end"));
            if (!res.isSame()) {
                ret = false;
            }
            System.out.printf("[%s] %s\n", tb, res.getInfo());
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
    public static boolean compareTablesNoCDC_KlustronToTDEngine(Namespace argmap) throws Exception {
        Connection conn1 = MysqlHelper.getMySQLConnection(
               argmap.getString("src_host"), argmap.getInt("src_port"),
               argmap.getString("src_user"), argmap.getString("src_pass"),
               argmap.getString("src_db"));
        Connection conn2 = TDEngineHelperV2.getTDEngineConnection(
               argmap.getString("dest_host"), argmap.getInt("dest_port"),
               argmap.getString("dest_user"), argmap.getString("dest_pass"),
               argmap.getString("dest_db"));
        Statement st1 = conn1.createStatement();
        Statement st2 = conn2.createStatement();
        List<String> tables = MysqlHelper.getTableNames(st1);
        boolean ret = true;
        long tt1 = System.currentTimeMillis();
        for (String tb : tables) {
            long t1 = System.currentTimeMillis();
            System.out.printf("checking table %s ...\n", tb);
            int cnt1 = DatabaseUtil.getRecordCount(st1, tb);
            int cnt2 = DatabaseUtil.getRecordCount(st2, tb);
            System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            SqlResultComparator.CheckResult res = compareTableStream_Klustron_TDEngine(st1,
                              st2, tb, argmap.getString("start"), argmap.getString("end"));
            if (!res.isSame()) {
                ret = false;
            }
            System.out.printf("[%s] %s\n", tb, res.getInfo());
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

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.");
        parser.addArgument("--cdc").help("cdc addresses").setDefault("192.168.0.16:18001");
        parser.addArgument("--metadbs").help("meta addresses").setDefault("192.168.0.16:6030");
        parser.addArgument("--job_name").help("job name").setDefault("tdengine");
        parser.addArgument("--dump_tables").help("tables to dump").setDefault("cdcdb.*");
        parser.addArgument("--src_host").help("source host/ip").setDefault("klustron-test9");
        parser.addArgument("--src_port").help("source port")
            .type(Integer.class).setDefault(6030);
        parser.addArgument("--src_user").help("source user").setDefault("root");
        parser.addArgument("--src_pass").help("source password").setDefault("taosdata");
        parser.addArgument("--src_db").help("source database name").setDefault("device_shenzhen");
        parser.addArgument("--dest_host").help("destination host/ip").setDefault("192.168.0.21");
        parser.addArgument("--dest_port").help("destination port(MySQL protocol)")
            .type(Integer.class).setDefault(47002);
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
        parser.addArgument("--start").help("start time").required(true);
        parser.addArgument("--end").help("end time").required(true);

        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static boolean compareTablesNoCDC(Namespace argmap) throws Exception {
        String src = argmap.getString("src");
        String dest = argmap.getString("dest");
        if (src.equalsIgnoreCase(dest)) {
            throw new ArgumentParserException("src and dest can not be same!", null);
        }
        if (src.equalsIgnoreCase("tdengine")) {
            return compareTablesNoCDC_TDEngineToKlustron(argmap);
        } else {
            return compareTablesNoCDC_KlustronToTDEngine(argmap);
        }
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("TDEngineDataChecker", args);
            // System.out.println(res);
            compareTablesNoCDC(res);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
