package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.AuthLoginRequest;
import br.ufscar.pescd.dto.AuthResponse;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.security.RoleRedirectService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthApiControllerTest {

    private static final AuthResponse RESPOSTA_ESPERADA = new AuthResponse(
            7L, "Ana Silva", "ana@ufscar.br", "ana", "ALUNO", List.of("ROLE_ALUNO"), "/aluno/ofertas");

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRedirectService roleRedirectService;

    @InjectMocks
    private AuthApiController controller;

    @Captor
    private ArgumentCaptor<Authentication> credenciais;

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final AuthLoginRequest login = new AuthLoginRequest("ana", "segredo");
    private final Authentication autenticada = UsernamePasswordAuthenticationToken.authenticated(
            "ana", null, AuthorityUtils.createAuthorityList("ROLE_ALUNO"));

    @AfterEach
    void limpaContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    private void comUsuarioCadastrado() {
        User user = new User();
        user.setId(7L);
        user.setFullName("Ana Silva");
        user.setEmail("ana@ufscar.br");
        user.setUsername("ana");
        user.setRole(UserRole.ALUNO);
        when(userRepository.findByUsername("ana")).thenReturn(Optional.of(user));
        when(roleRedirectService.resolveRedirectPath(autenticada.getAuthorities())).thenReturn("/aluno/ofertas");
    }

    // ------------------------------------------------------------------ login

    @Test
    void loginDevolveOsDadosDoUsuario() {
        when(authenticationManager.authenticate(any())).thenReturn(autenticada);
        comUsuarioCadastrado();

        ResponseEntity<AuthResponse> resposta = controller.login(login, request);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resposta.getBody()).isEqualTo(RESPOSTA_ESPERADA);
    }

    @Test
    void loginAutenticaComAsCredenciaisInformadas() {
        when(authenticationManager.authenticate(any())).thenReturn(autenticada);
        comUsuarioCadastrado();

        controller.login(login, request);

        verify(authenticationManager).authenticate(credenciais.capture());
        assertThat(credenciais.getValue().getPrincipal()).isEqualTo("ana");
        assertThat(credenciais.getValue().getCredentials()).isEqualTo("segredo");
    }

    @Test
    void loginGuardaAAutenticacaoNaSessao() {
        when(authenticationManager.authenticate(any())).thenReturn(autenticada);
        comUsuarioCadastrado();

        controller.login(login, request);

        assertThat(request.getSession(false)).isNotNull();
        SecurityContext contexto = (SecurityContext) request.getSession(false)
                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        assertThat(contexto.getAuthentication()).isSameAs(autenticada);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(autenticada);
    }

    @Test
    void loginComCredenciaisInvalidasNaoCriaSessao() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("inválidas"));

        assertThatThrownBy(() -> controller.login(login, request)).isInstanceOf(BadCredentialsException.class);

        assertThat(request.getSession(false)).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(userRepository);
    }

    @Test
    void loginDeUsuarioBloqueadoDevolve403ComMensagem() throws Exception {
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("User is disabled"));
        // MockMvc isolado (sem contexto Spring), para passar pelo @ExceptionHandler do controller.
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ana\",\"password\":\"segredo\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Sua conta está bloqueada. Procure o administrador."))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    void loginDeUsuarioBloqueadoNaoCriaSessao() {
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("User is disabled"));

        assertThatThrownBy(() -> controller.login(login, request)).isInstanceOf(DisabledException.class);

        assertThat(request.getSession(false)).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(userRepository);
    }

    @Test
    void loginFalhaQuandoUsuarioAutenticadoNaoEstaNoBanco() {
        when(authenticationManager.authenticate(any())).thenReturn(autenticada);
        when(userRepository.findByUsername("ana")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.login(login, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário autenticado não encontrado.");
    }

    // --------------------------------------------------------------------- me

    @Test
    void meDevolveOUsuarioDaSessao() {
        comUsuarioCadastrado();

        ResponseEntity<AuthResponse> resposta = controller.me(autenticada);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resposta.getBody()).isEqualTo(RESPOSTA_ESPERADA);
    }

    @Test
    void meFalhaQuandoUsuarioNaoEstaMaisNoBanco() {
        when(userRepository.findByUsername("ana")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.me(autenticada))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário autenticado não encontrado.");
    }

    // ----------------------------------------------------------------- logout

    @Test
    void logoutAutenticadoEncerraASessao() {
        MockHttpSession sessao = (MockHttpSession) request.getSession(true);
        SecurityContextHolder.getContext().setAuthentication(autenticada);

        ResponseEntity<Void> resposta = controller.logout(request, response, autenticada);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(sessao.isInvalid()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void logoutSemAutenticacaoEncerraASessaoExistente() {
        MockHttpSession sessao = (MockHttpSession) request.getSession(true);

        ResponseEntity<Void> resposta = controller.logout(request, response, null);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(sessao.isInvalid()).isTrue();
    }

    @Test
    void logoutSemAutenticacaoNemSessaoNaoCriaSessao() {
        ResponseEntity<Void> resposta = controller.logout(request, response, null);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(request.getSession(false)).isNull();
    }
}
