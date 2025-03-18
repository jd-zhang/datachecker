package test;

import java.nio.charset.Charset;
import java.util.Map;

import com.klustron.db.MysqlHelper;

public class TestCharsets1 {

    public static void test1() {
        Map<String, Charset> csets = Charset.availableCharsets();
        for (Map.Entry<String, Charset> entry: csets.entrySet()) {
            String names = String.join(",", entry.getValue().aliases());
            System.out.printf("charset:%s, display:%s, names:%s\n",
                              entry.getKey(), entry.getValue().displayName(), names);
        }
    }

    public static void test2() {
        for (Map.Entry<String, Charset> entry: MysqlHelper.charsetMap.entrySet()) {
            String names = String.join(",", entry.getValue().aliases());
            System.out.printf("charset:%s, display:%s, names:%s\n",
                              entry.getKey(), entry.getValue().displayName(), names);
        }
    }
    public static void main(String[] args) {
        // test1();
        test2();
    }

}
