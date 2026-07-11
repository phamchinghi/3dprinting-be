package com.tuni3d.module.upload.service.impl;

import com.tuni3d.common.exception.AppException;
import com.tuni3d.common.exception.ErrorCode;
import com.tuni3d.module.upload.dto.UploadResponse;
import com.tuni3d.module.upload.service.UploadService;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UploadServiceImpl implements UploadService {

    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final MinioClient minioClient;

    @Value("${app.upload.minio.bucket}")
    private String bucket;

    @Value("${app.upload.minio.public-url}")
    private String publicUrl;

    @Value("${app.upload.image.max-bytes}")
    private long imageMaxBytes;

    @Value("${app.upload.image.allowed-types}")
    private String imageAllowedTypesCsv;

    @Value("${app.upload.video.max-bytes}")
    private long videoMaxBytes;

    @Value("${app.upload.video.allowed-types}")
    private String videoAllowedTypesCsv;

    @Override
    public UploadResponse uploadImage(MultipartFile file) {
        return doUpload(file, "image", imageMaxBytes, csv(imageAllowedTypesCsv));
    }

    @Override
    public UploadResponse uploadVideo(MultipartFile file) {
        return doUpload(file, "video", videoMaxBytes, csv(videoAllowedTypesCsv));
    }

    @Override
    public void delete(String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .build());
        } catch (Exception e) {
            // MinIO removeObject KHÔNG throw nếu key không tồn tại (idempotent — chấp nhận).
            // Chỉ wrap exception thực khi connection/auth fail.
            log.warn("MinIO delete failed for key={}: {}", objectKey, e.getMessage());
            throw new AppException(ErrorCode.UPLOAD_FAILED);
        }
    }

    // ── Internal ─────────────────────────────────────────────────────────────

    private UploadResponse doUpload(MultipartFile file, String prefix, long maxBytes, List<String> allowedTypes) {
        // VALIDATE
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.FILE_EMPTY);
        }
        if (file.getSize() > maxBytes) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE);
        }
        String contentType = file.getContentType();
        if (contentType == null || !allowedTypes.contains(contentType)) {
            throw new AppException(ErrorCode.FILE_TYPE_INVALID);
        }

        // INITIALIZE — build object key {prefix}/{yyyy/MM/dd}/{uuid}.{ext}
        // Ưu tiên extension từ originalFilename; fallback theo MIME (image/png → png).
        String ext = resolveExtension(file.getOriginalFilename(), contentType);
        String objectKey = "%s/%s/%s%s".formatted(
                prefix,
                LocalDate.now().format(DATE_PATH),
                UUID.randomUUID(),
                ext.isEmpty() ? "" : "." + ext);

        // COMMIT — stream upload (không load toàn bộ file vào memory)
        try (var stream = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(stream, file.getSize(), -1)
                    .contentType(contentType)
                    .build());
        } catch (IOException e) {
            log.error("MultipartFile stream read failed", e);
            throw new AppException(ErrorCode.UPLOAD_FAILED);
        } catch (Exception e) {
            log.error("MinIO putObject failed for key={}: {}", objectKey, e.getMessage());
            throw new AppException(ErrorCode.UPLOAD_FAILED);
        }

        return UploadResponse.builder()
                .url(buildPublicUrl(objectKey))
                .objectKey(objectKey)
                .contentType(contentType)
                .size(file.getSize())
                .build();
    }

    private String buildPublicUrl(String objectKey) {
        // Trim trailing slash để tránh double-slash trong URL
        String base = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
        return "%s/%s/%s".formatted(base, bucket, objectKey);
    }

    private static List<String> csv(String s) {
        return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }

    private static String resolveExtension(String originalFilename, String contentType) {
        if (originalFilename != null) {
            int dot = originalFilename.lastIndexOf('.');
            if (dot > 0 && dot < originalFilename.length() - 1) {
                return originalFilename.substring(dot + 1).toLowerCase();
            }
        }
        // Fallback từ MIME subtype: image/png → png, video/mp4 → mp4
        if (contentType != null) {
            int slash = contentType.indexOf('/');
            if (slash > 0 && slash < contentType.length() - 1) {
                return contentType.substring(slash + 1).toLowerCase();
            }
        }
        return "";
    }
}
