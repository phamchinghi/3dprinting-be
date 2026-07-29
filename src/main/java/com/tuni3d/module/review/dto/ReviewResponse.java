package com.tuni3d.module.review.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class ReviewResponse {
    private UUID id;
    private UUID productId;
    private UUID userId;
    private String userName;
    private int rating;
    private String comment;
    private Instant createdAt;
    private Instant updatedAt;
}
