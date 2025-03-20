package com.klustron.db;

import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.NClob;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.Collator;
import java.util.Arrays;
import java.util.Map;

import com.klustron.BatchParam;
import com.klustron.DiffParam;

public class SqlResultComparator {

    public static class CheckResult {
        boolean same;
        String info;

        public CheckResult(boolean same, String info) {
            super();
            this.same = same;
            this.info = info;
        }

        public boolean isSame() {
            return same;
        }

        public void setSame(boolean same) {
            this.same = same;
        }

        public String getInfo() {
            return info;
        }

        public void setInfo(String info) {
            this.info = info;
        }
    }

    public static boolean checkDate(Date v1, Date v2) {
        if (v1 == null && v2 == null) {
            return true;
        } else if ((v1 == null && v2 != null) || (v1 != null && v2 == null)) {
            return false;
        }
        return v1.equals(v2);
    }

    public static int compareDate(Date v1, Date v2) {
        if (v1 == null && v2 == null) {
            return 0;
        } else if (v1 == null) {
            return -1;
        } else if (v2 == null) {
            return 1;
        } else {
            return v1.compareTo(v2);
        }
    }

    public static boolean checkTime(Time v1, Time v2) {
        if (v1 == null && v2 == null) {
            return true;
        } else if ((v1 == null && v2 != null) || (v1 != null && v2 == null)) {
            return false;
        }
        return v1.equals(v2);
    }

    public static int compareTime(Time v1, Time v2) {
        if (v1 == null && v2 == null) {
            return 0;
        } else if (v1 == null) {
            return -1;
        } else if (v2 == null) {
            return 1;
        } else {
            return v1.compareTo(v2);
        }
    }

    public static boolean checkTimestamp(Timestamp v1, Timestamp v2) {
        if (v1 == null && v2 == null) {
            return true;
        } else if ((v1 == null && v2 != null) || (v1 != null && v2 == null)) {
            return false;
        }
        return v1.equals(v2);
    }

    public static int compareTimestamp(Timestamp v1, Timestamp v2) {
        if (v1 == null && v2 == null) {
            return 0;
        } else if (v1 == null) {
            return -1;
        } else if (v2 == null) {
            return 1;
        } else {
            return v1.compareTo(v2);
        }
    }

    public static boolean checkString(String v1, String v2) {
        if (v1 == null && v2 == null) {
            return true;
        } else if ((v1 == null && v2 != null) || (v1 != null && v2 == null)) {
            return false;
        }
        return v1.equals(v2);
    }

    public static int compareString(String v1, String v2) {
        if (v1 == null && v2 == null) {
            return 0;
        } else if (v1 == null) {
            return -1;
        } else if (v2 == null) {
            return 1;
        } else {
            return v1.compareTo(v2);
        }
    }

    public static int compareString(String str1, String str2, String collator_name, String version) {
        Collator collator = MysqlCollation.getCollator(collator_name, version);
        return collator.compare(str1, str2);
    }

    public static boolean checkBytes(byte[] v1, byte[] v2) {
        if (v1 == null && v2 == null) {
            return true;
        } else if ((v1 == null && v2 != null) || (v1 != null && v2 == null)) {
            return false;
        }
        return Arrays.equals(v1, v2);
    }

    public static int compareBytes(byte[] v1, byte[] v2) {
        if (v1 == null && v2 == null) {
            return 0;
        } else if (v1 == null) {
            return -1;
        } else if (v2 == null) {
            return 1;
        } else {
            return Arrays.compare(v1, v2);
        }
    }

    public static boolean checkBlob(Blob v1, Blob v2) throws SQLException {
        if (v1 == null && v2 == null) {
            return true;
        } else if ((v1 == null && v2 != null) || (v1 != null && v2 == null)) {
            return false;
        }
        if (v1.length() != v2.length()) {
            return false;
        }
        return Arrays.equals(v1.getBytes(1, (int)v1.length()),
                              v2.getBytes(1, (int)v2.length()));
    }

