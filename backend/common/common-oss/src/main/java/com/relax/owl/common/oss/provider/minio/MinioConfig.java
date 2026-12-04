package com.relax.owl.common.oss.provider.minio;


import io.minio.MinioClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.relax.owl.common.oss.provider.minio.MinioProperties;

/**
 * minio对象存储服务，后续可以切换阿里云OSS
 *
 * @author slnt23
 * @since 2026/4/19
 */

@Configuration
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix = "storage", name = "type", havingValue = "minio", matchIfMissing = true)
@org.springframework.boot.context.properties.EnableConfigurationProperties(MinioProperties.class)
public class MinioConfig {


    private final MinioProperties properties;

    public MinioConfig(MinioProperties properties) {
        this.properties = properties;
    }

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(properties.getEndpoint())
                .httpClient(new okhttp3.OkHttpClient.Builder()
                        .connectTimeout(properties.getConnectTimeout(), java.util.concurrent.TimeUnit.MILLISECONDS)
                        .writeTimeout(properties.getWriteTimeout(), java.util.concurrent.TimeUnit.MILLISECONDS)
                        .readTimeout(properties.getReadTimeout(), java.util.concurrent.TimeUnit.MILLISECONDS)
                        .build())
                .credentials(
                        properties.getAccessKey(),
                        properties.getSecretKey()
                )
                .build();
    }
}
