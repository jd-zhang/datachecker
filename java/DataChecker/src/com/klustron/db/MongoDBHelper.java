package com.klustron.db;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.bson.Document;
import org.bson.types.ObjectId;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCursor;

public class MongoDBHelper {

    public static MongoClient getMongoClient(String host, int port, String user, String pass) {
        String uri = null;
        if (user == null || user.trim().equalsIgnoreCase("")) {
            uri = String.format("mongodb://%s:%d", host, port);
        } else {
            uri = String.format("mongodb://%s:%s@%s:%d", host, port, user, pass);
        }
        return MongoClients.create(uri);
    }

    public static boolean checkRecord_MongoDB_Klustron(Document doc,
                                                       ResultSet rs) throws SQLException {
        String oid = rs.getString("__sys_obj_id__");
        String json = rs.getString("doc");
        Document kdoc = Document.parse(json);
        String docid = doc.getObjectId("_id").toHexString();
        if (!docid.equals(oid)) {
            return false;
        }
        doc.remove("_id");
        return doc.equals(kdoc);
    }

    public static boolean checkRecord_MongoDB_Klustron_NoId(Document doc,
                                                       ResultSet rs) throws SQLException{
        String json = rs.getString("doc");
        Document kdoc = Document.parse(json);
        doc.remove("_id");
        return doc.equals(kdoc);
    }

    public static String getMongoDBRecordString(Document doc) {
        return doc.toJson();
    }

    public static String getKlustronRecordString(ResultSet rs) {
        String ret = "";
        try {
            String oid = rs.getString("__sys_obj_id__");
            String json = rs.getString("doc");
            Document kdoc = Document.parse(json);
            kdoc.append("_id", new ObjectId(oid));
            ret = kdoc.toJson();
        } catch (Exception ex) {
            // Nothing to do currently.
        }
        return ret;
    }

    public static CheckResult check_MongoDB_Klustron(MongoCursor<Document> mcur,
                                                     ResultSet rs
                                                     ) throws SQLException {
        boolean has1 = mcur.hasNext(), has2 = rs.next();
        CheckResult res = null;
        while (has1 && has2) {
            Document mdoc = mcur.next();
            boolean same = checkRecord_MongoDB_Klustron(mdoc, rs);
            if (!same) {
                String info = String.format(
                    "The record in src is:%s, but the record in dest is:%s",
                    getMongoDBRecordString(mdoc), getKlustronRecordString(rs));
                res = new CheckResult(false, info);
                break;
            }
            has1 = mcur.hasNext();
            has2 = rs.next();
        }
        if (res == null) {
            if (has1 && !has2) {
                Document mdoc = mcur.next();
                String info = String.format(
                    "The record (%s) exists in src, but not in dest",
                     getMongoDBRecordString(mdoc));
                res = new CheckResult(false, info);
            } else if (!has1 && has2) {
                String info = String.format(
                    "The record (%s) exists in dest, but not in src",
                    getKlustronRecordString(rs));
                res = new CheckResult(false, info);
            }
        }
        if (res == null) {
            res = new CheckResult(true, "records are same");
        }
        return res;
    }

    public static boolean compare_MongoDB_Klustron(MongoCursor<Document> mcur,
                                                     ResultSet rs
                                                     ) throws SQLException {
        boolean has1 = mcur.hasNext(), has2 = rs.next();
        Document mdoc = null;
        if (has1) {
            mdoc = mcur.next();
        }
        boolean res = true;
        while (has1 && has2) {
            // System.out.printf("debug -- doc:%s\n", mdoc.toJson());
            String mid = mdoc.getObjectId("_id").toHexString();
            String kid = rs.getString("__sys_obj_id__");
            int cmp = mid.compareTo(kid);
            if (cmp < 0) {
                System.out.printf("The record exists in src, but not in dest:%s\n",
                                  getMongoDBRecordString(mdoc));
                has1 = mcur.hasNext();
                mdoc = null;
                if (has1) {
                    mdoc = mcur.next();

                }
                res = false;
            } else if (cmp > 0) {
                System.out.printf("The record exists in dest, but not in src:%s\n",
                                  getKlustronRecordString(rs));
                has2 = rs.next();
                res = false;
            } else {
                boolean same = checkRecord_MongoDB_Klustron_NoId(mdoc, rs);
                if (!same) {
                    System.out.printf("the record in src is:%s, but the record in dest is:%s\n",
                                      getMongoDBRecordString(mdoc),
                                      getKlustronRecordString(rs));
                    res = false;
                }
                has1 = mcur.hasNext();
                mdoc = null;
                if (has1) {
                    mdoc = mcur.next();
                }
                has2 = rs.next();
            }
        }
        while (has1) {
            System.out.printf("The record exists in src, but not in dest:%s\n",
                              getMongoDBRecordString(mdoc));
            has1 = mcur.hasNext();
            mdoc = null;
            if (has1) {
                mdoc = mcur.next();
            }
            res = false;
        }
        while (has2) {
            System.out.printf("The record exists in dest, but not in src:%s\n",
                              getKlustronRecordString(rs));
            has2 = rs.next();
            res = false;
        }
        return res;
    }

}
