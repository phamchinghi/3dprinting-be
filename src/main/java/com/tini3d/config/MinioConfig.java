package com.tini3d.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MinioConfig {

    @Value("${app.upload.minio.endpoint}")
    private String endpoint;

    @Value("${app.upload.minio.access-key}")
    private String accessKey;

    @Value("${app.upload.minio.secret-key}")
    private String secretKey;

    @Value("${app.upload.minio.bucket}")
    private String bucket;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }

    /**
     * Tự tạo bucket trên startup + set public-read policy để FE load ảnh/video qua URL công khai.
     * Idempotent — chạy lại nhiều lần không hỏng.
     */
    @PostConstruct
    public void bootstrapBucket() {
        try {
            MinioClient client = minioClient();
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("MinIO bucket created: {}", bucket);
            }
            // Public-read policy — anonymous GET trên tất cả object trong bucket.
            // Phù hợp cho product image / video. Nếu cần private upload (vd attachments
            // riêng tư), tạo bucket khác và dùng presigned URL.
            String policy = """
                    {
                      "Version": "2012-10-17",
                      "Statement": [
                        {
                          "Effect": "Allow",
                          "Principal": "*",
                          "Action": ["s3:GetObject"],
                          "Resource": ["arn:aws:s3:::%s/*"]
                        }
                      ]
                    }""".formatted(bucket);
            client.setBucketPolicy(SetBucketPolicyArgs.builder()
                    .bucket(bucket)
                    .config(policy)
                    .build());
            log.info("MinIO bucket policy set to public-read: {}", bucket);
        } catch (Exception e) {
            // Không throw — cho phép app boot ngay cả khi MinIO chưa sẵn sàng (vd CI).
            // Upload endpoint sẽ throw UPLOAD_FAILED khi gọi nếu MinIO thật sự down.
            log.warn("MinIO bucket bootstrap failed (sẽ retry khi có upload): {}", e.getMessage());
        }
    }
}
