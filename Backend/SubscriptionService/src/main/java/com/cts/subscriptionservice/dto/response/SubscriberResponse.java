package com.cts.subscriptionservice.dto.response;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class SubscriberResponse {
    private Long subscriberId;
    private Long userId;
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
