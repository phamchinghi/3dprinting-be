package com.tini3d.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendOtpRequest {

    /** VN phone: 10 chữ số bắt đầu với 0, hoặc dạng +84 9 chữ số. */
    @NotBlank
    @Pattern(regexp = "^(\\+84\\d{9}|0\\d{9})$", message = "Phone phải là VN format: 0XXXXXXXXX hoặc +84XXXXXXXXX")
    private String phone;
}
