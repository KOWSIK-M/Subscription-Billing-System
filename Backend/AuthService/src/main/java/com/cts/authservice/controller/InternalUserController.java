package com.cts.authservice.controller;

import com.cts.authservice.dto.response.SubscriberResponse;
import com.cts.authservice.dto.response.UserResponse;
import com.cts.authservice.service.SubscriberService;
import com.cts.authservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalUserController {
    private final UserService userService;
    private final SubscriberService subscriberService;


    @GetMapping("/users/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        log.info("INTERNAL GET /internal/users/{}", id);
        return userService.getUserById(id);
    }


    @GetMapping("/subscribers/{userId}")
    public ResponseEntity<SubscriberResponse> getSubscriberByUserId(@PathVariable Long userId) {
        log.info("INTERNAL GET /internal/subscribers/{}", userId);
        return subscriberService.getByUserId(userId);
    }
}
