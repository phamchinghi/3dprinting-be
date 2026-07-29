package com.tuni3d.module.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Dùng chung cho create (POST) và update (PUT) — 2 thao tác cùng shape, không cần tách DTO. */
@Getter
@Setter
public class ReviewRequest {

    @NotNull
    @Min(1) @Max(5)
    private Integer rating;

    @Size(max = 2000)
    private String comment;
}
