package br.ufscar.pescd.security;

import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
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

    @ParameterizedTest
    @EnumSource(UserRole.class)
    void carregaUsuarioComSenhaEPerfil(UserRole role) {
        User user = new User();
        user.setUsername("ana");
        user.setPassword("hash");
        user.setRole(role);
        when(userRepository.findByUsername("ana")).thenReturn(Optional.of(user));

        UserDetails resultado = service.loadUserByUsername("ana");

        assertThat(resultado.getUsername()).isEqualTo("ana");
        assertThat(resultado.getPassword()).isEqualTo("hash");
        assertThat(resultado.isEnabled()).isTrue();
        assertThat(resultado.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_" + role.name());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(booleans = false)
    void usuarioBloqueadoFicaDesabilitado(Boolean enabled) {
        User user = new User();
        user.setUsername("ana");
        user.setPassword("hash");
        user.setRole(UserRole.ALUNO);
        user.setEnabled(enabled);
        when(userRepository.findByUsername("ana")).thenReturn(Optional.of(user));

        assertThat(service.loadUserByUsername("ana").isEnabled()).isFalse();
    }

    @Test
    void falhaQuandoUsuarioNaoExiste() {
        when(userRepository.findByUsername("ninguem")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("ninguem"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Usuário não encontrado");
    }
}
