package com.touristattraction.config;

import com.touristattraction.service.vector.VectorSearchService;
import com.touristattraction.service.vector.impl.NoOpVectorSearchService;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 向量检索自动配置类
 * 根据 app.vector.enabled 配置决定注入哪个实现
 */
@Configuration
public class VectorStoreAutoConfiguration {

    /**
     * 本地模式：当 app.vector.enabled=false 或未配置时
     * 注入NoOp实现，不连接ES
     */
    @Bean
    @ConditionalOnMissingBean(VectorSearchService.class)
    @ConditionalOnProperty(name = "app.vector.enabled", havingValue = "false", matchIfMissing = true)
    public VectorSearchService noOpVectorService() {
        return new NoOpVectorSearchService();
    }

    /**
     * 生产模式：当 app.vector.enabled=true 时
     * 注入ES实现，连接Elasticsearch
     */
    @Bean
    @ConditionalOnProperty(name = "app.vector.enabled", havingValue = "true")
    public ElasticsearchClient elasticsearchClient(
            @Value("${app.vector.elasticsearch.host:localhost}") String host,
            @Value("${app.vector.elasticsearch.port:9200}") int port,
            @Value("${app.vector.elasticsearch.username:}") String username,
            @Value("${app.vector.elasticsearch.password:}") String password) {

        RestClientBuilder restClientBuilder = RestClient.builder(
                new HttpHost(host, port, "http"));

        // 配置认证（如果提供了用户名密码）
        if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
            BasicCredentialsProvider credentialsProvider = new BasicCredentialsProvider();
            credentialsProvider.setCredentials(AuthScope.ANY,
                    new UsernamePasswordCredentials(username, password));
            restClientBuilder.setHttpClientConfigCallback(httpClientBuilder ->
                    httpClientBuilder.setDefaultCredentialsProvider(credentialsProvider));
        }

        RestClient restClient = restClientBuilder.build();
        RestClientTransport transport = new RestClientTransport(restClient, new JacksonJsonpMapper());

        return new ElasticsearchClient(transport);
    }
}
