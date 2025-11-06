package test;

import java.text.DateFormat;
import java.util.Date;

public class TestJava1 {
    public static void test1() throws Exception {
        DateFormat df = DateFormat.getDateInstance();
        Date d1 = df.parse("0000-00-00");
        Date d2 = df.parse("1000-01-01");
        int cmp = d1.compareTo(d2);
        System.out.printf("cmd:%d\n", cmp);
    }

    public static void main(String[] args) throws Exception {
        test1();
    }
}
