package test;

import static java.sql.Types.ARRAY;
import static java.sql.Types.BIGINT;
import static java.sql.Types.BINARY;
import static java.sql.Types.BIT;
import static java.sql.Types.BLOB;
import static java.sql.Types.BOOLEAN;
import static java.sql.Types.CHAR;
import static java.sql.Types.CLOB;
import static java.sql.Types.DATALINK;
import static java.sql.Types.DATE;
import static java.sql.Types.DECIMAL;
import static java.sql.Types.DISTINCT;
import static java.sql.Types.DOUBLE;
import static java.sql.Types.FLOAT;
import static java.sql.Types.INTEGER;
import static java.sql.Types.JAVA_OBJECT;
import static java.sql.Types.LONGNVARCHAR;
import static java.sql.Types.LONGVARBINARY;
import static java.sql.Types.LONGVARCHAR;
import static java.sql.Types.NCHAR;
import static java.sql.Types.NCLOB;
import static java.sql.Types.NULL;
import static java.sql.Types.NUMERIC;
import static java.sql.Types.NVARCHAR;
import static java.sql.Types.OTHER;
import static java.sql.Types.REAL;
import static java.sql.Types.REF;
import static java.sql.Types.REF_CURSOR;
import static java.sql.Types.ROWID;
import static java.sql.Types.SMALLINT;
import static java.sql.Types.SQLXML;
import static java.sql.Types.STRUCT;
import static java.sql.Types.TIME;
import static java.sql.Types.TIMESTAMP;
import static java.sql.Types.TIMESTAMP_WITH_TIMEZONE;
import static java.sql.Types.TIME_WITH_TIMEZONE;
import static java.sql.Types.TINYINT;
import static java.sql.Types.VARBINARY;
import static java.sql.Types.VARCHAR;

import java.text.DateFormat;
import java.util.Date;
import java.util.Map;
import java.util.TreeMap;
public class TestJava1 {
    public static void test1() throws Exception {
        DateFormat df = DateFormat.getDateInstance();
        Date d1 = df.parse("0000-00-00");
        Date d2 = df.parse("1000-01-01");
        int cmp = d1.compareTo(d2);
        System.out.printf("cmd:%d\n", cmp);
    }

    public static void showSqlTypes() {
        String[] names = new String[] {
                "ARRAY", "BIGINT", "BINARY", "BIT","BLOB","BOOLEAN",
                "CHAR","CLOB","DATALINK","DATE","DECIMAL","DISTINCT","DOUBLE",
                "FLOAT","INTEGER","JAVA_OBJECT","LONGNVARCHAR","LONGVARBINARY",
                "LONGVARCHAR","NCHAR","NCLOB","NULL","NUMERIC","NVARCHAR",
                "OTHER","REAL","REF","REF_CURSOR","ROWID","SMALLINT","SQLXML",
                "STRUCT","TIME","TIME_WITH_TIMEZONE","TIMESTAMP",
                "TIMESTAMP_WITH_TIMEZONE","TINYINT","VARBINARY","VARCHAR"
        };
        int[] types = new int[] {
                ARRAY, BIGINT, BINARY, BIT,BLOB,BOOLEAN,
                CHAR,CLOB,DATALINK,DATE,DECIMAL,DISTINCT,DOUBLE,
                FLOAT,INTEGER,JAVA_OBJECT,LONGNVARCHAR,LONGVARBINARY,
                LONGVARCHAR,NCHAR,NCLOB,NULL,NUMERIC,NVARCHAR,
                OTHER,REAL,REF,REF_CURSOR,ROWID,SMALLINT,SQLXML,
                STRUCT,TIME,TIME_WITH_TIMEZONE,TIMESTAMP,
                TIMESTAMP_WITH_TIMEZONE,TINYINT,VARBINARY,VARCHAR
        };
        Map<String, Integer> jtmap = new TreeMap<>();
        for (int i = 0; i < names.length; i++) {
            jtmap.put(names[i], types[i]);
        }
        System.out.printf("==== typemap ====\n%s\n", jtmap.toString().replace(',', '\n'));

    }

    public static void main(String[] args) throws Exception {
        //test1();
        showSqlTypes();
    }
}