    public static int compareBlob(Blob v1, Blob v2) throws SQLException {
        long len1 = 0, len2 = 0;
        if (v1 != null) {
            len1 = v1.length();
        }
        if (v2 != null) {
            len2 = v2.length();
        }
        if (len1 == 0 && len2 == 0) {
            return 0;
        } else if (len1 > 0 && len2 == 0) {
            return 1;
        } else if (len1 == 0 && len2 > 0) {
            return -1;
        } else {
            return Arrays.compare(v1.getBytes(0, (int)len1),
                                  v2.getBytes(0, (int)len2));
        }
    }

    public static boolean checkClob(Clob v1, Clob v2) throws SQLException {
        if (v1 == null && v2 == null) {
            return true;
        } else if ((v1 == null && v2 != null) || (v1 != null && v2 == null)) {
            return false;
        }
        if (v1.length() != v2.length()) {
            return false;
        }
        String str1 = v1.getSubString(1, (int)v1.length());
        String str2 = v2.getSubString(1, (int)v1.length());
        return str1.equals(str2);
    }

    public static int compareClob(Clob v1, Clob v2) throws SQLException {
        long len1 = 0, len2 = 0;
        if (v1 != null) {
            len1 = v1.length();
        }
        if (v2 != null) {
            len2 = v2.length();
        }
        if (len1 == 0 && len2 == 0) {
            return 0;
        } else if (len1 > 0 && len2 == 0) {
            return 1;
        } else if (len1 == 0 && len2 > 0) {
            return -1;
        } else {
            return v1.getSubString(0, (int)len1).compareTo(
                v2.getSubString(0, (int)len2));
        }
    }

    // check if the records are same.
    public static boolean checkRecordMap(Map<String, Object> map1,
                                         Map<String, Object> map2,
                                         String[] columns, int []types) throws SQLException {
        for (int i = 1; i <= types.length; i++) {
            int t = types[i-1];
            switch(t) {
                case Types.BIGINT:
                case Types.INTEGER:
                case Types.SMALLINT:
                case Types.TINYINT:
                    Long lv1 = (Long)map1.get(columns[i-1]);
                    Long lv2 = (Long)map2.get(columns[i-1]);
                    if (lv1.longValue() != lv2.longValue()) {
                        return false;
                    }
                    break;
                case Types.FLOAT:
                case Types.DOUBLE:
                case Types.DECIMAL:
                case Types.NUMERIC:
                    Double dv1 = (Double)map1.get(columns[i-1]);
                    Double dv2 = (Double)map2.get(columns[i-1]);
                    if (dv1.doubleValue() != dv2.doubleValue()) {
                        return false;
                    }
                    break;
                case Types.BOOLEAN:
                case Types.BIT:
                    Boolean bv1 = (Boolean)map1.get(columns[i-1]);
                    Boolean bv2 = (Boolean)map2.get(columns[i-1]);
                    if (bv1.booleanValue() != bv2.booleanValue()) {
                        return false;
                    }
                    break;
                case Types.DATE:
                    Date date1 = (Date)map1.get(columns[i-1]);
                    Date date2 = (Date)map2.get(columns[i-1]);
                    if (!checkDate(date1, date2)) {
                        return false;
                    }
                    break;
                case Types.TIME:
                case Types.TIME_WITH_TIMEZONE:
                    Time time1 = (Time)map1.get(columns[i-1]);
                    Time time2 = (Time)map2.get(columns[i-1]);
                    if (!checkTime(time1, time2)) {
                        return false;
                    }
                    break;
                case Types.TIMESTAMP:
                case Types.TIMESTAMP_WITH_TIMEZONE:
                    Timestamp ts1 = (Timestamp)map1.get(columns[i-1]);
                    Timestamp ts2 = (Timestamp)map2.get(columns[i-1]);
                    if (!checkTimestamp(ts1, ts2)) {
                        return false;
                    }
                    break;
                case Types.NCHAR:
                case Types.LONGNVARCHAR:
                case Types.NVARCHAR:
                case Types.CHAR:
                case Types.VARCHAR:
                case Types.LONGVARCHAR:
                    String str1 = (String)map1.get(columns[i-1]);
                    String str2 = (String)map2.get(columns[i-1]);
                    if (!checkString(str1, str2)) {
                        return false;
                    }
                    break;
                case Types.BINARY:
                case Types.VARBINARY:
                    byte[] bytes1 = (byte[])map1.get(columns[i-1]);
                    byte[] bytes2 = (byte[])map2.get(columns[i-1]);
                    if (!checkBytes(bytes1, bytes2)) {
                        return false;
                    }
                   break;
                case Types.BLOB:
                    Blob blob1 = (Blob)map1.get(columns[i-1]);
                    Blob blob2 = (Blob)map2.get(columns[i-1]);
                    if (!checkBlob(blob1, blob2)) {
                        return false;
                    }
                    break;
                case Types.CLOB:
                    Clob clob1 = (Clob)map1.get(columns[i-1]);
                    Clob clob2 = (Clob)map2.get(columns[i-1]);
                    if (!checkClob(clob1, clob2)) {
                        return false;
                    }
                    break;
                case Types.NCLOB:
                    NClob nclob1 = (NClob)map1.get(columns[i-1]);
                    NClob nclob2 = (NClob)map2.get(columns[i-1]);
                    if (!checkClob(nclob1, nclob2)) {
                        return false;
                    }
                    break;
            }
        }
        return true;
    }

