package test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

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

    public static void test2(String host, int port, String user,
                             String pass, String dbname, String regex) throws Exception {
        Connection conn = MysqlHelper.getMySQLConnection(host, port, user, pass, dbname);
        Statement st = conn.createStatement();
        List<String> tables = MysqlHelper.getTableNames(st);
        Pattern pattern = Pattern.compile(regex, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE);
        for (String tb: tables) {
            if (!pattern.matcher(tb).matches()) {
                continue;
            }
            System.out.printf("%s\n", tb);
        }
        st.close();
        conn.close();
    }

    public static void main(String[] args) throws Exception {
        // test1(args);
        // test2("192.168.0.22", 3306, "root", "james123", "ystest", "erp_request_log");
        // test2("192.168.0.22", 3306, "root", "james123", "ystest", "erp_.*");
        //test2("192.168.0.22", 3306, "root", "james123", "ystest", "supp_.*");
        test2("192.168.0.15", 19422, "abc", "abc", "device_shenzhen", "meter.*");
    }

}
