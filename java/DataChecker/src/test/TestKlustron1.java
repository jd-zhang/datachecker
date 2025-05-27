package test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.KlustronHelper;

public class TestKlustron1 {

    public static void test1() throws Exception {
        Connection conn = KlustronHelper.getMySQLConnection("192.168.0.15", 19303, "abc", "abc", "cdcdb");
        Statement st = conn.createStatement();
        List<String> pkeys = KlustronHelper.getPrimaryKeyList(st, "tb0");
        System.out.printf("primary keys:%s\n", pkeys.toString());
        List<String> ukeys = KlustronHelper.getUniqueKeyList(st, "tb0");
        System.out.printf("unique keys:%s\n", ukeys.toString());
        DatabaseUtil.closeStatement(st);
        DatabaseUtil.closeConnection(conn);
    }

    public static void main(String[] args) throws Exception {
        test1();
    }
}
