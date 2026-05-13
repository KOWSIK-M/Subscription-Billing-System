package com.cts.supportservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AddReplyRequest {

    @NotBlank(message = "Reply message must not be blank")
    @Size(max = 5000, message = "Reply must not exceed 5000 characters")
    private String message;

    /**
     * When true, this reply is an internal agent note — it will NOT be shown to the subscriber.
     * Only support staff can post internal notes.
     */
    private boolean internal;
}
