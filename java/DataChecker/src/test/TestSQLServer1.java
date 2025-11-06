package test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import com.klustron.db.SqlServerHelper;

public class TestSQLServer1 {
    static {
        try {
        Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (Exception ex) {
            // nothing to do
        }
    }

    public static Connection getSQLServerConnection(String host, int port,
                                                 String user, String pass,
                                                 String db) throws Exception {
        String url = String.format("jdbc:sqlserver://%s:%d;databaseName=%s;user=%s;password=%s;encrypt=false",
                                   host, port, db, user, pass);
        Connection conn = DriverManager.getConnection(url);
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
        Connection conn = getSQLServerConnection("192.168.0.18",1433,"sa", "Kunlun1#", "testdb");
        Statement st = conn.createStatement();
        runSQLWithoutException(st, "drop table t3");
        st.execute("create table t3(id int primary key, info varchar(100))");
        st.execute("insert into t3 values(1, 'info1')");
        ResultSet rs = st.executeQuery("select id,info from t3");
        while (rs.next()) {
            System.out.printf("id:%d, info:%s\n", rs.getInt(1), rs.getString(2));
        }
        rs.close();
        st.close();
        conn.close();
    }

    public static void test2() throws Exception {
        Connection conn = SqlServerHelper.getConnection("192.168.0.18", 1433, "sa", "Kunlun1#", "testdb");
        Statement st = conn.createStatement();
        List<String> tbnames = SqlServerHelper.getTableNames(st);
        st.close();
        conn.close();
        for (String tb: tbnames) {
            System.out.printf("%s\n", tb);
        }
    }

    public static void main(String[] args) throws Exception {
        test2();
        //test1();
    }
}
