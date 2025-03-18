package com.klustron.db;

import java.text.Collator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MysqlCollation {

    private static Map<String, Collator> collatorMap57 = new HashMap<>();
    private static Collator parse57(String collate_name) {
        int firstc = collate_name.indexOf('_');
        //String charset = collate_name.substring(0, firstc);
        String left1 = collate_name.substring(firstc+1);
        boolean isBin = false;
        boolean isCi = true;
        String lang = null;
        Locale.Builder lb = new Locale.Builder();
        if (left1.equals("bin")) {
            isBin = true;
        } else {
            left1 = left1.replace("general_", "");
            left1 = left1.replace("mysql500_","");
            left1 = left1.replace("unicode_","");
            left1 = left1.replace("520_","");
            left1 = left1.replace("_ci", "");
            if (left1.indexOf("_cs") >= 0) {
                isCi = false;
                left1 = left1.replace("_cs", "");
            }
            if (!left1.equals("")) {
                lang = left1;
            }
        }
        Locale locale = null;
        if (lang == null) {
            locale = lb.build();
        } else {
            locale = lb.setLanguage(lang).build();
        }
        Collator res = Collator.getInstance(locale);
        if (isBin) {
            res.setStrength(Collator.IDENTICAL);
        } else if (!isCi) {
            res.setStrength(Collator.PRIMARY);
        }
        return res;
    }
    public static Collator getMysqlCollator57(String collate_name) {
        if (collatorMap57.containsKey(collate_name)) {
            return collatorMap57.get(collate_name);
        }
        Collator collator = parse57(collate_name);
        collatorMap57.put(collate_name, collator);
        return collator;
    }

    private static Map<String, Collator> collatorMap8 = new HashMap<>();
    private static Collator parse8(String collate_name) {
        if (collate_name.indexOf("0900") >= 0) {
            return parse0900(collate_name);
        } else {
            return parse57(collate_name);
        }
    }

    private static Collator parse0900(String collate_name) {
        collate_name = collate_name.replace("_0900", "");
        int firstc = collate_name.indexOf('_');
        String left1 = collate_name.substring(firstc+1);
        boolean isBin = false;
        boolean isCi = true;
        boolean isAi = true;
        String lang = null;
        Locale.Builder lb = new Locale.Builder();
        if (left1.equals("bin")) {
            isBin = true;
        } else {
            left1 = left1.replace("_ci", "");
            if (left1.indexOf("_cs") >= 0) {
                isCi = false;
                left1 = left1.replace("_cs", "");
            }
            left1 = left1.replace("_ai", "");
            if (left1.indexOf("_as") >= 0) {
                isAi = false;
                left1 = left1.replace("_cs", "");
            }
            if (!left1.equals("")) {
                lang = left1;
            }
        }
        Locale locale = null;
        if (lang == null) {
            locale = lb.build();
        } else {
            locale = lb.setLanguage(lang).build();
        }
        Collator res = Collator.getInstance(locale);
        if (isBin) {
            res.setStrength(Collator.IDENTICAL);
        } else if (!isCi && !isAi) {
            res.setStrength(Collator.TERTIARY);
        } else if (!isAi && isCi) {
            res.setStrength(Collator.SECONDARY);
        } else {
            res.setStrength(Collator.PRIMARY);
        }
        return res;
    }

    public static Collator getMysqlCollator8(String collate_name) {
        if (collatorMap8.containsKey(collate_name)) {
            return collatorMap8.get(collate_name);
        }
        Collator collator = parse8(collate_name);
        collatorMap8.put(collate_name, collator);
        return collator;
    }

    public static Collator getCollator(String collate_name, String version) {
        if (version.startsWith("5.7")) {
            return getMysqlCollator57(collate_name);
        } else if (version.startsWith("8.0")) {
            return getMysqlCollator8(collate_name);
        } else {
            throw new RuntimeException(String.format("Unsupport version:%s", version));
        }
    }

}
