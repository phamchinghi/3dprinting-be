package com.tuni3d.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerifyOtpRequest {

    @NotBlank
    @Pattern(regexp = "^(\\+84\\d{9}|0\\d{9})$")
    private String phone;

    @NotBlank
    @Pattern(regexp = "^\\d{6}$", message = "OTP phải 6 chữ số")
    private String otp;
}
