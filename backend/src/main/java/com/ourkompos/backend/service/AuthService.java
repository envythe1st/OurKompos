package com.ourkompos.backend.service;

import com.ourkompos.backend.dto.auth.AuthResponse;
import com.ourkompos.backend.dto.auth.LoginRequest;
import com.ourkompos.backend.dto.auth.RegisterRequest;
import com.ourkompos.backend.dto.auth.UserProfileResponse;
import com.ourkompos.backend.entity.Role;
import com.ourkompos.backend.entity.User;
import com.ourkompos.backend.exception.BusinessRuleException;
import com.ourkompos.backend.exception.ResourceNotFoundException;
import com.ourkompos.backend.repository.UserRepository;
import com.ourkompos.backend.security.CustomUserDetailsService;
import com.ourkompos.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedHp = request.getNoHp().trim();
        String normalizedRumah = request.getNoRumah().trim();

        if (userRepository.existsByNoHp(normalizedHp)) {
            throw new BusinessRuleException("Nomor HP sudah terdaftar");
        }
        if (userRepository.existsByNoRumah(normalizedRumah)) {
            throw new BusinessRuleException("Nomor rumah sudah terdaftar");
        }

        User user = User.builder()
                .noRumah(normalizedRumah)
                .namaLengkap(request.getNamaLengkap().trim())
                .noHp(normalizedHp)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(Role.WARGA)
                .qrToken(generateUniqueQrToken())
                .saldoDiskon(BigDecimal.ZERO)
                .build();

        User saved = userRepository.save(user);
        return buildAuthResponse(saved);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedHp = request.getNoHp().trim();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedHp, request.getPassword())
        );

        User user = userRepository.findByNoHp(normalizedHp)
                .orElseThrow(() -> new ResourceNotFoundException("Pengguna tidak ditemukan"));

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser(String noHp) {
        User user = userRepository.findByNoHp(noHp)
                .orElseThrow(() -> new ResourceNotFoundException("Pengguna tidak ditemukan"));
        return toProfileResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getNoHp());
        Map<String, Object> claims = Map.of(
                "userId", user.getId(),
                "role", user.getRole().name()
        );
        String token = jwtService.generateToken(userDetails, claims);
        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .user(toProfileResponse(user))
                .build();
    }

    private UserProfileResponse toProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .noRumah(user.getNoRumah())
                .namaLengkap(user.getNamaLengkap())
                .noHp(user.getNoHp())
                .role(user.getRole())
                .qrToken(user.getQrToken())
                .saldoDiskon(user.getSaldoDiskon())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private String generateUniqueQrToken() {
        return "QR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
}
