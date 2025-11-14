package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.regex.Pattern;

import com.klustron.db.CheckResult;
import com.klustron.db.DatabaseUtil;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class SQLServerDataChecker {

    public static CheckResult checkTableStream(Statement srcSt, Statement dstSt, String tb,
                                        CommonCheckParam param, boolean ismysql) throws Exception {
        return null;
    }

    public static void diffTables(Namespace argmap) throws Exception {
        boolean ismysql = argmap.getBoolean("ismysql");
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        ConnectParam srcParam = ConnectParam.fromNamespace(argmap, "src");
        ConnectParam dstParam = ConnectParam.fromNamespace(argmap, "dest");
        Connection srcConn = null, dstConn = null;
        Statement srcSt = null, dstSt = null;
        String srcType = "sqlserver", dstType = "postgres";
        if (ismysql) {
            dstType = "mysql";
        }
        boolean ret = true;
        CommonCheckParam param = CommonCheckParam.fromNamespace(argmap);
        srcConn = DatabaseUtil.getConnection(srcParam, srcType);
        srcSt = srcConn.createStatement();
        dstConn = DatabaseUtil.getConnection(dstParam, dstType);
        dstSt = srcConn.createStatement();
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
            int cnt1 = DatabaseUtil.getRecordCount(srcSt, tb);
            int cnt2 = DatabaseUtil.getRecordCount(dstSt, tb);
            if (cnt1 < 0 || cnt2 < 0) {
                continue;
            }
            CheckResult res = checkTableStream(srcSt, dstSt, tb, param, ismysql);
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

    }


    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        CDCParam.setArgumentParser(parser, "192.168.0.16:18001", "192.168.0.16:3306", "sqlserver", "testdb.*");
        ConnectParam.setArgumentParser(parser, "src", "192.168.0.18", 1433, "sa", "Kunlun1#", "testdb");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.15", 16432, "abc", "abc", "testdb");
        parser.addArgument("--ismysql").help("where the port is using mysql protocol").action(storeTrue());
        CommonCheckParam.setArgumentParser(parser);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("GetAllTypes", args);
            // System.out.println(res);

            //checkTablesNoCDC(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
