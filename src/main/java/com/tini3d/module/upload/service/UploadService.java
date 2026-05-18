package com.tini3d.module.upload.service;

import com.tini3d.module.upload.dto.UploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface UploadService {

    /** Upload image — validate MIME image/* (jpeg/png/gif/webp), size ≤ 5MB. */
    UploadResponse uploadImage(MultipartFile file);

    /** Upload video — validate MIME video/* (mp4/webm), size ≤ 100MB. */
    UploadResponse uploadVideo(MultipartFile file);

    /** Delete by objectKey (key trong bucket, KHÔNG phải full URL). */
    void delete(String objectKey);
}
