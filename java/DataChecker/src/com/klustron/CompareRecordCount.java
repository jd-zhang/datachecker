package com.klustron;

import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.MysqlHelper;
import com.klustron.db.OracleHelper;
import com.klustron.db.PostgresqlHelper;
import com.klustron.db.SqlServerHelper;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class CompareRecordCount {


    public static int getRecordCount(String dbtype, Statement st, String table) throws Exception {
        if (dbtype.equals("mysql")) {
            return MysqlHelper.getRecordCount(st, table);
        } else if(dbtype.equals("postgresql")) {
            return PostgresqlHelper.getRecordCount(st, table);
        } else if (dbtype.equals("sqlserver")) {
            return SqlServerHelper.getRecordCount(st, table);
        } else {
            return DatabaseUtil.getRecordCount(st, table);
        }
    }

    public static List<Object> getResList1(String dbtype, ConnectParam cp) throws Exception {
        List<Object> objList = new ArrayList<>();
        Connection conn = null;
        Statement st = null;
        List<String> names = null;
        String host = cp.getHost();
        int port = cp.getPort();
        String user = cp.getUser();
        String pass = cp.getPassword();
        String db = cp.getDb();
        if (dbtype.equals("mysql")) {
           conn = MysqlHelper.getMySQLConnection(host, port, user, pass, db);
           st = conn.createStatement();
           names = MysqlHelper.getTableNames(st);
        } else if(dbtype.equals("postgresql")) {
            conn = PostgresqlHelper.getConnection(host, port, user, pass, db);
            st = conn.createStatement();
            names = PostgresqlHelper.getTableNames(st);
        } else if (dbtype.equals("sqlserver")) {
            conn = SqlServerHelper.getConnection(host, port, user, pass, db);
            st = conn.createStatement();
            names = SqlServerHelper.getTableNames(st);
        } else if (dbtype.equals("oracle")) {
            conn = OracleHelper.getConnection(host, port, user, pass, db);
            st = conn.createStatement();
            // Not implement yet
        } else {
            throw new RuntimeException(String.format("database %s not supported yet"));
        }
        objList.add(conn);
        objList.add(st);
        objList.add(names);
        return objList;
    }

    public static void compareRecordCount(Namespace argmap) throws Exception {
        String src = argmap.getString("src");
        String dest = argmap.getString("dest");
        String regex = argmap.getString("table_filter");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        Connection srcCon = null, dstCon = null;
        Statement srcSt = null, dstSt = null;
        List<String> srcNames = null, dstNames = null;
        ConnectParam srcCParam = ConnectParam.fromNamespace(argmap, "src");
        ConnectParam dstCParam = ConnectParam.fromNamespace(argmap, "dest");
        List<Object> srcList = getResList1(src, srcCParam);
        List<Object> dstList = getResList1(dest, dstCParam);
        srcCon = (Connection) srcList.get(0);
        srcSt = (Statement) srcList.get(1);
        srcNames = (List<String>)srcList.get(2);
        dstCon = (Connection) dstList.get(0);
        dstSt = (Statement) dstList.get(1);
        dstNames = (List<String>)dstList.get(2);
        Map<String, Integer> srcMap = new HashMap<>();
        Map<String, Integer> dstMap = new HashMap<>();
        Set<String> names = new TreeSet<String>();
        for (String tb: srcNames) {
            names.add(tb.toLowerCase());
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            //System.out.printf("checking %s on src\n", tb);
            int cnt = getRecordCount(src, srcSt, tb);
            srcMap.put(tb.toLowerCase(), cnt);
        }
        for (String tb: dstNames) {
            names.add(tb.toLowerCase());
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            //System.out.printf("checking %s on dest\n", tb);
            int cnt = getRecordCount(dest, dstSt, tb);
            dstMap.put(tb.toLowerCase(), cnt);
        }
        for (String tb:names) {
            int srcCnt = srcMap.getOrDefault(tb, -1);
            int dstCnt = dstMap.getOrDefault(tb, -1);
            System.out.printf("%s  src:%d, dest:%s\n", tb, srcCnt, dstCnt);
        }
        srcSt.close();
        dstSt.close();
        srcCon.close();
        dstCon.close();
    }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        parser.addArgument("--src").help("source").choices("mysql", "postgresql",
                                                           "sqlserver", "oracle").required(true);
        parser.addArgument("--dest").help("destination").choices("mysql", "postgresql",
                                                                 "sqlserver", "oracle").required(true);
        ConnectParam.setArgumentParser(parser, "src", "192.168.0.18", 1433, "sa", "Kunlun1#", "testdb");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.125", 19311, "abc", "abc", "postgres");
        parser.addArgument("--table_filter").help("tables for check, use regular expression").setDefault(".*");
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("CompareRecordCount", args);
            // System.out.println(res);
            compareRecordCount(res);
            //checkTablesNoCDC(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
