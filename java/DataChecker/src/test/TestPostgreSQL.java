package test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import com.klustron.db.DatabaseUtil;
import com.klustron.db.PostgresqlHelper;

public class TestPostgreSQL {

    public static void test1() throws Exception {
        Connection conn = PostgresqlHelper.getConnection("192.168.0.15", 17432, "abc", "abc", "regress");
        Statement st = conn.createStatement();
        List<String> tbnames = PostgresqlHelper.getTableNames(st);
        for (String tb: tbnames) {
            System.out.printf("%s\n", tb);
            //List<String> pkeys = SqlServerHelper.getPrimaryKeys(st, "dbo", tb);
            //List<String> ukeys = SqlServerHelper.getUniqueKeys(st, "dbo", tb);
            List<String> pkeys = DatabaseUtil.getPrimaryKeys(st, null, "public", tb);
            List<String> ukeys = DatabaseUtil.getUniqueKeys(st, null, "public", tb);
            System.out.printf("primary keys:%s, unique keys:%s\n", pkeys.toString(), ukeys.toString());
        }
        st.close();
        conn.close();
    }

    public static void main(String[] args) throws Exception {
        // TODO Auto-generated method stub
        test1();
    }

}
