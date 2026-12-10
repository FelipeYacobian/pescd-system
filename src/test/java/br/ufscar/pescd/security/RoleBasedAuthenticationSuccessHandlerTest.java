package br.ufscar.pescd.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleBasedAuthenticationSuccessHandlerTest {

    @Mock
    private RoleRedirectService roleRedirectService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private RoleBasedAuthenticationSuccessHandler handler;

    private final Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
            "ana", null, AuthorityUtils.createAuthorityList("ROLE_ADMIN"));

    @ParameterizedTest
    @CsvSource({"'', /admin/users", "/pescd, /pescd/admin/users"})
    void redirecionaParaODestinoDoPerfilDentroDoContexto(String contexto, String destino) throws Exception {
        when(request.getContextPath()).thenReturn(contexto);
        when(roleRedirectService.resolveRedirectPath(authentication.getAuthorities())).thenReturn("/admin/users");

        handler.onAuthenticationSuccess(request, response, authentication);

        verify(response).sendRedirect(destino);
    }

    @Test
    void propagaFalhaNoRedirecionamento() throws Exception {
        when(request.getContextPath()).thenReturn("");
        when(roleRedirectService.resolveRedirectPath(authentication.getAuthorities())).thenReturn("/admin/users");
        doThrow(new IOException("conexão perdida")).when(response).sendRedirect("/admin/users");

        assertThatThrownBy(() -> handler.onAuthenticationSuccess(request, response, authentication))
                .isInstanceOf(IOException.class)
                .hasMessage("conexão perdida");
    }
}
