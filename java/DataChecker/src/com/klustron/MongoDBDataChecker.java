package com.klustron;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.regex.Pattern;

import org.bson.Document;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.MongoDBHelper;
import com.klustron.db.MysqlHelper;
import com.klustron.db.ThreadUtil;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class MongoDBDataChecker {

    public static class Diff_MongoDB_Klustron_Thread extends Thread {
        private  CommonParserParam param;
        private  String src;
        private ConcurrentLinkedDeque<String> tbq;

        public Diff_MongoDB_Klustron_Thread(ConcurrentLinkedDeque<String> tbq,
                                            CommonParserParam p, String s) {
            this.tbq = tbq;
            this.param = p;
            this.src = s;
        }

        @Override
        public void run() {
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
            Statement st = DatabaseUtil.getStatement(conn);
            MongoCursor<Document> mcur = null;
            ResultSet rs = null;
            try {
                while (true) {
                    String tb = tbq.removeFirst();
                    if (tb == null) {
                        break;
                    }
                    long t1 = System.currentTimeMillis();
                    System.out.printf("checking table %s ...\n", tb);
                    mcur = MongoDBHelper.getMongoCursor(mdb, tb);
                    String sql = String.format("select * from %s order by __sys_obj_id__", tb);
                    rs = DatabaseUtil.getResultSet(st, sql);
                    boolean same = MongoDBHelper.compare_MongoDB_Klustron(mcur, tb, name1, rs, tb, name2);
                    if (same) {
                        System.out.printf("[%s] records are same !\n", tb);
                    }
                    long t2 = System.currentTimeMillis();
                    System.out.printf("[%s] taking %d milliseconds\n", tb, (t2-t1));
                    DatabaseUtil.closeResultSet(rs);
                    rs = null;
                    MongoDBHelper.closeCursor(mcur);
                    mcur = null;
                }
            } catch (NoSuchElementException ex) {
                // No op currently.
            } catch(Exception ex) {
                // Nothing to do currently.
            }
            if (rs != null) {
                DatabaseUtil.closeResultSet(rs);
            }
            if (mcur != null) {
                MongoDBHelper.closeCursor(mcur);
            }
            DatabaseUtil.closeStatement(st);
            DatabaseUtil.closeConnection(conn);
        }
    }


    public static boolean checkTablesNoCDC_Wrapper(Namespace argmap,
                                                   String src) throws SQLException {
        CommonParserParam param = CommonParserParam.fromNamespace(argmap);
        ConnectParam mcp = null;
        if (src.equalsIgnoreCase("mongodb")) {
            mcp = param.getSrcParam();
        } else {
            mcp = param.getDestParam();
        }
        MongoClient client = MongoDBHelper.getMongoClient(mcp.getHost(),mcp.getPort(),
                                                          mcp.getUser(), mcp.getPassword());
        MongoDatabase mdb = client.getDatabase(mcp.getDb());
        List<String> tbs = mdb.listCollectionNames().into(new ArrayList<>());
        //System.out.println(tbs.toString());
        String regex = param.getCheckParam().getTableFilter();
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        boolean res = true;
        ConcurrentLinkedDeque<String> tbq = new ConcurrentLinkedDeque<String>();
        long tt1 = System.currentTimeMillis();
        for (String tb: tbs) {
            if (tb.equalsIgnoreCase(param.getCdcParam().getCdcTable())) {
                continue;
            }
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            tbq.addLast(tb);
        }
        Thread[] thrs = new Thread[param.getCheckParam().getThreadCount()];
        for (int i = 0; i < thrs.length; i++) {
            thrs[i] = new Diff_MongoDB_Klustron_Thread(tbq, param, src);
            thrs[i].start();
        }
        for (int i = 0; i < thrs.length; i++) {
            ThreadUtil.joinThread(thrs[i]);
        }
        long tt2 = System.currentTimeMillis();
        System.out.printf("total time: %d seconds\n", (tt2-tt1)/1000);
        return res;
    }

    public static boolean diffTablesNoCDC(Namespace argmap) throws Exception {
        String src = argmap.getString("src");
        String dest = argmap.getString("dest");
        if (src.equalsIgnoreCase(dest)) {
            throw new ArgumentParserException("src and dest can not be same !", null);
        }
        return checkTablesNoCDC_Wrapper(argmap, src);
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
