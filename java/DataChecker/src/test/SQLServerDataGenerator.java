package test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;

import com.klustron.ConnectParam;
import com.klustron.db.SqlServerHelper;
import com.klustron.util.RandomUtil;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class SQLServerDataGenerator {

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        ConnectParam.setArgumentParser(parser, "", "192.168.0.18",1433,"sa", "Kunlun1#", "testdb");
        parser.addArgument("--count").type(Integer.class).setDefault(200);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void genDataInternal(Connection conn, int cnt) throws SQLException {
        Statement st = conn.createStatement();
        PreparedStatement pst = null;

        try {
        st.execute("drop table testtb1");
        } catch (Exception ex) {
            //
        }

        String sql1 = "create table testtb1(id int primary key, f2 tinyint, f3 smallint, "
                + "f4 bit, f5 bigint, f6 decimal(10,2), f7 numeric(11,3), f8 float, f9 real)";
        st.execute(sql1);

        pst = conn.prepareStatement("insert into testtb1 values(?,?,?,?,?,?,?,?,?)");
        for (int i = 0; i < cnt; i++) {
            pst.setInt(1, i);
            pst.setByte(2, (byte)RandomUtil.nextInt());
            pst.setShort(3, (short)RandomUtil.nextInt());
            pst.setBoolean(4, i % 2 == 0);
            pst.setLong(5, RandomUtil.nextLong());
            pst.setFloat(6, RandomUtil.nextFloat());
            pst.setDouble(7, RandomUtil.nextDouble());
            pst.setFloat(8, RandomUtil.nextFloat());
            pst.setDouble(9, RandomUtil.nextDouble());
            pst.execute();
        }
        pst.close();

        try {
        st.execute("drop table testtb2");
        } catch(Exception ex) {
            //ex.printStackTrace();
        }
        String sql2 = "create table testtb2(seq bigint primary key, f2 date, f3 time, f4 datetime2,"
                + "f5 datetime, f6 smalldatetime, f7 DATETIMEOFFSET)";
        st.execute(sql2);

        pst = conn.prepareStatement("insert into testtb2 values(?,?,?,?,?,?,?)");
        for (int i = 0; i < cnt; i++) {
            pst.setInt(1, i*i+1);
            pst.setDate(2, java.sql.Date.valueOf(LocalDate.now()));
            pst.setTime(3, java.sql.Time.valueOf(LocalTime.now()));
            pst.setObject(4, LocalDateTime.now());
            pst.setTimestamp(5, new Timestamp(System.currentTimeMillis()));
            pst.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now().withSecond(0).withNano(0)));
            OffsetDateTime odt = OffsetDateTime.now();
            pst.setObject(7, odt);
            pst.execute();
        }
        pst.close();

        try {
        st.execute("drop table testtb3");
        } catch(Exception ex) {
           // ex.printStackTrace();
        }
        String sql3 = "create table testtb3(seq bigint primary key, f2 char(30), f3 varchar(100), f4 varchar(max),"
                + "f5 text, f6 nchar(30), f7 nvarchar(100), f8 nvarchar(max), f9 ntext,"
                + "f10 binary(32), f11 varbinary(200), f12 varbinary(max), f13 image)";
        st.execute(sql3);

        pst = conn.prepareStatement("insert into testtb3 values(?,?,?,?,?,?,?,?,?,?,?,?,?)");
        for (int i = 0; i < cnt; i++) {
            pst.setInt(1, i*i+1);
            pst.setString(2, RandomUtil.randFixedString(20));
            pst.setString(3, RandomUtil.randVarLenString(25, 80));
            pst.setString(4, RandomUtil.randVarLenString(25, 80));
            pst.setString(5, RandomUtil.randVarLenString(25, 80));
            pst.setString(6, RandomUtil.randFixedString(20));
            pst.setString(7, RandomUtil.randVarLenString(25, 80));
            pst.setString(8, RandomUtil.randVarLenString(25, 80));
            pst.setString(9, RandomUtil.randVarLenString(25, 80));
            pst.setBytes(10, "h1".getBytes());
            String str1 = RandomUtil.randVarLenString(10, 25);
            pst.setBytes(11, str1.getBytes());
            String str2 = RandomUtil.randVarLenString(100, 10000);
            pst.setBytes(12, str2.getBytes());
            pst.setBytes(13, str2.getBytes());
            pst.execute();
        }
        pst.close();

        st.close();
    }

    public static void genData(Namespace argmap) throws SQLException {
        ConnectParam cp = ConnectParam.fromNamespace(argmap, "");
        Connection conn = SqlServerHelper.getConnection(
            cp.getHost(), cp.getPort(),cp.getUser(),cp.getPassword(),cp.getDb());
        int cnt = argmap.getInt("count");
        genDataInternal(conn, cnt);
        conn.close();
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("SQLServerDataGenerator", args);
            genData(res);
        } catch(HelpScreenException he) {
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }


}
