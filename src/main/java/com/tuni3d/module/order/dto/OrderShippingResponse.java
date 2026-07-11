package com.tuni3d.module.order.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OrderShippingResponse {

    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String address;
    private String district;
    private String province;
}
