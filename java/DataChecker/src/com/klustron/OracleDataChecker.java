package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.klustron.db.CheckResult;
import com.klustron.db.DatabaseUtil;
import com.klustron.db.SqlResultComparator;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class OracleDataChecker {

    public static CheckResult checkTableStream(Statement srcSt,
                                               Map<String, String> srcPmap,
                                               Statement dstSt,
                                               Map<String, String> dstPmap,
                                               String tb,
                                               CommonCheckParam param,
                                               boolean ismysql)
                                                       throws Exception {
        String srcType = "oracle", dstType="postgresql";
        if (ismysql) {
            dstType = "mysql";
        }
        List<String> pkeys = DatabaseUtil.getPrimaryKeys(srcSt, srcPmap, tb);
        List<String> ukeys = DatabaseUtil.getUniqueKeys(srcSt, srcPmap, tb);
        List<String> fields = DatabaseUtil.getColumnNameList(srcSt, tb, srcType);
        System.out.printf("pkeys:%s ukeys:%s\n", pkeys.toString(), ukeys.toString());
        String sql1 = DatabaseUtil.genFetchAllSql(srcType, tb, fields, pkeys, ukeys);
        String sql2 = DatabaseUtil.genFetchAllSql(dstType, tb, fields, pkeys, ukeys);
        System.out.printf("sql1:%s\n", sql1);
        System.out.printf("sql2:%s\n", sql2);
        ResultSet rs1 = DatabaseUtil.getResultSetStream(srcSt, sql1, 1000);
        ResultSet rs2 = null;
        if (ismysql) {
            rs2 = DatabaseUtil.getResultSetStream(dstSt, sql2);
        } else {
            rs2 = DatabaseUtil.getResultSetStream(dstSt, sql2, 1000);
        }
        return SqlResultComparator.check_Oracle_Klustron(rs1, rs2, param);
    }

    public static void diffTables(Namespace argmap) throws Exception {
        boolean ismysql = argmap.getBoolean("ismysql");
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE |
                                          Pattern.CASE_INSENSITIVE);
        ConnectParam srcParam = ConnectParam.fromNamespace(argmap, "src");
        ConnectParam dstParam = ConnectParam.fromNamespace(argmap, "dest");
        Connection srcConn = null, dstConn = null;
        Statement srcSt = null, dstSt = null;
        String srcType = "oracle", dstType = "postgres";
        Map<String, String> srcPmap = new HashMap<>(), dstPmap = new HashMap<>();
        srcPmap.put("schema", srcParam.getUser().toUpperCase());
        if (ismysql) {
            dstType = "mysql";
            dstPmap.put("catalog", dstParam.getDb());
        } else {
            dstPmap.put("schema", argmap.getString("schema"));
        }
        CommonCheckParam param = CommonCheckParam.fromNamespace(argmap);
        srcConn = DatabaseUtil.getConnection(srcParam, srcType);
        srcSt = srcConn.createStatement();
        dstConn = DatabaseUtil.getConnection(dstParam, dstType);
        dstSt = dstConn.createStatement();
        dstConn.setAutoCommit(false);
        List<String> names = DatabaseUtil.getTableNamesList(srcSt, srcType);
        for (String tb : names) {
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            long t1 = System.currentTimeMillis();
            if (param.isCheckDebug()) {
                System.out.printf("checking table %s ...\n", tb);
            }
            int cnt1 = DatabaseUtil.getRecordCount(srcSt, tb, srcType);
            int cnt2 = DatabaseUtil.getRecordCount(dstSt, tb, dstType);
            if (param.isCheckDebug() || cnt1 < 0 || cnt2 < 0) {
                System.out.printf("[%s] records in source:%d, records in target:%d\n", tb, cnt1, cnt2);
            }
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }

            CheckResult res = checkTableStream(srcSt, srcPmap, dstSt, dstPmap, tb, param, ismysql);
            if (res != null) {
                if (!res.isSame()) {
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                } else if (param.isCheckDebug()) {
                    System.out.printf("[%s] %s\n", tb, res.getInfo());
                }
            }
            long t2 = System.currentTimeMillis();
            if (param.isCheckDebug()) {
                System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
            }
        }
    }

    public static Namespace parseArgs(String prog, String[] args)
            throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        CDCParam.setArgumentParser(parser, "192.168.0.16:18001", "192.168.0.16:3306", "oracle", "testdb.*");
        ConnectParam.setArgumentParser(parser, "src", "192.168.0.18", 1521, "testuser", "Kunlun1#", "TESTDB");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.15", 17432, "abc", "abc", "testdb");
        parser.addArgument("--ismysql").help("where the port is using mysql protocol").action(storeTrue());
        parser.addArgument("--schema").help("the schema, used for postgresql").setDefault("public");
        CommonCheckParam.setArgumentParser(parser);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("OracleDataChecker", args);
            // System.out.println(res);
            diffTables(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
