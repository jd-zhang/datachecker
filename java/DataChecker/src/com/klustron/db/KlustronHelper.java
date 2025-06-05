package com.klustron.db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class KlustronHelper {

    public static Connection getMySQLConnection(String host,
                                                int port,
                                                String user,
                                                String password,
                                                String dbname) {
             return MysqlHelper.getMySQLConnection(host, port,
                                                   user, password, dbname);
    }

    public static Connection getPGConnection(String host,
                                                   int port,
                                                   String user,
                                                   String password,
                                                   String dbname) {
           return PostgresqlHelper.getPostgresConnection(host, port,
                                                         user, password, dbname);
        }

    public static List<String> getPrimaryKeyList(Statement st, String table) throws SQLException {
        ResultSet rs = st.executeQuery(String.format("SELECT tc.constraint_name, kc.column_name FROM "
                + "information_schema.table_constraints tc JOIN information_schema.key_column_usage kc ON "
                + "kc.table_name = tc.table_name AND kc.table_schema = tc.table_schema AND "
                + "kc.constraint_name = tc.constraint_name WHERE tc.table_name = '%s' AND tc.constraint_type = 'PRIMARY KEY';", table));
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString("column_name"));
        }
        rs.close();
        return res;
    }

    public static List<String> getUniqueKeyList(Statement st, String table) throws SQLException {
        ResultSet rs = st.executeQuery(String.format("SELECT tc.constraint_name, kc.column_name FROM "
                + "information_schema.table_constraints tc JOIN information_schema.key_column_usage kc ON "
                + "kc.table_name = tc.table_name AND kc.table_schema = tc.table_schema AND "
                + "kc.constraint_name = tc.constraint_name WHERE tc.table_name = '%s' AND tc.constraint_type = 'UNIQUE';", table));
        List<String> res = new ArrayList<>();
        while (rs.next()) {
            res.add(rs.getString("Column_name"));
        }
        rs.close();
        return res;
    }



}
