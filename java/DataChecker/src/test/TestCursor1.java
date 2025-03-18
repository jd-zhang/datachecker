package test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.klustron.db.MysqlHelper;

public class TestCursor1 {

    public static void testMySQLCursorTime(String host, int port, String user,
                                      String pass, String dbname, String tbname
                                      ) throws SQLException {
        Connection conn = MysqlHelper.getMySQLConnection(host, port, user, pass, dbname);
        String sql = String.format("select * from %s", tbname);
        Statement st = conn.createStatement();
        long t1 = System.currentTimeMillis();
        ResultSet rs = st.executeQuery(sql);
        long cnt = 0;
        while (rs.next()) {
            cnt++;
            // No op
        }
        long t2 = System.currentTimeMillis();
        System.out.printf("[%s]taking time %d milliseconds to traverse %d records \n", tbname, (t2-t1), cnt);
        rs.close();
        st.close();
        conn.close();
    }
    public static void main(String[] args) throws Exception {
        // mysql
        testMySQLCursorTime("192.168.0.22", 3306, "root", "james123", "tayy_test", "supp_order_info_interface");
        // proxysql
        // testMySQLCursorTime("192.168.0.176", 47001, "clustmgr", "clustmgr_pwd", "ystest", "supp_order_info_interface");
        // proxysql 2
        testMySQLCursorTime("192.168.0.18", 47137, "clustmgr", "clustmgr_pwd", "tayy_test", "supp_order_info_interface");
    }

}
