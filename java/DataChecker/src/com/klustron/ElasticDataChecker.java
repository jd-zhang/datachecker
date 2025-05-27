package com.klustron;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;

import com.klustron.db.CheckResult;
import com.klustron.db.DatabaseUtil;
import com.klustron.db.ElasticSearchHelper;
import com.klustron.db.MysqlHelper;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class ElasticDataChecker {


    public static boolean checkTablesNoCDC_Wrapper(Namespace argmap,
                                                   String src) throws Exception {
        CommonParserParam param = CommonParserParam.fromNamespace(argmap);
        ConnectParam ecp = null, kcp = null;
        String name1 = null, name2 = null;
        if (src.equalsIgnoreCase("es")) {
            ecp = param.getSrcParam();
            kcp = param.getDestParam();
            name1 = "src";
            name2 = "dest";
        } else {
            ecp = param.getDestParam();
            kcp = param.getSrcParam();
            name1 = "dest";
            name2 = "src";
        }
        ElasticsearchClient esclient = ElasticSearchHelper.getElasticSearchClient(
                                 argmap.getString("proto"), ecp.getHost(), ecp.getPort(), ecp.getUser(),
                                 ecp.getPassword());
        Connection conn = MysqlHelper.getMySQLConnection(kcp.getHost(), kcp.getPort(),
                                                         kcp.getUser(), kcp.getPassword(),
                                                         kcp.getDb());
        String idxname = ecp.getDb();
        Statement st = conn.createStatement();
        int batchsize = 100;
        Map<String, String> docmap = ElasticSearchHelper.getDocMap(esclient, idxname, batchsize);
        String sql = String.format("select * from %s order by __sys_obj_id__", idxname);
        ResultSet rs = DatabaseUtil.getResultSet(st, sql);
        CheckResult res = ElasticSearchHelper.check_ES_Klustron(idxname, docmap, name1, rs, name2);
        if (res.isSame()) {
            System.out.printf("%s\n",res.getInfo());
        }
        DatabaseUtil.closeResultSet(rs);
        DatabaseUtil.closeStatement(st);
        DatabaseUtil.closeConnection(conn);
        ElasticSearchHelper.closeESClient(esclient);
        return res.isSame();
    }
    public static boolean checkTablesNoCDC(Namespace argmap) throws Exception {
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
        CDCParam.setArgumentParser(parser, "192.168.0.16:18001", "192.168.0.16:9200", "es", "_doc");
        ConnectParam.setArgumentParser(parser, "src", "192.168.0.16", 9200, "", "", "kunlun");
        ConnectParam.setArgumentParser(parser, "dest", "192.168.0.15", 19303, "abc", "abc", "kunlun");
        parser.addArgument("--src").help("source").choices("es", "klustron").required(true);
        parser.addArgument("--dest").help("destination").choices("es", "klustron").required(true);
        parser.addArgument("--proto").help("The protocol, http by default").
            choices("http","https").setDefault("http");
        CommonCheckParam.setArgumentParser(parser);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("ElasticSearchDataChecker", args);
            // System.out.println(res);
            checkTablesNoCDC(res);
        } catch(HelpScreenException he) {
            // No op
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
