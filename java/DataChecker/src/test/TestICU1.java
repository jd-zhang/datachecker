package test;

import java.util.Locale;

import com.ibm.icu.text.Collator;
import com.ibm.icu.util.ULocale;

public class TestICU1 {

    public static void test1() throws Exception {
        System.out.println("------ Locales -------");
        Locale[] items = Collator.getAvailableLocales();
        for (Locale item: items) {
            System.out.printf("Locale:%s\n", item.toString());
        }

        System.out.println("------ ULocales -------");
        ULocale[] uitems = Collator.getAvailableULocales();
        for (ULocale uitem: uitems) {
            System.out.printf("ULocale:%s\n", uitem.toString());
        }

        System.out.println("----- Key words and values ----");
        String[] keys = Collator.getKeywords();
        for(String key: keys) {
            System.out.printf("key:%s, values:%s\n", key, String.join(",", Collator.getKeywordValues(key)));
            }

        System.out.println("---- Version and UCA version ----");
        ULocale deflocale = ULocale.getDefault();
        Collator c1 = Collator.getInstance(deflocale);
        com.ibm.icu.util.VersionInfo v1 = c1.getVersion();
        com.ibm.icu.util.VersionInfo v2 = c1.getUCAVersion();
        System.out.printf("default ulocale:%s, version:%s, UCAVersion:%s\n",
                          deflocale.toString(), v1.toString(), v2.toString());
    }

    public static void main(String[] args) throws Exception {
        // TODO Auto-generated method stub
        test1();
    }

}
