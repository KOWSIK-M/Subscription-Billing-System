package com.cts.authservice.dto.response;

import lombok.*;

import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class AuthResponse {
    private String message;
    private Long userId;
    private String username;
    private String firstName;
    private String lastName;
    private List<String> roles;
}