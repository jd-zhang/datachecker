package com.klustron.db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.http.Header;
import org.apache.http.HttpHost;
import org.apache.http.message.BasicHeader;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.elasticsearch.client.RestClient;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.ScrollResponse;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;

public class ElasticSearchHelper {

    public static ElasticsearchClient getElasticSearchClient(String proto, String host, int port,
                                                             String user, String password) {
        String serverUrl = String.format("%s://%s:%d", proto, host, port);
        String auth = user + ":" + password;
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
        RestClient restClient = RestClient
                .builder(HttpHost.create(serverUrl))
                .setDefaultHeaders(new Header[]{
                    new BasicHeader("Authorization", "Basic " + encodedAuth)
                })
                .build();
        ElasticsearchTransport transport = new RestClientTransport(
            restClient, new JacksonJsonpMapper());
        ElasticsearchClient esClient = new ElasticsearchClient(transport);
        return esClient;
    }

    public static void closeESClient(ElasticsearchClient client) {
        try {
        client.close();
        } catch (Exception ex) {
            // no op
        }
    }

    public static ElasticsearchClient getElasticSearchClient(String proto, String host, int port) {
        return getElasticSearchClient(proto, host, port, "", "");
    }

    public static Map<String, String> getDocMap(ElasticsearchClient esclient, String idxname, int batchsize) throws Exception {
        SearchResponse<Document> resp = esclient.search(c -> c.index(idxname)
                                                              .query(q -> q.matchAll(ma -> ma))
                                                              .size(batchsize)
                                                              .scroll(t -> t.time("2m")),
                                                        Document.class);
        Map<String, String> resmap = new HashMap<>();
        resp.hits().hits().forEach(hit -> {
            resmap.put(hit.id(), hit.source().toJson());
        });

        String sid = resp.scrollId();
        while (true) {
            ScrollResponse<Document> scrollres = esclient.scroll(c -> c.scrollId(sid)
                                                                       .scroll(t -> t.time("2m")),
                                                                 Document.class);
            if (scrollres.hits().hits().isEmpty()) {
                esclient.clearScroll(c -> c.scrollId(sid));
                break;
            } else {
                scrollres.hits().hits().forEach(hit -> {
                    resmap.put(hit.id(), hit.source().toJson());
                });
            }
        }
        return resmap;
    }

    public static boolean checkRecord_ES_Klustron(String id1, String jsonstr1, ResultSet rs) throws SQLException {
        String oid = rs.getString("__sys_obj_id__");
        String jsonstr2 = rs.getString("doc");
        if (!id1.equals(oid)) {
            return false;
        }
        Document doc1 = Document.parse(jsonstr1);
        Document doc2 = Document.parse(jsonstr2);
        return doc1.equals(doc2);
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


    public static CheckResult check_ES_Klustron(String indexname, Map<String, String> docmap, String name1,
                                            ResultSet rs, String name2) throws SQLException {
        List<String> keylist = new ArrayList<>();
        docmap.forEach((k,unused)->{keylist.add(k);});
        Collections.sort(keylist);
        Iterator<String> it =keylist.iterator();
        CheckResult res = null;
        boolean has1 = it.hasNext(), has2 = rs.next();
        while (has1 && has2) {
            String id1 = it.next();
            String json1 = docmap.get(id1);
            //System.out.printf("checking id:%s\n", id1);
            boolean same = checkRecord_ES_Klustron(id1, json1, rs);
            if (!same) {
                String info = String.format(
                                            "[%s] The record in [%s] is:{_id:%s, doc:%s}, but the record in %s is:%s",
                                            indexname, name1, id1, json1,
                                            name2, getKlustronRecordString(rs));
                                        res = new CheckResult(false, info, 0);
                                        break;
            }
            has1 = it.hasNext();
            has2 = rs.next();
        }
        if (res == null) {
            if (has1 && !has2) {
                String id1 = it.next();
                String json1 = docmap.get(id1);
                String info = String.format(
                    "[%s] The record ({_id:%s, doc:%s}) exists in %s, but not in %s",
                     indexname, id1, json1, name1, name2);
                res = new CheckResult(false, info);
            } else if (!has1 && has2) {
                String info = String.format(
                    "[%s] The record (%s) exists in %s, but not in %s",
                    indexname, getKlustronRecordString(rs), name2, name1);
                res = new CheckResult(false, info);
            }
        }
        if (res == null) {
            res = new CheckResult(true, String.format("[%s] records are same", indexname));
        }
        return res;
    }






}
