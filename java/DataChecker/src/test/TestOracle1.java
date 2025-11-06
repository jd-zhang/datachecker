package test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class TestOracle1 {

    static {
        try {
        Class.forName("oracle.jdbc.OracleDriver");
        } catch (Exception ex) {
            // nothing to do
        }
    }

    public static Connection getOracleConnection(String host, int port,
                                                 String user, String pass,
                                                 String db) throws Exception {
        String url = String.format("jdbc:oracle:thin:@//%s:%d/%s", host, port, db);
        Connection conn = DriverManager.getConnection(url, user, pass);
        return conn;
    }

    public static void runSQLWithoutException(Statement st, String sql) {
        try {
            st.execute(sql);
        } catch(Exception ex) {
            //
        }
    }

    public static void test1() throws Exception {
        Connection conn = getOracleConnection("192.168.0.18",1521,"testuser", "Kunlun1#", "TESTDB");
        Statement st = conn.createStatement();
        runSQLWithoutException(st, "drop table t2");
        st.execute("create table t2(id int primary key, info varchar2(100))");
        st.execute("insert into t2 values(1, 'info1')");
        st.execute("COMMIT");
        ResultSet rs = st.executeQuery("select id,info from t2");
        while (rs.next()) {
            System.out.printf("id:%d, info:%s\n", rs.getInt(1), rs.getString(2));
        }
        rs.close();
        st.close();
        conn.close();
    }

    public static void main(String[] args) throws Exception {

        test1();
    }

}
