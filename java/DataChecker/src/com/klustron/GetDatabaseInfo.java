package com.klustron;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.klustron.db.DatabaseUtil;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class GetDatabaseInfo {

    public static void showInfo(Namespace argmap) throws Exception {
        ConnectParam cp = ConnectParam.fromNamespace(argmap, "");
        String regex = argmap.getString("table_filter");
        String dbtype = argmap.getString("dbtype");
        String catalog = argmap.getString("catalog");
        String schema = argmap.getString("schema");
        if (catalog.equals("")) {
            catalog = null;
        }
        if (schema.equals("")){
            schema = null;
        }
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        Connection conn = DatabaseUtil.getConnection(cp, dbtype);
        Statement st = conn.createStatement();
        List<String> namesList = DatabaseUtil.getTableNamesList(st, dbtype);
        if (schema == null) {
            if (dbtype.equalsIgnoreCase("sqlserver")) {
                schema = "dbo";
            }
        }
        DatabaseMetaData dbmeta = conn.getMetaData();
        for (String tb: namesList) {
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            Map<String, String> ctypemap = DatabaseUtil.getColumnTypeMap(dbtype, st, tb);
            List<String> pkeys = DatabaseUtil.getPrimaryKeys(dbmeta, catalog, schema, tb);
            List<String> ukeys = DatabaseUtil.getUniqueKeys(dbmeta, catalog, schema, tb);
            System.out.printf("%s  primary keys:%s   unique keys:%s\n",
                ctypemap.toString(), pkeys.toString(), ukeys.toString());
        }
        DatabaseUtil.closeStatement(st);
        DatabaseUtil.closeConnection(conn);
    }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        ConnectParam.setArgumentParser(parser, "", "192.168.0.15", 16432, "abc", "abc", "testdb");
        parser.addArgument("--dbtype").help("source").choices("mysql",
             "postgresql","sqlserver", "oracle").required(true);
        parser.addArgument("--table_filter").help("tables for check, use regular expression").setDefault(".*");
        parser.addArgument("--catalog").help("the catalog").setDefault("");
        parser.addArgument("--schema").help("the schema").setDefault("");
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("GetAllTypes", args);
            // System.out.println(res);
           showInfo(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
