package com.edu.course.config;

import io.minio.MinioClient;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 配置
 * - 从 application.yml 读取 endpoint / access-key / secret-key / 桶名
 * - 暴露 MinioClient Bean 给业务代码注入使用
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "minio")
public class MinioConfig {

    /** MinIO 服务地址，如 http://127.0.0.1:9000 */
    private String endpoint;
    /** 访问密钥 */
    private String accessKey;
    /** 私密密钥 */
    private String secretKey;
    /** 视频桶 */
    private String bucketVideo;
    /** 课件桶 */
    private String bucketFile;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}