    public static int compare_Resultset_Record(ResultSet r1, ResultSet r2, int[] types, String[] orderbys) {
           // TODO: add the logic
           return -1;
    }

    public static boolean check_Resultset_Record(ResultSet r1, ResultSet rs2, int[] types) {
        return false;
    }

    public static boolean checkRecord_MySQL_Klustron(ResultSet rs1, ResultSet rs2, int[] types) throws SQLException {
        for (int i = 1; i <= types.length; i++) {
            int t = types[i-1];
            switch(t) {
                case Types.BIGINT:
                case Types.INTEGER:
                case Types.SMALLINT:
                case Types.TINYINT:
                    long iv1 = rs1.getLong(i);
                    long iv2 = rs2.getLong(i);
                    if (iv1 != iv2) {
                        return false;
                    }
                    break;
                case Types.FLOAT:
                case Types.DOUBLE:
                case Types.DECIMAL:
                case Types.NUMERIC:
                    double dv1 = rs1.getDouble(i);
                    double dv2 = rs2.getDouble(i);
                    if (dv1 != dv2) {
                        return false;
                    }
                    break;
                case Types.BOOLEAN:
                case Types.BIT:
                    boolean bv1 = rs1.getBoolean(i);
                    boolean bv2 = rs2.getBoolean(i);
                    if (bv1 != bv2) {
                        return false;
                    }
                    break;
                case Types.DATE:
                    Date date1 = rs1.getDate(i);
                    Date date2 = rs2.getDate(i);
                    if (!checkDate(date1, date2)) {
                        return false;
                    }
                    break;
                case Types.TIME:
                case Types.TIME_WITH_TIMEZONE:
                    Time tv1 = rs1.getTime(i);
                    Time tv2 = rs2.getTime(i);
                    if (!checkTime(tv1, tv2)) {
                        return false;
                    }
                    break;
                case Types.TIMESTAMP:
                case Types.TIMESTAMP_WITH_TIMEZONE:
                    Timestamp tsv1 = rs1.getTimestamp(i);
                    Timestamp tsv2 = rs2.getTimestamp(i);
                    if (!checkTimestamp(tsv1, tsv2)) {
                        return false;
                    }
                    break;
                case Types.NCHAR:
                case Types.LONGNVARCHAR:
                case Types.NVARCHAR:
                    String nstrv1 = rs1.getNString(i);
                    String nstrv2 = rs2.getNString(i);
                    if (!checkString(nstrv1, nstrv2)) {
                        return false;
                    }
                    break;
                case Types.CHAR:
                case Types.VARCHAR:
                case Types.LONGVARCHAR:
                    String strv1 = rs1.getString(i);
                    String strv2 = rs1.getString(i);
                    if (!checkString(strv1, strv2)) {
                        return false;
                    }
                    break;
                case Types.BINARY:
                case Types.VARBINARY:
                   byte[] bytes1 = rs1.getBytes(i);
                   byte[] bytes2 = rs2.getBytes(i);
                   if (!checkBytes(bytes1, bytes2)) {
                       return false;
                   }
                   break;
                case Types.BLOB:
                    Blob blob1 = rs1.getBlob(i);
                    Blob blob2 = rs2.getBlob(i);
                    if (!checkBlob(blob1, blob2)) {
                        return false;
                    }
                    break;
                case Types.CLOB:
                    Clob clob1 = rs1.getClob(i);
                    Clob clob2 = rs2.getClob(i);
                    if (!checkClob(clob1, clob2)) {
                        return false;
                    }
                    break;
                case Types.NCLOB:
                    NClob nclob1 = rs1.getNClob(i);
                    NClob nclob2 = rs2.getNClob(i);
                    if (!checkClob(nclob1, nclob2)) {
                        return false;
                    }
                    break;
            }
        }
        return true;
    }

