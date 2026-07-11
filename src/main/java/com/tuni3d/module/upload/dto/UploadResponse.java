package com.tuni3d.module.upload.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UploadResponse {

    /** Public URL — FE dùng để hiển thị + lưu vào product.videoUrl / blog cover. */
    private String url;

    /** Object key trong bucket — FE dùng để gọi DELETE /api/admin/upload?key=... */
    private String objectKey;

    /** MIME type BE detect được (Spring MultipartFile.getContentType). */
    private String contentType;

    private long size;
}
