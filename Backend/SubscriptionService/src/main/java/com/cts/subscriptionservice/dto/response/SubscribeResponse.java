package com.cts.subscriptionservice.dto.response;

import com.cts.subscriptionservice.model.Subscription;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscribeResponse {
    private String message;
    private Subscription subscription;
}
