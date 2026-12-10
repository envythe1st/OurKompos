package com.ourkompos.backend.service;

import com.ourkompos.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class HealthService {

    private final UserRepository userRepository;

    public Map<String, Object> getHealthStatus() {
        long userCount = userRepository.count();
        return Map.of(
                "status", "UP",
                "service", "ourkompos-backend",
                "timezone", ZoneId.systemDefault().getId(),
                "serverTime", ZonedDateTime.now().toString(),
                "registeredUsers", userCount
        );
    }
}
