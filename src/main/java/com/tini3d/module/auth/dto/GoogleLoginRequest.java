package com.tini3d.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GoogleLoginRequest {

    /** Google ID token (JWT) lấy từ Google Sign-In SDK ở FE. */
    @NotBlank
    private String idToken;
}
