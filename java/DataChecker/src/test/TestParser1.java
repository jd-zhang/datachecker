package test;

import com.klustron.MySQLDataChecker;

import net.sourceforge.argparse4j.inf.Namespace;

public class TestParser1 {

    public static void main(String[] args) throws Exception {
       Namespace res = MySQLDataChecker.parseArgs("TestParser1", args);
       System.out.println(res.getBoolean("skipcdc"));
       System.out.println(res.getInt("threads"));
    }

}
