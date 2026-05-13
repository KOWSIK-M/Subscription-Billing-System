package com.cts.supportservice.dto.response;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportAuthResponse {
    private Long agentId;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String token;
    private String message;
}
