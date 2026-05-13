package com.cts.authservice.service;

import com.cts.authservice.dto.request.UpdateSubscriberRequest;
import com.cts.authservice.dto.response.SubscriberResponse;
import com.cts.authservice.model.Subscriber;
import com.cts.authservice.model.Users;
import com.cts.authservice.repository.SubscriberRepository;
import com.cts.authservice.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriberService {

    private final SubscriberRepository subscriberRepository;
    private final UserRepository userRepository;

    public ResponseEntity<SubscriberResponse> getMyProfile(String username) {
        log.info("Fetching subscriber profile for: {}", username);

        Users user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        // Auto-create if missing (handles users registered before this feature)
        Subscriber subscriber = subscriberRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    log.info("Subscriber profile missing for user: {}, creating one", username);
                    return createSubscriberProfile(user);
                });

        return ResponseEntity.ok(mapToResponse(user, subscriber));
    }
    public ResponseEntity<SubscriberResponse> getByUserId(Long userId) {
        log.info("Fetching subscriber for userId: {}", userId);

        Users user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        Subscriber subscriber = subscriberRepository.findByUserId(userId)
                .orElseGet(() -> {
                    log.info("Subscriber profile missing for userId: {}, creating one", userId);
                    return createSubscriberProfile(user);
                });
        return ResponseEntity.ok(mapToResponse(user, subscriber));
    }

    @Transactional
    public ResponseEntity<SubscriberResponse> updateMyProfile(
            String username, UpdateSubscriberRequest request) {
        log.info("Updating subscriber profile for: {}", username);
        Users user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        Subscriber subscriber = subscriberRepository.findByUserId(user.getId()).orElse(null);
        if (subscriber == null) return ResponseEntity.notFound().build();

        if (request.getPhone() != null) subscriber.setPhone(request.getPhone());
        if (request.getCompanyName() != null) subscriber.setCompanyName(request.getCompanyName());
        if (request.getBillingAddress() != null) subscriber.setBillingAddress(request.getBillingAddress());
        if (request.getCity() != null) subscriber.setCity(request.getCity());
        if (request.getState() != null) subscriber.setState(request.getState());
        if (request.getCountry() != null) subscriber.setCountry(request.getCountry());
        if (request.getZipCode() != null) subscriber.setZipCode(request.getZipCode());
        if (request.getCurrency() != null) subscriber.setCurrency(request.getCurrency());
        if (request.getTimezone() != null) subscriber.setTimezone(request.getTimezone());

        subscriberRepository.save(subscriber);
        log.info("Subscriber profile updated for: {}", username);
        return ResponseEntity.ok(mapToResponse(user, subscriber));
    }

    @Transactional
    public Subscriber createSubscriberProfile(Users user) {
        log.info("Creating subscriber profile for: {}", user.getUsername());
        Subscriber subscriber = Subscriber.builder()
                .user(user)
                .currency("INR")
                .timezone("Asia/Kolkata")
                .build();
        return subscriberRepository.save(subscriber);
    }

    private SubscriberResponse mapToResponse(Users user, Subscriber subscriber) {
        return SubscriberResponse.builder()
                .subscriberId(subscriber.getId())
                .userId(user.getId())
                .phone(subscriber.getPhone())
                .companyName(subscriber.getCompanyName())
                .billingAddress(subscriber.getBillingAddress())
                .city(subscriber.getCity())
                .state(subscriber.getState())
                .country(subscriber.getCountry())
                .zipCode(subscriber.getZipCode())
                .currency(subscriber.getCurrency())
                .timezone(subscriber.getTimezone())
                .createdAt(subscriber.getCreatedAt())
                .updatedAt(subscriber.getUpdatedAt())
                .build();
    }
}
