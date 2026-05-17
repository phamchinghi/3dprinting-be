package com.tini3d.module.blog.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PublishBlogPostRequest {

    @NotNull(message = "isPublished is required")
    private Boolean isPublished;
}
