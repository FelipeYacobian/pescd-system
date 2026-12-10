package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.PublicUserResponse;
import br.ufscar.pescd.dto.UserForm;
import br.ufscar.pescd.exception.DuplicateResourceException;
import br.ufscar.pescd.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserApiControllerTest {

    private static final Long ID = 7L;
    private static final PublicUserResponse USUARIO = new PublicUserResponse(
            ID, "Ana Silva", "ana@ufscar.br", "ana", "PROFESSOR", true);

    @Mock
    private UserService userService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AdminUserApiController controller;

    private final UserForm form = new UserForm();

    @BeforeEach
    void simulaRequisicaoAtual() {
        // create() monta o cabeçalho Location a partir da requisição corrente.
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest("POST", "/api/admin/users")));
    }

    @AfterEach
    void limpaRequisicaoAtual() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void listDevolveOsUsuarios() {
        when(userService.findAllPublic()).thenReturn(List.of(USUARIO));

        assertThat(controller.list()).containsExactly(USUARIO);
    }

    @Test
    void findByIdDevolveOUsuario() {
        when(userService.findPublicById(ID)).thenReturn(USUARIO);

        assertThat(controller.findById(ID)).isEqualTo(USUARIO);
    }

    @Test
    void findByIdPropagaUsuarioInexistente() {
        when(userService.findPublicById(ID)).thenThrow(new EntityNotFoundException("Usuário não encontrado."));

        assertThatThrownBy(() -> controller.findById(ID)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void createDevolve201ComOEnderecoDoNovoUsuario() {
        when(userService.createFromApi(form)).thenReturn(USUARIO);

        ResponseEntity<PublicUserResponse> resposta = controller.create(form);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resposta.getHeaders().getLocation())
                .isEqualTo(URI.create("http://localhost/api/admin/users/7"));
        assertThat(resposta.getBody()).isEqualTo(USUARIO);
    }

    @Test
    void createPropagaUsuarioDuplicado() {
        when(userService.createFromApi(form)).thenThrow(new DuplicateResourceException("Já existe."));

        assertThatThrownBy(() -> controller.create(form)).isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateUsaOIdDaUrl() {
        form.setId(999L);
        when(userService.updateFromApi(form)).thenReturn(USUARIO);

        assertThat(controller.update(ID, form)).isEqualTo(USUARIO);
        assertThat(form.getId()).isEqualTo(ID);
    }

    @Test
    void updatePropagaUsuarioInexistente() {
        when(userService.updateFromApi(form)).thenThrow(new EntityNotFoundException("Usuário não encontrado."));

        assertThatThrownBy(() -> controller.update(ID, form)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void deleteDevolve204() {
        when(authentication.getName()).thenReturn("admin");

        ResponseEntity<Void> resposta = controller.delete(ID, authentication);

        verify(userService).delete(ID, "admin");
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(resposta.getBody()).isNull();
    }

    @Test
    void deletePropagaTentativaDeAutoexclusao() {
        when(authentication.getName()).thenReturn("admin");
        doThrow(new IllegalArgumentException("Você não pode remover seu próprio usuário."))
                .when(userService).delete(ID, "admin");

        assertThatThrownBy(() -> controller.delete(ID, authentication))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blockDevolveOUsuarioBloqueado() {
        PublicUserResponse bloqueado = new PublicUserResponse(
                ID, "Ana Silva", "ana@ufscar.br", "ana", "PROFESSOR", false);
        when(authentication.getName()).thenReturn("admin");
        when(userService.block(ID, "admin")).thenReturn(bloqueado);

        assertThat(controller.block(ID, authentication)).isEqualTo(bloqueado);
    }

    @Test
    void blockPropagaTentativaDeBloquearASiMesmo() {
        when(authentication.getName()).thenReturn("admin");
        when(userService.block(ID, "admin"))
                .thenThrow(new IllegalArgumentException("Você não pode bloquear seu próprio usuário."));

        assertThatThrownBy(() -> controller.block(ID, authentication))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unblockDevolveOUsuarioAtivo() {
        when(authentication.getName()).thenReturn("admin");
        when(userService.unblock(ID, "admin")).thenReturn(USUARIO);

        assertThat(controller.unblock(ID, authentication)).isEqualTo(USUARIO);
    }

    @Test
    void unblockPropagaUsuarioInexistente() {
        when(authentication.getName()).thenReturn("admin");
        when(userService.unblock(ID, "admin"))
                .thenThrow(new EntityNotFoundException("Usuário não encontrado."));

        assertThatThrownBy(() -> controller.unblock(ID, authentication))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
