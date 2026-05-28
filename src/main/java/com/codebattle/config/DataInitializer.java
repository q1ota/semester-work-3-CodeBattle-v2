package com.codebattle.config;

import com.codebattle.entity.User;
import com.codebattle.repository.RoleRepository;
import com.codebattle.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        var adminRole = roleRepository.findByName("ADMIN")
            .orElseThrow(() -> new IllegalStateException("Роль ADMIN не найдена в БД"));

        var existing = userRepository.findByUsername("admin");
        if (existing.isPresent()) {
            var user = existing.get();
            boolean hasAdmin = user.getRoles().stream().anyMatch(r -> r.getName().equals("ADMIN"));
            if (!hasAdmin) {
                user.getRoles().add(adminRole);
                userRepository.save(user);
            }
            return;
        }

        userRepository.save(User.builder()
            .username("admin")
            .passwordHash(passwordEncoder.encode("admin"))
            .roles(new HashSet<>(Set.of(adminRole)))
            .build());
    }
}
