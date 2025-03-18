package test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.Map;

import com.klustron.db.MysqlHelper;

public class TestMysqlInfo1 {

    public static void test1(String[] args) throws Exception {
        String host = args[0];
        int port = Integer.parseInt(args[1]);
        String user = args[2];
        String pass = args[3];
        String dbname = args[4];
        Connection conn = MysqlHelper.getMySQLConnection(host, port, user, pass, dbname);
        Statement st = conn.createStatement();
        Map<String, String> colloatemap = MysqlHelper.getDefaultCollation(st);
        for (Map.Entry<String, String> entry: colloatemap.entrySet()) {
            System.out.printf("%s -> %s\n", entry.getKey(), entry.getValue());
        }

        Map<String, String> t1map = MysqlHelper.getColumnCollation(st, dbname, "t1");
        for (Map.Entry<String, String> entry: t1map.entrySet()) {
            System.out.printf("%s -> %s\n", entry.getKey(), entry.getValue());
        }
        st.close();
        conn.close();
    }

    public static void main(String[] args) throws Exception {
        test1(args);

    }

}
