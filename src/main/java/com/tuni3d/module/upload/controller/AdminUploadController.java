package com.tuni3d.module.upload.controller;

import com.tuni3d.common.response.ApiResponse;
import com.tuni3d.module.upload.dto.UploadResponse;
import com.tuni3d.module.upload.service.UploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Upload (Admin)", description = "MinIO file upload — ROLE_ADMIN hoặc SUPERADMIN")
@RestController
@RequestMapping("/api/admin/upload")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
public class AdminUploadController {

    private final UploadService uploadService;

    @Operation(summary = "Upload image — multipart/form-data field `file`; max 5MB; jpeg/png/gif/webp")
    @PostMapping(value = "/image", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<UploadResponse>> uploadImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success("Image uploaded", uploadService.uploadImage(file)));
    }

    @Operation(summary = "Upload video — multipart/form-data field `file`; max 100MB; mp4/webm")
    @PostMapping(value = "/video", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<UploadResponse>> uploadVideo(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success("Video uploaded", uploadService.uploadVideo(file)));
    }

    @Operation(summary = "Delete file by objectKey — idempotent (key không tồn tại không throw)")
    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> delete(@RequestParam("key") String objectKey) {
        uploadService.delete(objectKey);
        return ResponseEntity.ok(ApiResponse.success("File deleted", null));
    }
}
