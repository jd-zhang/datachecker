package com.klustron.db;

import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Properties;
import java.util.Set;

import com.klustron.LimitArg;
import com.klustron.TDEngineV2CheckParam;
import com.taosdata.jdbc.TSDBDriver;

public class TDEngineHelperV2 {
    static {
        try {
            Class.forName("com.taosdata.jdbc.TSDBDriver");
        } catch (Exception ex) {
        }
    }

    public static Connection getTDEngineConnection(String host,
                                                int port,
                                                String user,
                                                String password,
                                                String dbname) {
             String proto = "TAOS";
             Properties props = new Properties();
             props.setProperty("user", user);
             props.setProperty("password", password);
             props.setProperty(TSDBDriver.PROPERTY_KEY_CHARSET, "UTF-8");
             props.setProperty(TSDBDriver.PROPERTY_KEY_LOCALE, "en_US.UTF-8");
             props.setProperty(TSDBDriver.PROPERTY_KEY_TIME_ZONE, "UTC-8");
             String url = "jdbc:" + proto+"://" + host + ":" + port + "/" + dbname;
             try {
                 return DriverManager.getConnection(url, props);
             } catch (Exception ex) {
                 ex.printStackTrace();
                 return null;
             }
         }

    public static List<String> getSTableNames(Statement st) throws SQLException {
        String sql = "show stables";
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString(1));
        }
        rs.close();
        return res;
    }

    public static Map<String, String> getColumnTypeNameMap(Statement st,
         String tbname) throws SQLException {
        String sql = String.format("describe %s", tbname);
        ResultSet rs = st.executeQuery(sql);
        Map<String, String> res = new HashMap<>();
        while (rs.next()) {
            res.put(rs.getString(1), rs.getString(2));
        }
        rs.close();
        return res;
    }

    public static Map<String, Integer> getColumnTypeMap(Statement st,
                                                           String tbname)
        throws SQLException {
        String sql = String.format("select * from %s limit 1", tbname);
        ResultSet rs = st.executeQuery(sql);
        Map<String, Integer> res = DatabaseUtil.getColumnTypeMap(rs);
        rs.close();
        return res;
    }


    public static List<String> getColumnNamesList(Statement st,
         String tbname) throws SQLException {
        String sql = String.format("describe %s", tbname);
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString(1));
        }
        rs.close();
        return res;
    }

    public static String[] getColumnNamesArray(Statement st,
         String tbname) throws SQLException {
        List<String> colist = getColumnNamesList(st, tbname);
        String[] arr = new String[colist.size()];
        int idx = 0;
        for (String col : colist) {
            arr[idx] = col;
            idx++;
        }
        return arr;
    }

    public static List<String> getTagColumnNamesList(Statement st,
         String tbname) throws SQLException {
        String sql = String.format("describe %s", tbname);
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            String note = rs.getString(4);
            if (note != null && note.equalsIgnoreCase("TAG")) {
                res.add(rs.getString(1));
            }
        }
        rs.close();
        return res;
    }

    public static String[] getTagColumnNamesArray(Statement st,
         String tbname) throws SQLException {
        List<String> colist = getTagColumnNamesList(st, tbname);
        String[] arr = new String[colist.size()];
        int idx = 0;
        for (String col : colist) {
            arr[idx] = col;
            idx++;
        }
        return arr;
    }

    public static void getTables(Statement st, List<String> reglist,
                                 Map<String, List<String>> stablemap) throws SQLException {
        String sql = String.format("show tables");
        ResultSet rs = st.executeQuery(sql);
        while (rs.next()) {
            String tbname = rs.getString(1);
            String stbname = rs.getString(4);
            if (rs.wasNull() || stbname == null || stbname.equals("")) {
                // means it is a regular table.
                reglist.add(tbname);
            } else {
                List<String> lst = null;
                if (stablemap.containsKey(stbname)) {
                    lst = stablemap.get(stbname);
                } else {
                    lst = new ArrayList<String>();
                    stablemap.put(stbname, lst);
                }
                lst.add(tbname);
            }
        }
        rs.close();
    }

    public static List<String> getSubTableNamesUsingPrefix(Statement st,
         String prefix) throws SQLException {
        String sql = String.format("show tables like '%s%%'", prefix);
        ResultSet rs = st.executeQuery(sql);
        List<String> res = new ArrayList<>();
        while (rs.next()) {
             res.add(rs.getString(1));
        }
        rs.close();
        return res;
    }


    // Map of TDEngine 2 types to Java
    // https://docs.taosdata.com/2.4/reference/connector/java/
    //    TDengine DataType    JDBCType （driver 版本 >= 2.0.24）
    //            TIMESTAMP    java.sql.Timestamp
    //            INT java.lang.Integer
    //            BIGINT   java.lang.Long
    //            FLOAT   java.lang.Float
    //            DOUBLE   java.lang.Double
    //            SMALLINT     java.lang.Short
    //            TINYINT  java.lang.Byte
    //            BOOL     java.lang.Boolean
    //            BINARY   byte array
    //            NCHAR   java.lang.String
    //            JSON      java.lang.String
    public static String generateWhere(ResultSet tdrs, String[] cols) throws SQLException {
        String[] conds = new String[cols.length];
        ResultSetMetaData rsmeta = tdrs.getMetaData();
        boolean hasrec = tdrs.next();
        if (!hasrec) {
            throw new SQLException("Bad result to genereate where condition");
        }
        for (int i = 1; i <= cols.length; i++) {
            int type = rsmeta.getColumnType(i);
            switch(type) {
                case Types.INTEGER:
                case Types.TINYINT:
                case Types.SMALLINT:
                case Types.BIGINT:
                    conds[i-1] = String.format("%s=%d", cols[i-1], tdrs.getLong(i));
                    break;
                case Types.FLOAT:
                    conds[i-1] = String.format("%s=%f", cols[i-1], tdrs.getFloat(i));
                    break;
                case Types.DOUBLE:
                    conds[i-1] = String.format("%s=%f", cols[i-1], tdrs.getDouble(i));
                    break;
                case Types.NCHAR:
                    String nstr1 = tdrs.getNString(i);
                    if (nstr1 == null || tdrs.wasNull()) {
                        conds[i-1] = String.format("%s is NULL", cols[i-1]);
                    } else {
                        conds[i-1] = String.format("%s='%s'", cols[i-1], nstr1);
                    }
                    break;
                case Types.BOOLEAN:
                    conds[i-1] = String.format("%s=%s", cols[i-1], tdrs.getString(i));
                    break;
                case Types.BINARY:
                case Types.TIMESTAMP:
                case Types.VARCHAR:
                case Types.LONGNVARCHAR:
                case Types.OTHER:
                    String str = tdrs.getString(i);
                    if (str == null || tdrs.wasNull()) {
                        conds[i-1] = String.format("%s is NULL", cols[i-1]);
                    } else {
                        conds[i-1] = String.format("%s collate utf8mb4_bin ='%s' ", cols[i-1], str);
                    }
                    break;
            }
        }
        return String.join(" and ", conds);
    }

    public static boolean checkDouble(double d1, double d2, int dp) {
        double dd = d1 - d2;
        if (dd == 0) {
            return true;
        }
        //double threshold = 1e-13;
        double threshold = Math.pow(10, -dp);
        double absd1 = Math.abs(d1), absd2 = Math.abs(d2);
        double bigdabs = (absd1 > absd2 ? absd1 : absd2);
        return (Math.abs(dd)/bigdabs <= threshold);
    }

    public static boolean checkFloat(float f1, float f2, int dp) {
        double df = f1 - f2;
        if (df == 0) {
            return true;
        }
        double threshold = Math.pow(10, -dp);
        double absf1 = Math.abs(f1), absf2 = Math.abs(f2);
        double bigfabs = (absf1 > absf2 ? absf1 : absf2);
        return (Math.abs(df)/bigfabs <= threshold);
    }

    public static boolean checkRecord_TDEngine_Klustron(ResultSet rs1, ResultSet rs2,
                                                        int[] types, String[] colnames,
                                                        int double_precision,
                                                        boolean debug)
                                                                throws SQLException {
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
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Long.toString(iv1),
                                              Long.toString(iv2));
                        }
                        return false;
                    }
                    break;
                case Types.FLOAT:
                    float fv1 = rs1.getFloat(i);
                    float fv2 = rs2.getFloat(i);
                    if (!checkFloat(fv1, fv2, double_precision)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Float.toString(fv1),
                                              Float.toString(fv2));
                        }
                        return false;
                    }
                    break;
                case Types.DOUBLE:
                    double dv1 = rs1.getDouble(i);
                    double dv2 = rs2.getDouble(i);
                    if (!checkDouble(dv1,dv2,double_precision)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Double.toString(dv1),
                                              Double.toString(dv2));
                        }
                        return false;
                    }
                    break;
                case Types.BOOLEAN:
                    boolean bv1 = rs1.getBoolean(i);
                    boolean bv2 = rs2.getBoolean(i);
                    if (bv1 != bv2) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Boolean.toString(bv1),
                                              Boolean.toString(bv2));
                        }
                        return false;
                    }
                    break;
                case Types.TIMESTAMP:
                    Timestamp tsv1 = rs1.getTimestamp(i);
                    Timestamp tsv2 = rs2.getTimestamp(i);
                    if (!SqlResultComparator.checkTimestamp(tsv1, tsv2)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], tsv1.toString(),
                                              tsv2.toString());
                        }
                        return false;
                    }
                    break;
                case Types.NCHAR:
                case Types.LONGNVARCHAR: // defensive
                case Types.NVARCHAR: // defensive
                    String nstrv1 = rs1.getNString(i);
                    String nstrv2 = rs2.getString(i);
                    if (!SqlResultComparator.checkString(nstrv1, nstrv2)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], nstrv1, nstrv2);
                        }
                        return false;
                    }
                    break;
                case Types.BINARY:
                case Types.VARCHAR: // defensive
                case Types.OTHER: // for json?
                    String strv1 = rs1.getString(i);
                    String strv2 = rs1.getString(i);
                    if (!SqlResultComparator.checkString(strv1, strv2)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], strv1, strv2);
                        }
                        return false;
                    }
                    break;
            }
        }
        return true;
    }


    public static boolean checkRecord_TDEngine_Klustron(ResultSet rs1, List<Object> rs2,
                                                        int[] types, String[] colnames,
                                                        int double_precision,
                                                        boolean debug)
                                                                throws SQLException {
        for (int i = 1; i <= types.length; i++) {
            int t = types[i-1];
            switch(t) {
                case Types.BIGINT:
                case Types.INTEGER:
                case Types.SMALLINT:
                case Types.TINYINT:
                    long iv1 = rs1.getLong(i);
                    long iv2 = (Long)rs2.get(i-1);
                    if (iv1 != iv2) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Long.toString(iv1),
                                              Long.toString(iv2));
                        }
                        return false;
                    }
                    break;
                case Types.FLOAT:
                    float fv1 = rs1.getFloat(i);
                    float fv2 = (Float)rs2.get(i-1);
                    if (!checkFloat(fv1, fv2, double_precision)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Float.toString(fv1),
                                              Float.toString(fv2));
                        }
                        return false;
                    }
                    break;
                case Types.DOUBLE:
                    double dv1 = rs1.getDouble(i);
                    double dv2 = (Double)rs2.get(i-1);
                    if (!checkDouble(dv1,dv2,double_precision)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Double.toString(dv1),
                                              Double.toString(dv2));
                        }
                        return false;
                    }
                    break;
                case Types.BOOLEAN:
                    boolean bv1 = rs1.getBoolean(i);
                    boolean bv2 = (Boolean)rs2.get(i-1);
                    if (bv1 != bv2) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], Boolean.toString(bv1),
                                              Boolean.toString(bv2));
                        }
                        return false;
                    }
                    break;
                case Types.TIMESTAMP:
                    Timestamp tsv1 = rs1.getTimestamp(i);
                    Timestamp tsv2 = (Timestamp)rs2.get(i-1);
                    if (!SqlResultComparator.checkTimestamp(tsv1, tsv2)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], tsv1.toString(),
                                              tsv2.toString());
                        }
                        return false;
                    }
                    break;
                case Types.NCHAR:
                case Types.LONGNVARCHAR: // defensive
                case Types.NVARCHAR: // defensive
                    String nstrv1 = rs1.getNString(i);
                    String nstrv2 = (String)rs2.get(i-1);
                    if (!SqlResultComparator.checkString(nstrv1, nstrv2)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], nstrv1, nstrv2);
                        }
                        return false;
                    }
                    break;
                case Types.BINARY:
                case Types.VARCHAR: // defensive
                case Types.OTHER: // for json?
                    String strv1 = rs1.getString(i);
                    String strv2 = (String)rs2.get(i-1);
                    if (!SqlResultComparator.checkString(strv1, strv2)) {
                        if (debug) {
                            System.out.printf("diff colum name:%s, %s <-> %s\n",
                                              colnames[i-1], strv1, strv2);
                        }
                        return false;
                    }
                    break;
            }
        }
        return true;
    }

    // Stop at the first records different.
    // Notice the could be identical record in klustron side, because of cdc interrupt.
    // bparam is not used currently.
    public static CheckResult check_TDEngine_Klustron(ResultSet rs1, String subtb, String name1,
                                                      ResultSet rs2, String tbname, String name2,
                                                      TDEngineV2CheckParam param,
                                                      LimitArg dupArg) throws SQLException {
        int[] coltypes = DatabaseUtil.getColumnTypeArray(rs1);
        String[] colnames1 = DatabaseUtil.getColumnNameArray(rs1);
        String[] colnames2 = DatabaseUtil.getColumnNameArray(rs2);
        String info = "Records are same";
        long checkcnt = 0;
        boolean same = true;
        boolean has1 = rs1.next(), has2 = rs2.next();
        Timestamp prevts2 = null;
        // String fmt = String.format("0.%sE0", "#".repeat(param.getDoublePrecision() - 1));
        //DecimalFormat df = new DecimalFormat(fmt);
        //df.setRoundingMode(RoundingMode.HALF_UP);
        if (false && param.isCheckDebug()) {
            System.out.printf("[%s] start checking sub table\n", subtb);
        }
        while (has1 && has2) {
            Timestamp ts2 = rs2.getTimestamp(1);
            if (prevts2 != null && SqlResultComparator.checkTimestamp(ts2, prevts2)) {
                if (!dupArg.isEnough()) {
                    String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                    System.out.printf("[%s] The record is duplicate in %s: [%s]\n",
                                  subtb, name2, recstr);
                }
                dupArg.incrCurrent();
                has2 = rs2.next();
                continue;
            }
            prevts2 = ts2;
            checkcnt++;
            same = checkRecord_TDEngine_Klustron(rs1, rs2, coltypes, colnames1,
                                                 param.getDoublePrecision(), true);
            if (!same) {
                  String recstr1 = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
                  String recstr2 = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                  info = String.format("[%s] The record in %s is %s, but in %s is:[%s] \n",
                                       subtb, name1, recstr1, name2, recstr2);
                  break;
            }
            has1 = rs1.next();
            has2 = rs2.next();
        }
        if (has1 && !has2) {
            String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
            info = String.format("[%s] record exists in %s, but not in %s:[%s]\n",
                                 subtb, name1, name2, recstr);
            same = false;
            checkcnt++;
        }
        while (has2 && !has1) {
            Timestamp ts2 = rs2.getTimestamp(1);
            if (prevts2 != null && SqlResultComparator.checkTimestamp(ts2, prevts2)) {
                if (!dupArg.isEnough()) {
                    String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                    System.out.printf("[%s] The record is duplicate in %s: [%s]\n",
                                  subtb, name2, recstr);
                }
                dupArg.incrCurrent();
                has2 = rs2.next();
                continue;
            }
            String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
            info = String.format("[%s] record exists in %s, but not in %s:[%s]\n",
                                 subtb, name2, name1, recstr);
            same = false;
            break;
        }
        if (false && param.isCheckDebug()) {
            System.out.printf("[%s] end checking sub table\n", subtb);
        }
        return new CheckResult(same, info, checkcnt);
    }

    public static Object getValueFromResultSet(ResultSet rs, String colname, int coltype, boolean isklustron)
            throws SQLException {
        switch(coltype) {
            case Types.BIGINT:
            case Types.INTEGER:
            case Types.SMALLINT:
            case Types.TINYINT:
                return rs.getLong(colname);
            case Types.FLOAT:
                return rs.getFloat(colname);
            case Types.DOUBLE:
                return rs.getDouble(colname);
            case Types.BOOLEAN:
                return rs.getBoolean(colname);
            case Types.TIMESTAMP:
                return rs.getTimestamp(colname);
            case Types.NCHAR:
            case Types.LONGNVARCHAR: // defensive
            case Types.NVARCHAR: // defensive
                if (isklustron) {
                    return rs.getString(colname);
                } else {
                    return rs.getNString(colname);
                }
            case Types.BINARY:
            case Types.VARCHAR: // defensive
            case Types.OTHER: // for json?
                return rs.getString(colname);
             default:
                System.out.printf("[%s] Bad case, should not be here!\n", colname);
                throw new RuntimeException("bad column type");
            }
        }

        public static List<Object> getValueListFromResultSet(ResultSet rs, List<String> cols,
                                                             Set<String> excludes,
                                                             Map<String, Integer> typemap,
                                                             boolean isklustron)
        throws SQLException {
            List<Object> reslist = new ArrayList<>();
            for (String col: cols) {
                if (excludes != null && excludes.contains(col)) {
                    continue;
                }
                reslist.add(getValueFromResultSet(rs, col, typemap.get(col), isklustron));
            }
            return reslist;
        }


        public static Map<List<Object>, Map<Timestamp, List<Object>>> getResultAsMap(Statement st,
                                                                                  String sql,
                                                                                  Map<String, Integer> typemap,
                                                                                  List<String> cols,
                                                                                  List<String> mapcols,
                                                                                  List<String> excludes,
                                                                                  LimitArg dupArg,
                                                                                  String name,
                                                                                  boolean isklustron)
            throws SQLException {
        ResultSet rs = DatabaseUtil.getResultSet(st, sql);
        if (rs == null) {
            return null;
        }
        Map<List<Object>, Map<Timestamp, List<Object>>> resmap = new HashMap<>();
        Set<String> exclset = new HashSet<>(excludes);
        exclset.addAll(mapcols);
        //boolean hasprint = false;
        //PrintStream ps = null;
        //try {
        //    ps = new PrintStream(new File("./verbose_out"));
        //} catch(Exception ex) {
        //    throw new RuntimeException(ex);
        //}
        while (rs.next()) {
            List<Object> key = getValueListFromResultSet(rs, mapcols, null, typemap, isklustron);
            Map<Timestamp, List<Object>> submap = resmap.get(key);
            if (submap == null) {
                //ps.printf("adding key: %s\n", key.toString());
                submap = new HashMap<Timestamp, List<Object>>();
                resmap.put(key, submap);
            }
            Timestamp subkey = rs.getTimestamp(1);
            List<Object> subvalue = getValueListFromResultSet(rs, cols, exclset, typemap, isklustron);
            //if(!hasprint) {
            //    System.out.printf("value size:%d\n", subvalue.size());
            //    hasprint = true;
            //}
            if (submap.containsKey(subkey)) {
                if (!dupArg.isEnough()) {
                    System.out.printf("[%s] The record is duplicate: %s\n",
                                  name, subvalue.toString());
                }
                dupArg.incrCurrent();
            } else {
                submap.put(subkey, subvalue);
            }
        }
        //ps.close();
        DatabaseUtil.closeResultSet(rs);
        return resmap;
    }

        // Stop at the first records different.
        // Notice the could be identical record in klustron side, because of cdc interrupt.
        // bparam is not used currently.
        public static CheckResult check_TDEngine_Klustron(ResultSet rs1, String subtb, String name1,
                                                          Map<Timestamp, List<Object>> records,
                                                          String tbname, String name2,
                                                          TDEngineV2CheckParam param) throws SQLException {
            int[] coltypes = DatabaseUtil.getColumnTypeArray(rs1);
            String[] colnames1 = DatabaseUtil.getColumnNameArray(rs1);
            String info = "Records are same";
            long checkcnt = 0;
            boolean same = true;
            boolean has1 = rs1.next();
            // String fmt = String.format("0.%sE0", "#".repeat(param.getDoublePrecision() - 1));
            //DecimalFormat df = new DecimalFormat(fmt);
            //df.setRoundingMode(RoundingMode.HALF_UP);
            if (false && param.isCheckDebug()) {
                System.out.printf("[%s] start checking sub table\n", subtb);
            }
            while (has1) {
                Timestamp ts1 = rs1.getTimestamp(1);
                if (records == null || !records.containsKey(ts1)) {
                    String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
                    info = String.format("[%s] record exists in %s, but not in %s:[%s]\n",
                                         subtb, name1, name2, recstr);
                    same = false;
                    checkcnt++;
                    break;
                }
                checkcnt++;
                List<Object> rec2 = records.get(ts1);
                same = checkRecord_TDEngine_Klustron(rs1, rec2, coltypes, colnames1,
                                                     param.getDoublePrecision(), true);
                if (!same) {
                      String recstr1 = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
                      String recstr2 = rec2.toString();
                      info = String.format("[%s] The record in %s is [%s], but in %s is:%s \n",
                                           subtb, name1, recstr1, name2, recstr2);
                      break;
                }
                has1 = rs1.next();
                records.remove(ts1);
            }
            if (records.size() > 0) {
                Entry<Timestamp, List<Object>> first = records.entrySet().iterator().next();
                String recstr2 = first.getValue().toString();
                info = String.format("[%s] record exists in %s, but not in %s:[%s]\n",
                                     subtb, name2, name1, recstr2);
                same = false;
            }
            if (false && param.isCheckDebug()) {
                System.out.printf("[%s] end checking sub table\n", subtb);
            }
            return new CheckResult(same, info, checkcnt);
        }

    public static int compareRecord_TDEngine_Klustron(ResultSet rs1, ResultSet rs2,
                                                        int[] types, DecimalFormat df)  throws SQLException {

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
                    float fv1 = rs1.getFloat(i);
                    float fv2 = rs2.getFloat(i);
                    cmp = Float.compare(fv1, fv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.DOUBLE:
                    double dv1 = DatabaseUtil.reducePrecision(rs1.getDouble(i), df);
                    double dv2 = DatabaseUtil.reducePrecision(rs2.getDouble(i), df);
                    cmp = Double.compare(dv1, dv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.BOOLEAN:
                    boolean bv1 = rs1.getBoolean(i);
                    boolean bv2 = rs2.getBoolean(i);
                    cmp = Boolean.compare(bv1, bv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.TIMESTAMP:
                    Timestamp tsv1 = rs1.getTimestamp(i);
                    Timestamp tsv2 = rs2.getTimestamp(i);
                    cmp = SqlResultComparator.compareTimestamp(tsv1, tsv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.NCHAR:
                case Types.LONGNVARCHAR: // defensive
                case Types.NVARCHAR: // defensive
                    String nstrv1 = rs1.getNString(i);
                    String nstrv2 = rs2.getString(i);
                    cmp = SqlResultComparator.compareString(nstrv1, nstrv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
                case Types.BINARY:
                case Types.VARCHAR: // defensive
                case Types.OTHER: // for json?
                    String strv1 = rs1.getString(i);
                    String strv2 = rs1.getString(i);
                    cmp = SqlResultComparator.compareString(strv1, strv2);
                    if (cmp != 0) {
                        return cmp;
                    }
                    break;
            }
        }
        return 0;
    }

    // Compare the Results from TDEngine to Klustron
    // Notice, because of cdc can interrupted during sync,
    // so there can be two(or more) identical records in klustron site,
    // and this should be ignored.
    // The two result sets should be generated by a sql with order by.
    // bparam is not used currently.
    public static long compare_TDEngine_Klustron(ResultSet rs1, String tbname1, String name1,
                                                ResultSet rs2, String tbname2, String name2,
                                                TDEngineV2CheckParam param,
                                                LimitArg dupArg, LimitArg diffArg) throws SQLException {
        int[] coltypes = DatabaseUtil.getColumnTypeArray(rs1);
        String[] colnames1 = DatabaseUtil.getColumnNameArray(rs1);
        String[] colnames2 = DatabaseUtil.getColumnNameArray(rs2);
        boolean has1 = rs1.next(), has2 = rs2.next();
        Timestamp prev2 = null;
        String fmt = String.format("0.%sE0", "#".repeat(param.getDoublePrecision() - 1));
        DecimalFormat df = new DecimalFormat(fmt);
        df.setRoundingMode(RoundingMode.HALF_UP);
        while (!diffArg.isEnough() && has1 && has2) {
            Timestamp ts2 = rs2.getTimestamp(1);
            if (prev2 != null && ts2.equals(prev2)) {
                if (!dupArg.isEnough()) {
                    String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                    System.out.printf("[%s] The record is duplicate in %s: [%s]\n",
                                  tbname1, name2, recstr);
                }
                dupArg.incrCurrent();
                has2 = rs2.next();
                continue;
            }
            prev2 = ts2;
            int cmp = compareRecord_TDEngine_Klustron(rs1, rs2, coltypes, df);
            if (cmp < 0) {
                String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
                System.out.printf("[%s] record exists in %s, but not in %s:[%s]\n",
                                  tbname1, name1, name2, recstr);
                has1 = rs1.next();
                diffArg.incrCurrent();
            } else if (cmp > 0) {
                String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                System.out.printf("[%s] record exists in %s, but not in %s:[%s]\n",
                                  tbname1, name2, name1, recstr);
                has1 = rs2.next();
                diffArg.incrCurrent();
            } else {
                has1 = rs1.next();
                has2 = rs2.next();
            }
        }
        while (!diffArg.isEnough() && has1) {
            String recstr = SqlResultHelper.getRecordAsString(rs1, colnames1, false);
            System.out.printf("[%s] record exists in %s, but not in %s:[%s]\n",
                              tbname1, name1, name2, recstr);
            has1 = rs1.next();
            diffArg.incrCurrent();
        }
        while (!diffArg.isEnough() && has2) {
            Timestamp ts2 = rs2.getTimestamp(1);
            if (prev2 != null && ts2.equals(prev2)) {
                if (!dupArg.isEnough()) {
                    String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
                    System.out.printf("[%s] The record is duplicate in %s: [%s]\n",
                                  tbname1, name2, recstr);
                }
                dupArg.incrCurrent();
                has2 = rs2.next();
                continue;
            }
            prev2 = ts2;
            String recstr = SqlResultHelper.getRecordAsString(rs2, colnames2, false);
            System.out.printf("[%s] record exists in %s, but not in %s:[%s]\n",
                              tbname1, name2, name1, recstr);
            has1 = rs2.next();
            diffArg.incrCurrent();
        }
        param.addToTotalMax(diffArg.getCurrent());
        return diffArg.getCurrent();
    }

}
