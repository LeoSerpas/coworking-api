package com.coworking.api.security;

import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import com.coworking.api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService service;

    @Test
    void loadUserByUsername_conUsuarioExistente_devuelveLaEntidadUser() {
        User user = User.builder()
                .id(1L).name("Ana Lopez").username("ana.lopez").email("ana@example.com")
                .password("hashed").role(Role.USER).enabled(true).build();
        when(userRepository.findByUsername("ana.lopez")).thenReturn(Optional.of(user));

        UserDetails result = service.loadUserByUsername("ana.lopez");

        assertThat(result).isEqualTo(user);
    }

    @Test
    void loadUserByUsername_conUsuarioInexistente_lanzaUsernameNotFoundException() {
        when(userRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("fantasma"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("fantasma");
    }
}
