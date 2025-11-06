package test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;

import com.klustron.db.MysqlHelper;
import com.klustron.util.RandomUtil;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class MySQLDataGenerator {

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        parser.addArgument("--host").setDefault("192.168.0.16");
        parser.addArgument("--port").type(Integer.class).setDefault(3306);
        parser.addArgument("--user").setDefault("cdcuser");
        parser.addArgument("--pass").setDefault("cdcpasswd");
        parser.addArgument("--db").setDefault("mysql_cdcdb");
        parser.addArgument("--count").type(Integer.class).setDefault(200);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void genDataInternal(Connection conn, int cnt) throws SQLException {
        Statement st = conn.createStatement();
        st.execute("drop table if exists t1");
        // bfield should be boolean after fixing #2769
        st.execute("create table t1(id int primary key, bfield int, tifield TINYINT, sifield SMALLINT, bifield BIGINT, info varchar(200))");
        st.execute("drop table if exists t2");
        st.execute("create table t2(ifield int primary key, dfield double, tfield timestamp default CURRENT_TIMESTAMP)");
        st.close();
        PreparedStatement pst = conn.prepareStatement("insert into t1 values(?,?,?,?,?,?)");
        for (int i = 0; i < cnt; i++) {
            pst.setInt(1, i);
            //pst.setBoolean(2, i % 2 == 0 ? true:false);
            pst.setInt(2, i % 2);
            pst.setByte(3, (byte)i);
            pst.setShort(4, (short)i);
            pst.setLong(5, i);
            pst.setString(6, "record"+i);
            pst.execute();
        }
        pst.close();
        pst = conn.prepareStatement("insert into t2 values(?,?,?)");
        double dbase = 1.234;
        for (int i = 0; i < cnt; i++) {
            pst.setInt(1, i);
            pst.setDouble(2, i+dbase);
            pst.setTimestamp(3, new Timestamp(System.currentTimeMillis() + RandomUtil.nextLong(1, 150)));
            pst.execute();
        }
        pst.close();
    }

    public static void genData(Namespace argmap) throws SQLException {
        Connection conn = MysqlHelper.getMySQLConnection(
            argmap.getString("host"), argmap.getInt("port"),
            argmap.getString("user"), argmap.getString("pass"),
            argmap.getString("db"));
        int cnt = argmap.getInt("count");
        genDataInternal(conn, cnt);
        conn.close();
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("MySQLDataGenerator", args);
            genData(res);
        } catch(HelpScreenException he) {
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

}
