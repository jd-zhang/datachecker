package com.klustron.db;

import java.util.Base64;

import org.apache.http.Header;
import org.apache.http.HttpHost;
import org.apache.http.message.BasicHeader;
import org.elasticsearch.client.RestClient;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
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

    public static ElasticsearchClient getElasticSearchClient(String proto, String host, int port) {
        return getElasticSearchClient(proto, host, port, "", "");
    }




}
