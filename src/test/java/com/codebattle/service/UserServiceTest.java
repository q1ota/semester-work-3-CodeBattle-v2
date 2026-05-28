package com.codebattle.service;

import com.codebattle.entity.Role;
import com.codebattle.entity.User;
import com.codebattle.repository.RoleRepository;
import com.codebattle.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserService userService;

    @Test
    void register_success_returnsUser() {
        Role role = new Role();
        role.setName("USER");
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        User saved = User.builder().id(1L).username("alice").passwordHash("hashed").build();
        when(userRepository.save(any(User.class))).thenReturn(saved);

        User result = userService.register("alice", "secret123");

        assertThat(result.getUsername()).isEqualTo("alice");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateUsername_throws() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> userService.register("alice", "pass"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("уже существует");
    }

    @Test
    void register_roleNotFound_throws() {
        when(userRepository.existsByUsername("bob")).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.register("bob", "pass"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("USER");
    }

    @Test
    void findByUsername_existing_returnsUser() {
        User user = User.builder().id(2L).username("bob").build();
        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(user));

        User result = userService.findByUsername("bob");

        assertThat(result.getId()).isEqualTo(2L);
    }

    @Test
    void findByUsername_missing_throws() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findByUsername("ghost"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findAll_returnsList() {
        User u1 = User.builder().id(1L).username("a").build();
        User u2 = User.builder().id(2L).username("b").build();
        when(userRepository.findAll()).thenReturn(List.of(u1, u2));

        List<User> result = userService.findAll();

        assertThat(result).hasSize(2);
    }
}
