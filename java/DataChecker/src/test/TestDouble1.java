package test;

import java.text.DecimalFormat;

public class TestDouble1 {


    public static void test1() {
        String fmt = String.format("0.%sE0", "#".repeat(14));
        DecimalFormat df = new DecimalFormat(fmt);
        double v1 = 12345678910123456789012345.00;
        System.out.println(df.format(v1));
        v1 = 1.2345678910123456789012345;
        System.out.println(df.format(v1));
        v1 = 123456789.10123456789012345;
        System.out.println(df.format(v1));
        v1 = 0.12345678910123456789012345111111;
        System.out.println(df.format(v1));
        v1 = 0.00000012345678910123456789012345111111;
        System.out.println(df.format(v1));

    }
    public static void main(String[] args) {
        // TODO Auto-generated method stub
        test1();
    }

}