    public static CheckResult check_MySQL_Klustron(ResultSet rs1, ResultSet rs2,
                                                   BatchParam bparam) throws SQLException {
        String[] columns = DatabaseUtil.getColumnNameArray(rs1);
        int[] colTypes = DatabaseUtil.getColumnTypeArray(rs2);
        boolean isSame = true;
        String info = "Records are same";
        while(true) {
            boolean has1 = rs1.next();
            boolean has2 = rs2.next();
            bparam.incrCount();
            bparam.handleSleep();
            if (has1 && has2) {
                isSame = checkRecord_MySQL_Klustron(rs1, rs2, colTypes);
                if (!isSame) {
                    info = String.format(
                        "the record are different, record in source is:%s, record in target is:%s",
                        SqlResultHelper.getRecordAsString(rs1, columns, false),
                        SqlResultHelper.getRecordAsString(rs2, columns, false));
                    break;
                }
            } else if (has1 && !has2) {
                info = String.format("the record exists in source but not in target: %s",
                                     SqlResultHelper.getRecordAsString(rs1, columns, true));
                isSame = false;
                break;
            } else if (!has1 && has2) {
                info = String.format("the record exists in target but not in source: %s",
                                     SqlResultHelper.getRecordAsString(rs2, columns, true));
                isSame = false;
                break;
            } else { // done, and same.
                break;
            }
        }
        return new CheckResult(isSame, info);
    }

