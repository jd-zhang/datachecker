package test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.MysqlHelper;

public class TestMysql1 {

    public static void test1() throws Exception {
        Connection conn = MysqlHelper.getMySQLConnection("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "cdcdb");
        Statement st = conn.createStatement();
        String dbtype = "mysql";
        List<String> tbnames = DatabaseUtil.getTableNamesList(st, dbtype);
        for (String tb: tbnames) {
            System.out.printf("%s\n", tb);
            //List<String> pkeys = SqlServerHelper.getPrimaryKeys(st, "dbo", tb);
            //List<String> ukeys = SqlServerHelper.getUniqueKeys(st, "dbo", tb);
            List<String> pkeys = DatabaseUtil.getPrimaryKeys(st, "cdcdb", null, tb);
            List<String> ukeys = DatabaseUtil.getUniqueKeys(st, "cdcdb", null, tb);
            System.out.printf("primary keys:%s, unique keys:%s\n", pkeys.toString(), ukeys.toString());
        }
        st.close();
        conn.close();
    }
    public static void main(String[] args) throws Exception {

        test1();

    }
}
