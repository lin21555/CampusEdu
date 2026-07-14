package com.edu.course.service;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 通用服务
 * - 桶初始化
 * - 上传文件，返回 object key
 * - 生成预签名 URL（播放 / 下载）
 * - 删除对象
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinIOService {

    private final MinioClient minioClient;

    @Value("${minio.bucket-video}")
    private String bucketVideo;
    @Value("${minio.bucket-file}")
    private String bucketFile;

    /** 应用启动时确保两个桶存在 */
    @PostConstruct
    public void initBuckets() {
        try {
            ensureBucket(bucketVideo);
            ensureBucket(bucketFile);
            log.info("MinIO 桶初始化完成: {}, {}", bucketVideo, bucketFile);
        } catch (Exception e) {
            log.error("MinIO 桶初始化失败：{}", e.getMessage());
        }
    }

    private void ensureBucket(String bucket) throws Exception {
        boolean exists = minioClient.bucketExists(io.minio.BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(io.minio.MakeBucketArgs.builder().bucket(bucket).build());
            log.info("MinIO 创建桶: {}", bucket);
        }
    }

    /**
     * 上传视频，返回 object key
     */
    public String uploadVideo(MultipartFile file) throws Exception {
        String key = generateKey("video", file.getOriginalFilename());
        upload(bucketVideo, key, file);
        return key;
    }

    /**
     * 上传课件，返回 object key
     */
    public String uploadFile(MultipartFile file) throws Exception {
        String key = generateKey("file", file.getOriginalFilename());
        upload(bucketFile, key, file);
        return key;
    }

    private void upload(String bucket, String key, MultipartFile file) throws Exception {
        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(is, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
        }
    }

    /** 生成预签名 URL（默认 15 分钟有效） */
    public String presignGet(String bucket, String key) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .method(Method.GET)
                    .expiry(15, TimeUnit.MINUTES)
                    .build());
        } catch (Exception e) {
            log.error("生成预签名 URL 失败: bucket={}, key={}", bucket, key, e);
            return null;
        }
    }

    /** 删除对象 */
    public void removeObject(String bucket, String key) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .build());
        } catch (Exception e) {
            log.error("删除 MinIO 对象失败: bucket={}, key={}", bucket, key, e);
        }
    }

    /** 生成 object key：{prefix}/{uuid}.{ext} */
    private String generateKey(String prefix, String originalName) {
        String ext = "";
        if (originalName != null) {
            int dot = originalName.lastIndexOf('.');
            if (dot >= 0) ext = originalName.substring(dot);
        }
        return prefix + "/" + UUID.randomUUID().toString().replace("-", "") + ext;
    }
}
