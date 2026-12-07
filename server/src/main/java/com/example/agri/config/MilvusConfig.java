package com.example.agri.config;

import com.example.agri.vector.AiEmbeddingModelAdapter;
import com.example.agri.service.AiClientService;
import io.milvus.client.MilvusServiceClient;
import io.milvus.param.ConnectParam;
import io.milvus.param.IndexType;
import io.milvus.param.MetricType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.milvus.MilvusVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@ConditionalOnProperty(name = "app.vector.backend", havingValue = "milvus")
public class MilvusConfig {
    private static final Logger log = LoggerFactory.getLogger(MilvusConfig.class);

    @Bean
    public EmbeddingModel milvusEmbeddingModel(AiClientService aiClientService,
                                               @Value("${app.milvus.embedding-dimension:1024}") int dimension) {
        return new AiEmbeddingModelAdapter(aiClientService, dimension);
    }

    @Bean
    public VectorStore milvusVectorStore(
            EmbeddingModel milvusEmbeddingModel,
            @Value("${app.milvus.host:127.0.0.1}") String host,
            @Value("${app.milvus.port:19530}") int port,
            @Value("${app.milvus.database-name:default}") String databaseName,
            @Value("${app.milvus.collection-name:agri_prescription_kb_official_20261207}") String collectionName,
            @Value("${app.milvus.token:}") String token,
            @Value("${app.milvus.embedding-dimension:1024}") int dimension,
            @Value("${app.milvus.metric-type:COSINE}") String metricType,
            @Value("${app.milvus.index-type:IVF_FLAT}") String indexType,
            @Value("${app.milvus.initialize-schema:true}") boolean initializeSchema) {

        ConnectParam.Builder connect = ConnectParam.newBuilder()
                .withHost(host)
                .withPort(port)
                .withDatabaseName(databaseName)
                .withConnectTimeout(10, TimeUnit.SECONDS);
        if (token != null && !token.isBlank()) {
            connect.withToken(token);
        }
        MilvusServiceClient client = new MilvusServiceClient(connect.build());

        VectorStore store = MilvusVectorStore.builder(client, milvusEmbeddingModel)
                .databaseName(databaseName)
                .collectionName(collectionName)
                .embeddingDimension(dimension)
                .metricType(MetricType.valueOf(metricType))
                .indexType(IndexType.valueOf(indexType))
                .initializeSchema(initializeSchema)
                .build();

        log.info("Milvus向量库已配置：host={}:{}，database={}，collection={}，dimension={}，metric={}，index={}",
                host, port, databaseName, collectionName, dimension, metricType, indexType);
        return store;
    }
}
