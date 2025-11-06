package test;

import org.bson.Document;

import com.klustron.db.ElasticSearchHelper;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.ScrollResponse;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.indices.ElasticsearchIndicesClient;

public class TestElastic1 {

    public static void test1(String host, int port, String tbname) throws Exception {
        String proto = "http";
        ElasticsearchClient esclient = ElasticSearchHelper.getElasticSearchClient(
                                                                                  proto, host, port, "", "");
        ElasticsearchIndicesClient index_client = esclient.indices();
       //index_client.delete(c->c.index(tbname));
       index_client.create(c->c.index(tbname));
       String[] types = new String[] {"type1", "type2", "type3"};
       for (int i = 0; i < 50; i++) {
           Document doc = new Document();
           doc.put("seqno", i);
           String id=String.format("record%d", i);
           Document extdoc = new Document();
           extdoc.put("type", types[i%types.length]);
           extdoc.put("info1", "extra info");
           doc.put("extra", extdoc);
           esclient.index(c -> c.index(tbname).id(id).document(doc));
       }
        index_client.close();
        // Use the client...
        // Close the client, also closing the underlying transport object and network connections.
        esclient.close();
    }

    // regular search with a big size.
    public static void test2(String host, int port, String tbname) throws Exception {
        String proto = "http";
        ElasticsearchClient esclient = ElasticSearchHelper.getElasticSearchClient(
            proto, host, port, "", "");
        SearchResponse<Document> resp = esclient.search(c-> c.index(tbname).
                                                        query(q->q.matchAll(ma->ma)).
                                                        sort(s -> s.field(f -> f.field("seqno").order(SortOrder.Desc))).
                                                        size(10000),
                                                        Document.class);
        //System.out.printf("resp.clusters: %s\n", resp.clusters().toString());
        System.out.printf("resp.fields: %s\n", resp.fields().toString());
        System.out.printf("resp.shards: %s\n", resp.shards().toString());
        System.out.printf("resp.hits().total():%s\n", resp.hits().total().toString());
        resp.hits().hits().forEach(hit-> {
            System.out.printf("id:%s, doc:%s\n", hit.id(), hit.source().toJson());
        });

        esclient.close();
    }

    // scroll search.
    public static void test3(String host, int port, String tbname) throws Exception {
        String proto = "http";
        ElasticsearchClient esclient = ElasticSearchHelper.getElasticSearchClient(
            proto, host, port, "", "");
        SearchResponse<Document> resp = esclient.search(c-> c.index(tbname).
            query(q->q.matchAll(ma->ma)).
            sort(s -> s.field(f -> f.field("seqno").order(SortOrder.Desc))).
            size(10).scroll(t -> t.time("2m")), Document.class);
        resp.hits().hits().forEach(hit-> {
            System.out.printf("id:%s, doc:%s\n", hit.id(), hit.source().toJson());
        });
        String sid = resp.scrollId();
        System.out.printf("scrollid:%s\n",sid);
        while(true) {
            ScrollResponse<Document> scrollres = esclient.scroll(c -> c.
                scrollId(sid).scroll(t->t.time("2m")), Document.class);
            if (scrollres.hits().hits().isEmpty()) {
                esclient.clearScroll(c->c.scrollId(sid));
                break;
            } else {
                scrollres.hits().hits().forEach(hit-> {
                    System.out.printf("id:%s, doc:%s\n", hit.id(), hit.source().toJson());
                });
            }
        }

        esclient.close();
    }

    // scroll search.
    // https://www.elastic.co/docs/reference/elasticsearch/mapping-reference/mapping-id-field
    // The _id field is restricted from use in aggregations, sorting, and scripting.
    // In case sorting or aggregating on the _id field is required,
    // it is advised to duplicate the content of the _id field into another field that has doc_values enabled.
    public static void test4(String host, int port, String tbname) throws Exception {
        String proto = "http";
        ElasticsearchClient esclient = ElasticSearchHelper.getElasticSearchClient(
            proto, host, port, "", "");
        SearchResponse<Document> resp = esclient.search(c-> c.index(tbname).
            query(q->q.matchAll(ma->ma)).
            size(10).scroll(t -> t.time("2m")), Document.class);
        resp.hits().hits().forEach(hit-> {
            System.out.printf("id:%s, doc:%s\n", hit.id(), hit.source().toJson());
        });


        String sid = resp.scrollId();
        System.out.printf("scrollid:%s\n",sid);
        while(true) {
            ScrollResponse<Document> scrollres = esclient.scroll(c -> c.
                scrollId(sid).scroll(t->t.time("2m")), Document.class);
            if (scrollres.hits().hits().isEmpty()) {
                esclient.clearScroll(c->c.scrollId(sid));
                break;
            } else {
                scrollres.hits().hits().forEach(hit-> {
                    System.out.printf("id:%s, doc:%s\n", hit.id(), hit.source().toJson());
                });
            }
        }

        esclient.close();
    }

    // Using _id is forbidden: all shards failed
    public static void test5(String host, int port, String tbname) throws Exception {
        String proto = "http";
        ElasticsearchClient esclient = ElasticSearchHelper.getElasticSearchClient(
            proto, host, port, "", "");
        SearchResponse<Document> resp = esclient.search(c-> c.index(tbname).
            query(q->q.range(t->t.term(tr->tr.field("_id").from("record").to("record9")))).
            size(10).scroll(t -> t.time("2m")), Document.class);
        resp.hits().hits().forEach(hit-> {
            System.out.printf("id:%s, doc:%s\n", hit.id(), hit.source().toJson());
        });


        String sid = resp.scrollId();
        System.out.printf("scrollid:%s\n",sid);
        while(true) {
            ScrollResponse<Document> scrollres = esclient.scroll(c -> c.
                scrollId(sid).scroll(t->t.time("2m")), Document.class);
            if (scrollres.hits().hits().isEmpty()) {
                esclient.clearScroll(c->c.scrollId(sid));
                break;
            } else {
                scrollres.hits().hits().forEach(hit-> {
                    System.out.printf("id:%s, doc:%s\n", hit.id(), hit.source().toJson());
                });
            }
        }

        esclient.close();
    }


    public static void main(String[] args) throws Exception {
        //test1();
        //test1("192.168.0.17", 9200, "kunlun2");
        //test1("192.168.0.16", 9200, "kunlun");
        test3("192.168.0.16", 9200, "kunlun");
        //test1("kunlun");
        //test2("kunlun2");
       // test3("kunlun2");
       // test4("kunlun2");
       // test5("kunlun2");
      //test4("kunlun");
       // test5("kunlun");
    }
}