    public static int compareRecord_MySQL_Klustron(ResultSet rs1, ResultSet rs2, int[] types) throws SQLException {
        for (int i = 1; i <= types.length; i++) {
            int t = types[i-1];
            int cmp = 0;
            switch(t) {
                case Types.BIGINT:
                case Types.INTEGER:
                case Types.SMALLINT:
                case Types.TINYINT:
                    long iv1 = rs1.getLong(i);
                    long iv2 = rs2.getLong(i);
                    cmp = Long.compare(iv1, iv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.FLOAT:
                case Types.DOUBLE:
                case Types.DECIMAL:
                case Types.NUMERIC:
                    double dv1 = rs1.getDouble(i);
                    double dv2 = rs2.getDouble(i);
                    cmp = Double.compare(dv1, dv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.BOOLEAN:
                case Types.BIT:
                    boolean bv1 = rs1.getBoolean(i);
                    boolean bv2 = rs2.getBoolean(i);
                    cmp = Boolean.compare(bv1, bv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.DATE:
                    Date date1 = rs1.getDate(i);
                    Date date2 = rs2.getDate(i);
                    cmp = compareDate(date1, date2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.TIME:
                case Types.TIME_WITH_TIMEZONE:
                    Time tv1 = rs1.getTime(i);
                    Time tv2 = rs2.getTime(i);
                    cmp = compareTime(tv1, tv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.TIMESTAMP:
                case Types.TIMESTAMP_WITH_TIMEZONE:
                    Timestamp tsv1 = rs1.getTimestamp(i);
                    Timestamp tsv2 = rs2.getTimestamp(i);
                    cmp = compareTimestamp(tsv1, tsv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.NCHAR:
                case Types.LONGNVARCHAR:
                case Types.NVARCHAR:
                    String nstrv1 = rs1.getNString(i);
                    String nstrv2 = rs2.getNString(i);
                    cmp = compareString(nstrv1, nstrv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.CHAR:
                case Types.VARCHAR:
                case Types.LONGVARCHAR:
                    String strv1 = rs1.getString(i);
                    String strv2 = rs1.getString(i);
                    cmp = compareString(strv1, strv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.BINARY:
                case Types.VARBINARY:
                   byte[] bytes1 = rs1.getBytes(i);
                   byte[] bytes2 = rs2.getBytes(i);
                   cmp = compareBytes(bytes1, bytes2);
                   if (cmp != 0) {
                       return cmp;
                   }
                   break;
                case Types.BLOB:
                    Blob blob1 = rs1.getBlob(i);
                    Blob blob2 = rs2.getBlob(i);
                    cmp = compareBlob(blob1, blob2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.CLOB:
                    Clob clob1 = rs1.getClob(i);
                    Clob clob2 = rs2.getClob(i);
                    cmp = compareClob(clob1, clob2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.NCLOB:
                    NClob nclob1 = rs1.getNClob(i);
                    NClob nclob2 = rs2.getNClob(i);
                    cmp = compareClob(nclob1, nclob2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
            }
        }
        return 0;
    }

    public static int compare_MySQL_Klustron(ResultSet rs1, ResultSet rs2, BatchParam bparam, DiffParam dparam) throws SQLException {
        int[] coltypes = DatabaseUtil.getColumnTypeArray(rs1);
        String[] colnames1 = DatabaseUtil.getColumnNameArray(rs1);
        String[] colnames2 = DatabaseUtil.getColumnNameArray(rs2);
        boolean has1 = rs1.next(), has2 = rs2.next();
        int diffcnt = 0;
        int threshold = dparam.getTableMax();
        while (diffcnt < threshold && has1 && has2) {
            int cmp = compareRecord_MySQL_Klustron(rs1, rs2, coltypes);
            bparam.incrCount();
            bparam.handleSleep();
            if (cmp < 0) {
                String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
                System.out.printf("record exists in source, but not in target:%s\n", recstr);
                has1 = rs1.next();
                diffcnt++;
            } else if (cmp > 0) {
                String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                System.out.printf("record exists in target, but not in source:%s\n", recstr);
                has1 = rs2.next();
                diffcnt++;
            } else {
                has1 = rs1.next();
                has2 = rs2.next();
            }
        }
        while (diffcnt < threshold && has1) {
            String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
            System.out.printf("record exists in source, but not in target:%s\n", recstr);
            has1 = rs1.next();
            diffcnt++;
            bparam.incrCount();
            bparam.handleSleep();
        }
        while (diffcnt < threshold && has2) {
            String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
            System.out.printf("record exists in target, but not in source:%s\n", recstr);
            has1 = rs2.next();
            diffcnt++;
            bparam.incrCount();
            bparam.handleSleep();
        }
        dparam.addToTotalMax(diffcnt);
        return diffcnt;
    }


    // Stop at the first records different.
    // Notice the could be identical record in klustron side, because of cdc interrupt.
    // bparam is not used currently.
    public static CheckResult check_TDEngine_Klustron(ResultSet rs1, ResultSet rs2, BatchParam bparam) throws SQLException {
        int[] coltypes = DatabaseUtil.getColumnTypeArray(rs1);
        String[] colnames1 = DatabaseUtil.getColumnNameArray(rs1);
        String[] colnames2 = DatabaseUtil.getColumnNameArray(rs2);
        String info = "Records are same";
        boolean same = true;
        boolean has1 = rs1.next(), has2 = rs2.next();
        Map<String, Object> prevrec2 = null;
        while (has1 && has2) {
            Map<String, Object> rec2 = SqlResultHelper.getRecordMap(rs2, colnames2, coltypes);
            if (prevrec2 != null && SqlResultComparator.checkRecordMap(rec2, prevrec2, colnames2, coltypes)) {
                String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                System.out.printf("The record is duplicate in target: %s\n", recstr);
                has2 = rs2.next();
                continue;
            }
            prevrec2 = rec2;
            Map<String, Object> rec1 = SqlResultHelper.getRecordMap(rs1, colnames1, coltypes);
            same = SqlResultComparator.checkRecordMap(rec1, rec2, colnames1, coltypes);
            if (!same) {
                  String recstr1 = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
                  String recstr2 = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                  info = String.format("The record in source is %s, but in target is:%s \n", recstr1, recstr2);
                  break;
            }
            has1 = rs1.next();
            has2 = rs2.next();
        }
        if (has1) {
            String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
            info = String.format("record exists in source, but not in target:%s\n", recstr);
            same = false;
        }
        if (has2) {
            String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
            info = String.format("record exists in target, but not in source:%s\n", recstr);
            same = false;
        }
        return new CheckResult(same, info);
    }
    // Compare the Results from TDEngine to Klustron
    // Notice, because of cdc can interrupted during sync,
    // so there can be two(or more) identical records in klustron site,
    // and this should be ignored.
    // The two result sets should be generated by a sql with order by.
    // bparam is not used currently.
    public static int compare_TDEngine_Klustron(ResultSet rs1, ResultSet rs2, BatchParam bparam, DiffParam dparam) throws Exception {
        int[] coltypes = DatabaseUtil.getColumnTypeArray(rs1);
        String[] colnames1 = DatabaseUtil.getColumnNameArray(rs1);
        String[] colnames2 = DatabaseUtil.getColumnNameArray(rs2);
        boolean has1 = rs1.next(), has2 = rs2.next();
        Timestamp prev2 = null;
        int diffcnt = 0;
        int threshold = dparam.getTableMax();
        while (diffcnt < threshold && has1 && has2) {
            Timestamp ts2 = rs2.getTimestamp(1);
            if (prev2 != null && ts2.equals(prev2)) {
                has2 = rs2.next();
                continue;
            }
            prev2 = ts2;
            Timestamp ts1 = rs1.getTimestamp(1);
            int cmp = ts1.compareTo(ts2);
            if (cmp < 0) {
                String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
                System.out.printf("record exists in source, but not in target:%s\n", recstr);
                has1 = rs1.next();
                diffcnt++;
            } else if (cmp > 0) {
                String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                System.out.printf("record exists in target, but not in source:%s\n", recstr);
                has1 = rs2.next();
                diffcnt++;
            } else {
                has1 = rs1.next();
                has2 = rs2.next();
            }
        }
        while (diffcnt < threshold && has1) {
            String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
            System.out.printf("record exists in source, but not in target:%s\n", recstr);
            has1 = rs1.next();
            diffcnt++;
        }
        while (diffcnt < threshold && has2) {
            String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
            System.out.printf("record exists in target, but not in source:%s\n", recstr);
            has1 = rs2.next();
            diffcnt++;
        }
        return diffcnt;
    }
}
