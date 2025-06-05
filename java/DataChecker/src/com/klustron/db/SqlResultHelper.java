package com.klustron.db;

import java.io.StringWriter;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.NClob;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

public class SqlResultHelper {

    public static String getRecordAsString(ResultSet rs, String[] colnames,
                                           boolean withcol) throws SQLException {
        StringWriter sw = new StringWriter();
        if (withcol) {
            sw.write("[");
            sw.write(String.join(",", colnames));
            sw.write("]");
            sw.write(": ");
        }
        for (int i = 1; i <= colnames.length; i++) {
            if (i > 1) {
                sw.write(",");
            }
            sw.write(rs.getString(i));
        }
        return sw.toString();
    }

    // the caller should make sure the rs can fetch record.
    public static Map<String, String> getRecordStringMap(ResultSet rs,
                                                   String[] columns) throws SQLException {
        Map<String, String> recmap = new HashMap<>();
        for (int i = 1; i <= columns.length; i++) {
            recmap.put(columns[i-1], rs.getString(i));
        }
        return recmap;
    }

    public static Map<String, Object> getRecordMap(ResultSet rs,
                                                   String[] columns, int[] types) throws SQLException {
        Map<String, Object> recmap = new HashMap<>();
        for (int i = 1; i <= types.length; i++) {
            int t = types[i-1];
            switch(t) {
                case Types.BIGINT:
                case Types.INTEGER:
                case Types.SMALLINT:
                case Types.TINYINT:
                    long iv1 = rs.getLong(i);
                    recmap.put(columns[i-1], iv1);
                    break;
                case Types.FLOAT:
                case Types.DOUBLE:
                case Types.DECIMAL:
                case Types.NUMERIC:
                    double dv1 = rs.getDouble(i);
                    recmap.put(columns[i-1], dv1);
                    break;
                case Types.BOOLEAN:
                case Types.BIT:
                    boolean bv1 = rs.getBoolean(i);
                    recmap.put(columns[i-1], bv1);
                    break;
                case Types.DATE:
                    Date date1 = rs.getDate(i);
                    recmap.put(columns[i-1], date1);
                    break;
                case Types.TIME:
                case Types.TIME_WITH_TIMEZONE:
                    Time tv1 = rs.getTime(i);
                    recmap.put(columns[i-1], tv1);
                    break;
                case Types.TIMESTAMP:
                case Types.TIMESTAMP_WITH_TIMEZONE:
                    Timestamp tsv1 = rs.getTimestamp(i);
                    recmap.put(columns[i-1], tsv1);
                    break;
                case Types.NCHAR:
                case Types.LONGNVARCHAR:
                case Types.NVARCHAR:
                    String nstrv1 = rs.getNString(i);
                    recmap.put(columns[i-1], nstrv1);
                    break;
                case Types.CHAR:
                case Types.VARCHAR:
                case Types.LONGVARCHAR:
                    String strv1 = rs.getString(i);
                    recmap.put(columns[i-1], strv1);
                    break;
                case Types.BINARY:
                case Types.VARBINARY:
                   byte[] bytes1 = rs.getBytes(i);
                   recmap.put(columns[i-1], bytes1);
                   break;
                case Types.BLOB:
                    Blob blob1 = rs.getBlob(i);
                    recmap.put(columns[i-1], blob1);
                    break;
                case Types.CLOB:
                    Clob clob1 = rs.getClob(i);
                    recmap.put(columns[i-1], clob1);
                    break;
                case Types.NCLOB:
                    NClob nclob1 = rs.getNClob(i);
                    recmap.put(columns[i-1], nclob1);
                    break;
            }
        }
        return recmap;
    }



}
