package com.cts.supportservice.dto.request;

import com.cts.supportservice.model.TicketStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateTicketRequest {

    @NotNull(message = "Status is required")
    private TicketStatus status;

    private String agentNotes;
}
