package test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import com.klustron.db.PostgresqlHelper;

public class TestPostgreSQL {

    public static void test1() throws Exception {
        Connection conn = PostgresqlHelper.getConnection("192.168.0.125", 19311, "abc", "abc", "postgres");
        Statement st = conn.createStatement();
        List<String> tbnames = PostgresqlHelper.getTableNames(st);
        st.close();
        conn.close();
        for (String tb: tbnames) {
            System.out.printf("%s\n", tb);
        }
    }

    public static void main(String[] args) throws Exception {
        // TODO Auto-generated method stub
        test1();
    }

}
