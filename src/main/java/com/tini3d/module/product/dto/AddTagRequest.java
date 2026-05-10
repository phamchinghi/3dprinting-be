package com.tini3d.module.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddTagRequest {

    @NotBlank
    @Size(max = 50)
    private String tag;
}
