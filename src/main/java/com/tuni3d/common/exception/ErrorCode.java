package com.tuni3d.common.exception;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // ─── 400 Bad Request ────────────────────────────────────────────────────
    VALIDATION_FAILED(400, "Validation failed"),
    OTP_INVALID(400, "OTP is invalid or expired"),
    INVALID_REQUEST(400, "Invalid request"),
    ORDER_EMPTY_ITEMS(400, "Order must contain at least one item"),
    PRODUCT_OUT_OF_STOCK(400, "Product is out of stock"),
    INVALID_ORDER_STATUS_TRANSITION(400, "Invalid order status transition"),
    FILE_EMPTY(400, "Uploaded file is empty"),
    FILE_TYPE_INVALID(400, "File type not allowed"),
    FILE_TOO_LARGE(400, "File exceeds maximum allowed size"),

    // ─── 401 Unauthorized ───────────────────────────────────────────────────
    UNAUTHORIZED(401, "Unauthorized"),
    INVALID_CREDENTIALS(401, "Invalid credentials"),
    TOKEN_INVALID(401, "Token is invalid or expired"),
    TOKEN_EXPIRED(401, "Token has expired"),

    // ─── 403 Forbidden ──────────────────────────────────────────────────────
    FORBIDDEN(403, "Access denied"),
    ACCOUNT_INACTIVE(403, "Account is inactive"),
    PRODUCT_NOT_PURCHASED(403, "You must receive this product before reviewing it"),

    // ─── 404 Not Found ──────────────────────────────────────────────────────
    USER_NOT_FOUND(404, "User not found"),
    ADMIN_NOT_FOUND(404, "Admin not found"),
    PRODUCT_NOT_FOUND(404, "Product not found"),
    ORDER_NOT_FOUND(404, "Order not found"),
    CATEGORY_NOT_FOUND(404, "Category not found"),
    BLOG_POST_NOT_FOUND(404, "Blog post not found"),
    BLOG_CATEGORY_NOT_FOUND(404, "Blog category not found"),
    TAG_NOT_FOUND(404, "Tag not found on this product"),
    REVIEW_NOT_FOUND(404, "Review not found"),

    // ─── 409 Conflict ───────────────────────────────────────────────────────
    EMAIL_ALREADY_EXISTS(409, "Email already in use"),
    PHONE_ALREADY_EXISTS(409, "Phone already in use"),
    USERNAME_ALREADY_EXISTS(409, "Username already in use"),
    SLUG_ALREADY_EXISTS(409, "Slug already in use"),
    CATEGORY_HAS_PRODUCTS(409, "Category has products and cannot be deleted"),
    TAG_ALREADY_EXISTS(409, "Tag already exists on this product"),
    REVIEW_ALREADY_EXISTS(409, "You have already reviewed this product"),

    // ─── 500 Internal ───────────────────────────────────────────────────────
    INTERNAL_ERROR(500, "Internal server error"),
    UPLOAD_FAILED(500, "Upload failed");

    private final int httpStatus;
    private final String message;

    ErrorCode(int httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }
}
