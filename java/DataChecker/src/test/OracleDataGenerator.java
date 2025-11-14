package test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;

import com.klustron.ConnectParam;
import com.klustron.db.OracleHelper;
import com.klustron.util.RandomUtil;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.helper.HelpScreenException;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;

public class OracleDataGenerator {

    public static Namespace parseArgs(String prog, String[] args) throws ArgumentParserException{
        ArgumentParser parser = ArgumentParsers.newFor(prog)
                .build().description("Specify the arguments.").defaultHelp(true);
        ConnectParam.setArgumentParser(parser, "", "192.168.0.18",1521,"kunlun", "Kunlun1#", "ORCLPDB1");
        parser.addArgument("--count").type(Integer.class).setDefault(200);
        Namespace res = parser.parseArgs(args);
        return res;
    }

    public static void genDataInternal(Connection conn, int cnt) throws SQLException {
        Statement st = conn.createStatement();

        try {
        st.execute("drop table testtb1");
        } catch (Exception ex) {}

        String sql1 = "create table testtb1(id int primary key, f2 character(30), f3 varchar(100), "
                + "f4 national character varying(200), f5 numeric(10, 2), f6 smallint,"
                + "f7 float, f8 double precision, f9 real)";
        st.execute(sql1);

        try {
        st.execute("drop table testtb2");
        } catch(Exception ex) {
            ex.printStackTrace();
        }
        String sql2 = "create table testtb2(seq number(38) primary key, f2 number(20,5), f3 binary_float, f4 binary_double,"
                + "f5 varchar2(100), f6 nvarchar2(100), f7 date, f8 timestamp, f9 blob, f10 clob)";
        st.execute(sql2);
        st.close();
        PreparedStatement pst = null;

        pst = conn.prepareStatement("insert into testtb1 values(?,?,?,?,?,?,?,?,?)");
        for (int i = 0; i < cnt; i++) {
            pst.setInt(1, i);
            pst.setString(2, RandomUtil.randVarLenString(10, 25));
            pst.setString(3, RandomUtil.randVarLenString(5, 80));
            pst.setNString(4, RandomUtil.randVarLenString(50, 150));
            pst.setFloat(5, RandomUtil.nextFloat());
            pst.setShort(6, (short)RandomUtil.nextInt(1, 30000));
            pst.setFloat(7, RandomUtil.nextFloat());
            pst.setDouble(8, RandomUtil.nextDouble());
            pst.setDouble(9, RandomUtil.nextDouble());
            pst.execute();
        }
        pst.execute("COMMIT");
        pst.close();


        pst = conn.prepareStatement("insert into testtb2 values(?,?,?,?,?,?,?,?,?,?)");
        for (int i = 0; i < cnt; i++) {
            pst.setInt(1, i*i+1);
            pst.setFloat(2, RandomUtil.nextFloat());
            pst.setFloat(3, RandomUtil.nextFloat());
            pst.setDouble(4, RandomUtil.nextDouble());
            pst.setString(5, RandomUtil.randVarLenString(25, 80));
            pst.setNString(6, RandomUtil.randVarLenString(50, 80));
            pst.setDate(7, java.sql.Date.valueOf(LocalDate.now()));
            pst.setTimestamp(8, new Timestamp(System.currentTimeMillis()));
            String str1 = RandomUtil.randVarLenString(100, 10000);
            pst.setBytes(9, str1.getBytes());
            pst.setString(10, str1);
            pst.execute();
        }
        pst.execute("COMMIT");
        pst.close();
    }

    public static void genData(Namespace argmap) throws SQLException {
        ConnectParam cp = ConnectParam.fromNamespace(argmap, "");
        Connection conn = OracleHelper.getConnection(
            cp.getHost(), cp.getPort(),cp.getUser(),cp.getPassword(),cp.getDb());
        int cnt = argmap.getInt("count");
        genDataInternal(conn, cnt);
        conn.close();
    }

    public static void main(String[] args)  {
        try {
            Namespace res = parseArgs("OracleDataGenerator", args);
            genData(res);
        } catch(HelpScreenException he) {
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }


}
