package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.UserForm;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserControllerTest {

    private static final Long ID = 7L;
    private static final String LISTA = "redirect:/admin/users";
    private static final String FORMULARIO = "admin/users/form";

    @Mock
    private UserService userService;

    @Mock
    private Authentication authentication;

    @Mock
    private BindingResult bindingResult;

    @InjectMocks
    private AdminUserController controller;

    private final Model model = new ExtendedModelMap();
    private final RedirectAttributes redirect = new RedirectAttributesModelMap();
    private final UserForm form = new UserForm();

    @Test
    void perfisDisponiveisNaoIncluemAluno() {
        assertThat(controller.roles())
                .containsExactly(UserRole.ADMIN, UserRole.SECRETARIO, UserRole.PROFESSOR);
    }

    @Test
    void listExibeUsuariosEOUsuarioLogado() {
        List<User> usuarios = List.of(new User());
        when(userService.findAll()).thenReturn(usuarios);
        when(authentication.getName()).thenReturn("admin");

        assertThat(controller.list(model, authentication)).isEqualTo("admin/users/list");
        assertThat(model.getAttribute("users")).isEqualTo(usuarios);
        assertThat(model.getAttribute("loggedUsername")).isEqualTo("admin");
    }

    @Test
    void createFormExibeFormularioVazio() {
        assertThat(controller.createForm(model)).isEqualTo(FORMULARIO);
        assertThat(model.getAttribute("userForm")).isInstanceOfSatisfying(UserForm.class,
                vazio -> assertThat(vazio.getUsername()).isNull());
        assertThat(model.getAttribute("isEdit")).isEqualTo(false);
    }

    @Test
    void createGravaERedireciona() {
        when(userService.validateBusinessRules(form, bindingResult, false)).thenReturn(true);

        assertThat(controller.create(form, bindingResult, model, redirect)).isEqualTo(LISTA);

        verify(userService).create(form);
        assertThat(redirect.getFlashAttributes().get("successMessage"))
                .isEqualTo("Usuário cadastrado com sucesso.");
    }

    @Test
    void createInvalidoReexibeOFormularioSemGravar() {
        when(userService.validateBusinessRules(form, bindingResult, false)).thenReturn(false);

        assertThat(controller.create(form, bindingResult, model, redirect)).isEqualTo(FORMULARIO);

        verify(userService, never()).create(any());
        assertThat(model.getAttribute("isEdit")).isEqualTo(false);
        assertThat(redirect.getFlashAttributes()).isEmpty();
    }

    @Test
    void editFormExibeOsDadosDoUsuario() {
        User user = new User();
        when(userService.findById(ID)).thenReturn(user);
        when(userService.toForm(user)).thenReturn(form);

        assertThat(controller.editForm(ID, model)).isEqualTo(FORMULARIO);
        assertThat(model.getAttribute("userForm")).isSameAs(form);
        assertThat(model.getAttribute("isEdit")).isEqualTo(true);
    }

    @Test
    void editFormPropagaUsuarioInexistente() {
        when(userService.findById(ID)).thenThrow(new EntityNotFoundException("Usuário não encontrado."));

        assertThatThrownBy(() -> controller.editForm(ID, model)).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void updateUsaOIdDaUrlGravaERedireciona() {
        form.setId(999L);
        when(userService.validateBusinessRules(form, bindingResult, true)).thenReturn(true);

        assertThat(controller.update(ID, form, bindingResult, model, redirect)).isEqualTo(LISTA);

        assertThat(form.getId()).isEqualTo(ID);
        verify(userService).update(form);
        assertThat(redirect.getFlashAttributes().get("successMessage"))
                .isEqualTo("Usuário atualizado com sucesso.");
    }

    @Test
    void updateInvalidoReexibeOFormularioSemGravar() {
        when(userService.validateBusinessRules(form, bindingResult, true)).thenReturn(false);

        assertThat(controller.update(ID, form, bindingResult, model, redirect)).isEqualTo(FORMULARIO);

        verify(userService, never()).update(any());
        assertThat(model.getAttribute("isEdit")).isEqualTo(true);
        assertThat(redirect.getFlashAttributes()).isEmpty();
    }

    @Test
    void deleteRemoveEExibeMensagemDeSucesso() {
        when(authentication.getName()).thenReturn("admin");

        assertThat(controller.delete(ID, authentication, redirect)).isEqualTo(LISTA);

        verify(userService).delete(ID, "admin");
        assertThat(redirect.getFlashAttributes().get("successMessage"))
                .isEqualTo("Usuário removido com sucesso.");
        assertThat(redirect.getFlashAttributes().containsKey("errorMessage")).isFalse();
    }

    @Test
    void deleteDoProprioUsuarioExibeMensagemDeErro() {
        when(authentication.getName()).thenReturn("admin");
        doThrow(new IllegalArgumentException("Você não pode remover seu próprio usuário."))
                .when(userService).delete(ID, "admin");

        assertThat(controller.delete(ID, authentication, redirect)).isEqualTo(LISTA);

        assertThat(redirect.getFlashAttributes().get("errorMessage"))
                .isEqualTo("Você não pode remover seu próprio usuário.");
        assertThat(redirect.getFlashAttributes().containsKey("successMessage")).isFalse();
    }
}
