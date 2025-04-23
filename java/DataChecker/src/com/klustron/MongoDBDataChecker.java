package com.klustron;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.bson.Document;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.MongoDBHelper;
import com.klustron.db.MysqlHelper;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class MongoDBDataChecker {

    public static boolean checkTablesNoCDC_Wrapper(Namespace argmap,
                                                   String src,
                                                   String dest) throws SQLException {
        CommonParserParam param = CommonParserParam.fromNamespace(argmap);
        String name1 = null, name2 = null;
        ConnectParam mcp = null, kcp = null;
        if (src.equalsIgnoreCase("mongodb")) {
            name1 = "src";
            name2 = "dest";
            mcp = param.getSrcParam();
            kcp = param.getDestParam();
        } else {
            name1 = "dest";
            name2 = "src";
            mcp = param.getDestParam();
            kcp = param.getSrcParam();
        }
        MongoClient client = MongoDBHelper.getMongoClient(mcp.getHost(),mcp.getPort(),
                                                          mcp.getUser(), mcp.getPassword());
        Connection conn = MysqlHelper.getMySQLConnection(kcp.getHost(), kcp.getPort(),
                                                         kcp.getUser(), kcp.getPassword(),
                                                         kcp.getDb());
        MongoDatabase mdb = client.getDatabase(mcp.getDb());
        Statement st = conn.createStatement();
        List<String> tbs = mdb.listCollectionNames().into(new ArrayList<>());
        //System.out.println(tbs.toString());
        String regex = param.getCheckParam().getTableFilter();
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        boolean res = true;
        for (String tb: tbs) {
            if (tb.equalsIgnoreCase(param.getCdcParam().getCdcTable())) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            MongoCursor<Document> mcur = MongoDBHelper.getMongoCursor(mdb, tb);
            String sql = String.format("select * from %s", tb);
            ResultSet rs = DatabaseUtil.getResultSet(st, sql);
            boolean same = MongoDBHelper.compare_MongoDB_Klustron(mcur, tb, name1, rs, tb, name2);
            if (!same) {
                res = same;
            } else {
                System.out.printf("[%s] records are same !\n", tb);
            }
            DatabaseUtil.closeResultSet(rs);
            MongoDBHelper.closeCursor(mcur);
        }
        DatabaseUtil.closeStatement(st);
        DatabaseUtil.closeConnection(conn);
        return res;
    }

    public static boolean diffTablesNoCDC(Namespace argmap) throws Exception {
        String src = argmap.getString("src");
        String dest = argmap.getString("dest");
        if (src.equalsIgnoreCase(dest)) {
            throw new ArgumentParserException("src and dest can not be same !", null);
        }
        if (src.equalsIgnoreCase("klustron")) {
            throw new ArgumentParserException("Only mongodb to klustron is supported currently !", null);
        }
        return checkTablesNoCDC_Wrapper(argmap, src, dest);
    }

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        CDCParam.setArgumentParser(parser, "192.168.0.16:18001", "192.168.0.16:27017", "mongodb", "cdcdb.*");
        ConnectParam.setArgumentParser(parser, "src", "192.168.0.16", 27017, "", "", "cdcdb");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.15", 19422, "abc", "abc", "cdcdb");
        parser.addArgument("--src").help("source").choices("mongodb", "klustron").required(true);
        parser.addArgument("--dest").help("destination").choices("mongodb", "klustron").required(true);
        CommonCheckParam.setArgumentParser(parser);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("MongoDBDataChecker", args);
            // System.out.println(res);
            diffTablesNoCDC(res);
            //checkTablesNoCDC(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }



}
