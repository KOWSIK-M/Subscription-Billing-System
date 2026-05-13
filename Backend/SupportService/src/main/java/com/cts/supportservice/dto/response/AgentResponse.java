package com.cts.supportservice.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentResponse {
    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private boolean active;
    private Long createdByAdminId;
    private String createdByAdminName;
    private LocalDateTime createdAt;
}
