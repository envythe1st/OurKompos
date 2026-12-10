package com.ourkompos.backend.security;

import com.ourkompos.backend.entity.User;
import com.ourkompos.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String noHp) throws UsernameNotFoundException {
        User user = userRepository.findByNoHp(noHp)
                .orElseThrow(() -> new UsernameNotFoundException("Pengguna tidak ditemukan: " + noHp));

        return new org.springframework.security.core.userdetails.User(
                user.getNoHp(),
                user.getPasswordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }
}
