package com.tuni3d.module.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrderShippingRequest {

    @NotBlank @Size(max = 50)
    private String firstName;

    @NotBlank @Size(max = 50)
    private String lastName;

    @Size(max = 255)
    private String email;        // optional

    @NotBlank @Size(max = 20)
    private String phone;

    @NotBlank
    private String address;

    @Size(max = 100)
    private String district;     // optional

    @NotBlank @Size(max = 100)
    private String province;
}
