package com.cts.authservice.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UpdateSubscriberRequest {
    private String phone;
    private String companyName;
    private String billingAddress;
    private String city;
    private String state;
    private String country;
    private String zipCode;
    private String currency;
    private String timezone;
}
