package com.klustron;

import static net.sourceforge.argparse4j.impl.Arguments.storeTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

public class GetAllTypes {

    public static String[] getColumTypes(String dbtype, Statement st, String table) throws Exception {
        String sql = String.format("select * from %s where 1=0", table);
        if (dbtype.equals("mysql")) {
            sql = String.format("select * from `%s` where 1=0", table);
        } else if(dbtype.equals("postgresql")) {
            sql = String.format("select * from \"%s\" where 1=0", table);
        } else if (dbtype.equals("sqlserver")) {
            sql = String.format("select * from \"%s\" where 1=0", table);
        }
        ResultSet rs = st.executeQuery(sql);
        String[] names = DatabaseUtil.getColumnTypeNamesArray(rs);
        rs.close();
        return names;
    }

    public static List<Object> getHandleAndTables(String dbtype, ConnectParam cp) throws Exception {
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

    public static void getAllTypes(Namespace argmap) throws Exception {
        String dbtype = argmap.getString("dbtype");
        String regex = argmap.getString("table_filter");
        boolean showdetail = argmap.getBoolean("detail");
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        Connection con = null;
        Statement st = null;
        List<String> names = null;
        ConnectParam cParam = ConnectParam.fromNamespace(argmap, "");
        List<Object> srcList = getHandleAndTables(dbtype, cParam);
        con = (Connection) srcList.get(0);
        st = (Statement) srcList.get(1);
        names = (List<String>)srcList.get(2);
        Set<String> fset = new HashSet<String>();
        for (String tb : names) {
            String[] ftypes = getColumTypes(dbtype, st, tb);
            if (showdetail) {
                System.out.printf("%s: %s\n", tb, Arrays.toString(ftypes));
            }
            for (String f : ftypes) {
                fset.add(f);
            }
        }
        st.close();
        con.close();
        System.out.printf("all types:%s\n", fset.toString());
    }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        ConnectParam.setArgumentParser(parser, "",
             "192.168.1.119", 1433, "sifang", "xe29xfz4dkV3pH7F3ptu!", "cimforce_xunsheng");
        parser.addArgument("--dbtype").help("source").choices("mysql",
            "postgresql","sqlserver", "oracle").required(true);
        parser.addArgument("--table_filter").help("tables for check, use regular expression").setDefault(".*");
        parser.addArgument("--detail").help("whether to display for each table").action(storeTrue());
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("GetAllTypes", args);
            // System.out.println(res);
            getAllTypes(res);
            //checkTablesNoCDC(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
