package test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.bson.Document;

import com.klustron.db.MongoDBHelper;
import com.klustron.db.MysqlHelper;
import com.mongodb.client.FindIterable;
import com.mongodb.client.ListCollectionNamesIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;

public class TestMongo1 {

    public static void test1() {
        String uri = "mongodb://kunlun:Kunlun1#@192.168.0.16:27017";
        MongoClient client = MongoClients.create(uri);
        MongoDatabase db = client.getDatabase("local");
        ListCollectionNamesIterable names = db.listCollectionNames();
        for (String n:names) {
            System.out.println(n);
        }
        MongoCollection<Document> items = db.getCollection("startup_log");
        FindIterable<Document> dociter = items.find();
        for (Document doc: dociter) {
            String str1 = doc.toJson();
            System.out.printf("doc:%s\n", doc.toString());
            System.out.printf("json1:%s\n", str1);
            Document doc2 = Document.parse(str1);
            String str2 = doc2.toJson();
            System.out.printf("json2:%s\n", str2);
            System.out.println(str1.equals(str2));
        }
        client.close();
    }

    // pop data
    // tb{0..3}, every table has 100 recrods
    public static void test2() {
        String uri = "mongodb://kunlun:Kunlun1#@192.168.0.16:27017";
        MongoClient client = MongoClients.create(uri);
        MongoDatabase olddb = client.getDatabase("cdcdb");
        olddb.drop();
        MongoDatabase db = client.getDatabase("cdcdb");
        long t1 = System.currentTimeMillis();
        String[] types = new String[] {"type1", "type2", "type3"};
        for (int i = 0; i < 4; i++) {
            String tbname = "tb"+i;
            db.createCollection(tbname);
            MongoCollection<Document> table = db.getCollection(tbname);
            int count=20000;
            for (int j = 0; j < count; j++) {
                Document doc = new Document();
                doc.put("name", "name"+j);
                Document extdoc = new Document();
                extdoc.put("type", types[j%types.length]);
                extdoc.put("info1", "extra info");
                doc.put("extra", extdoc);
                doc.put("seqno", j);
                table.insertOne(doc);
            }
        }
        long t2 = System.currentTimeMillis();
        System.out.printf("taking %d milliseconds\n", (t2-t1));

        for (int i = 0; i < 4; i++) {
            String tbname = "tb"+i;
            MongoCollection<Document> table = db.getCollection(tbname);
//            List<Document> reclist =
//                table.find().sort(new Document("_id", 1)).into(new ArrayList<>());
//            for (Document doc:reclist) {
//                System.out.println(doc.toJson());
//            }
            long sz = table.countDocuments();
            System.out.printf("[%s] %d records\n", tbname, sz);
        }

        client.close();
    }

    public static void test3() throws Exception {
        MongoClient client = MongoDBHelper.getMongoClient("192.168.0.16", 27017, null, null);
        MongoDatabase mdb = client.getDatabase("cdcdb");
        String tbname = "tb0";
        MongoCollection<Document> table = mdb.getCollection(tbname);
        MongoCursor<Document> mcur = table.find().sort(new Document("_id", 1)).iterator();
        Connection conn1 = MysqlHelper.getMySQLConnection("192.168.0.15", 19422, "abc", "abc", "cdcdb");
        Statement st = conn1.createStatement();
        ResultSet rs = st.executeQuery("select * from " + tbname);
        MongoDBHelper.compare_MongoDB_Klustron(mcur, tbname, "src", rs, tbname, "dest");

        rs.close();
        st.close();
        conn1.close();
        mcur.close();
        client.close();
    }

    public static void test4(int start) {
        String uri = "mongodb://kunlun:Kunlun1#@192.168.0.16:27017";
        MongoClient client = MongoClients.create(uri);
        MongoDatabase db = client.getDatabase("cdcdb");
        long t1 = System.currentTimeMillis();
        String[] types = new String[] {"type1", "type2", "type3"};
        for (int i = 0; i < 4; i++) {
            String tbname = "tb"+i;
            db.createCollection(tbname);
            MongoCollection<Document> table = db.getCollection(tbname);
            int count=20000;
            for (int j = 0; j < count; j++) {
                int seqno = j + start;
                Document doc = new Document();
                doc.put("name", "name"+seqno);
                Document extdoc = new Document();
                extdoc.put("type", types[seqno % types.length]);
                extdoc.put("info1", "extra info");
                doc.put("extra", extdoc);
                doc.put("seqno", seqno);
                table.insertOne(doc);
            }
        }
        long t2 = System.currentTimeMillis();
        System.out.printf("taking %d milliseconds\n", (t2-t1));

        for (int i = 0; i < 4; i++) {
            String tbname = "tb"+i;
            MongoCollection<Document> table = db.getCollection(tbname);
            long sz = table.countDocuments();
            System.out.printf("[%s] %d records\n", tbname, sz);
        }

        client.close();
    }

    public static void main(String[] args) throws Exception {
        // test1();
        // test2();
       // test3();
        test4(25000);
    }
}
