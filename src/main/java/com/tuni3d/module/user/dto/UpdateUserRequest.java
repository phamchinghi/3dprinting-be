package com.tuni3d.module.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRequest {

    @Size(min = 2, max = 100, message = "Name must be 2–100 characters")
    private String name;

    @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Invalid phone format")
    private String phone;

    @Size(max = 500, message = "Avatar URL too long")
    private String avatarUrl;
}