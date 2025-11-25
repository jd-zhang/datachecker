package com.klustron.db;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Ref;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.OffsetTime;

public class SqlResultDumper {

    public static void DumpResultToStream(ResultSet rs,
                                          PrintStream ps,
                                          boolean withcol)
        throws SQLException {
        ResultSetMetaData rsmeta = rs.getMetaData();
        String[] columns = DatabaseUtil.getColumnNameArray(rs);
        String colstr = String.join(",", columns);
        int cnt = rsmeta.getColumnCount();
        while (rs.next()) {
            if (withcol) {
                ps.printf("<%s>: ", colstr);
            }
            for (int i = 1; i <= cnt; i++) {
                if (i > 1) {
                    ps.print(",");
                }
                ps.print(rs.getString(i));
            }
            ps.println();
        }
    }

    public static void DumpResultToFile(ResultSet rs,
                                        String path,
                                        boolean withcol) {
        try {
            PrintStream ps = new PrintStream(new FileOutputStream(new File(path)));
            DumpResultToStream(rs, ps, withcol);
            ps.close();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    public static void DumpResultToFile(Connection conn,
                                        String sql,
                                        String path,
                                        boolean withcol) {
        try {
            PrintStream ps = new PrintStream(new FileOutputStream(new File(path)));
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);
            DumpResultToStream(rs, ps, withcol);
            ps.close();
            rs.close();
            st.close();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    public static void dumpResultToPreparedStatement(ResultSet rs,
                                                     PreparedStatement ps,
                                                     int[] types)
        throws SQLException {
        for (int i = 1; i <= types.length; i++) {
            int t = types[i-1];
            switch(t) {
                case Types.ARRAY: // 1
                    Array v1 = rs.getArray(i);
                    if (rs.wasNull() || v1 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setArray(i, v1);
                    break;
                case Types.BIGINT: // 2
                    long v2 = rs.getLong(i);
                    if (rs.wasNull()) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setLong(i, v2);
                    break;
                case Types.BINARY: // 3
                case Types.VARBINARY:// 38
                    byte[] v3 = rs.getBytes(i);
                    if (rs.wasNull() || v3 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setBytes(i, v3);
                    break;
                case Types.BLOB:// 5
                case Types.LONGVARBINARY:// 18
                    Blob v5 = rs.getBlob(i);
                    if (rs.wasNull() || v5 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setBlob(i, v5);
                    break;
                case Types.BIT: // 4
                case Types.BOOLEAN:// 6
                    boolean v4 = rs.getBoolean(i);
                    if (rs.wasNull()) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setBoolean(i, v4);
                    break;
                case Types.CHAR:// 7
                case Types.VARCHAR:// 39
                case Types.NCHAR:// 20
                case Types.NVARCHAR:// 24
                case Types.DATALINK:// 9
                case Types.DISTINCT:// 12
                    String v7 = rs.getString(i);
                    if (rs.wasNull() || v7 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setString(i, v7);
                    break;
                case Types.CLOB:// 8
                case Types.NCLOB:// 21
                case Types.LONGVARCHAR:// 19
                case Types.LONGNVARCHAR:// 17
                    Clob v6 = rs.getClob(i);
                    if (rs.wasNull() || v6 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setClob(i, v6);
                    break;
                case Types.DATE:// 10
                    Date v10 = rs.getDate(i);
                    if (rs.wasNull() || v10 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setDate(i, v10);
                    break;
                case Types.DECIMAL:// 11
                case Types.NUMERIC:// 23
                    BigDecimal v11 = rs.getBigDecimal(i);
                    if (rs.wasNull() || v11 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setBigDecimal(i, v11);
                    break;
                case Types.DOUBLE:// 13
                    double v13 = rs.getDouble(i);
                    if (rs.wasNull()) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setDouble(i, v13);
                    break;
                case Types.FLOAT:// 14
                case Types.REAL:// 26
                    float v14 = rs.getFloat(i);
                    if (rs.wasNull()) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setFloat(i, v14);
                    break;
                case Types.INTEGER:// 15
                    int v15 = rs.getInt(i);
                    if (rs.wasNull()) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setInt(i, v15);
                    break;
                case Types.JAVA_OBJECT:// 16
                case Types.OTHER:// 25
                case Types.STRUCT:// 32
                    Object v16 = rs.getObject(i);
                    if (rs.wasNull() || v16 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setObject(i, v16, t);
                    break;
                case Types.NULL:// 22
                    ps.setNull(i, t);
                    break;
                case Types.REF:// 27
                    Ref v27 = rs.getRef(i);
                    if (rs.wasNull() || v27 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setRef(i, v27);
                    break;
                case Types.REF_CURSOR:// 28
                    throw new RuntimeException("REF_CURSOR type is not supported!");
                case Types.ROWID:// 29
                    RowId v29 = rs.getRowId(i);
                    if (rs.wasNull() || v29 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setRowId(i, v29);
                    break;
                case Types.SMALLINT:// 30
                    short v30 = rs.getShort(i);
                    if (rs.wasNull()) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setShort(i, v30);
                    break;
                case Types.SQLXML:// 31
                    SQLXML v31 = rs.getSQLXML(i);
                    if (rs.wasNull() || v31 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setSQLXML(i, v31);
                    break;
                case Types.TIME:// 33
                    Time v33 = rs.getTime(i);
                    if (rs.wasNull() || v33 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setTime(i, v33);
                    break;
                case Types.TIMESTAMP:// 34
                    Timestamp v34 = rs.getTimestamp(i);
                    if (rs.wasNull() || v34 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setTimestamp(i, v34);
                    break;
                case Types.TIMESTAMP_WITH_TIMEZONE:// 35
                    OffsetDateTime v35 = rs.getObject(i, OffsetDateTime.class);
                    if (rs.wasNull() || v35 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setObject(i, v35);
                    break;
                case Types.TIME_WITH_TIMEZONE:// 36
                    OffsetTime  v36 = rs.getObject(i, OffsetTime .class);
                    if (rs.wasNull() || v36 == null) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setObject(i, v36);
                    break;
                case Types.TINYINT:// 37
                    byte v37 = rs.getByte(i);
                    if (rs.wasNull()) {
                        ps.setNull(i, t);
                        break;
                    }
                    ps.setByte(i, v37);
                    break;
            }
        }
    }

    public static void test1() throws Exception {
        File curFile = new File(".");
        System.out.printf("current directory:%s%n", curFile.getAbsolutePath());
        Connection conn = MysqlHelper.getMySQLConnection("192.168.0.16",
               3306, "cdcuser", "cdcpasswd", "cdcdb");
        DumpResultToFile(conn, "select * from t1", "dump1", true);
        conn.close();
    }

    public static void test2() throws Exception {
        File curFile = new File(".");
        System.out.printf("current directory:%s%n", curFile.getAbsolutePath());
        Connection conn = MysqlHelper.getMySQLConnection("192.168.0.16",
               3306, "cdcuser", "cdcpasswd", "cdcdb");
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery("select * from t1");
        String[] columns = DatabaseUtil.getColumnNameArray(rs);
        rs.next();
        String str1 = SqlResultHelper.getRecordAsString(rs, columns, false);
        System.out.printf("str1:%s\n", str1);
        rs.next();
        String str2 = SqlResultHelper.getRecordAsString(rs, columns, true);
        System.out.printf("str2:%s\n", str2);
        rs.close();
        st.close();
        conn.close();
    }


    public static void main(String[] args) throws Exception {
        test2();
    }
}
