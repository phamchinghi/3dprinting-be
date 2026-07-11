package com.tuni3d.module.blog.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class BlogCategoryResponse {

    private UUID id;
    private String slug;
    private String name;
}
