package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.PublicUserResponse;
import br.ufscar.pescd.dto.UserForm;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.exception.DuplicateResourceException;
import br.ufscar.pescd.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Long ID = 7L;
    private static final String EMAIL = "ana@ufscar.br";
    private static final String USERNAME = "ana";
    private static final String SENHA = "segredo1";
    private static final String SENHA_CODIFICADA = "hash-novo";
    private static final String SENHA_ANTIGA = "hash-antigo";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Captor
    private ArgumentCaptor<User> userCaptor;

    private UserForm form;

    @BeforeEach
    void setUp() {
        form = new UserForm();
        form.setId(ID);
        form.setFullName("Ana Silva");
        form.setEmail(EMAIL);
        form.setUsername(USERNAME);
        form.setPassword(SENHA);
        form.setRole(UserRole.PROFESSOR);
    }

    private static User usuarioExistente() {
        User user = new User();
        user.setId(ID);
        user.setFullName("Nome Antigo");
        user.setEmail("antigo@ufscar.br");
        user.setUsername("antigo");
        user.setPassword(SENHA_ANTIGA);
        user.setRole(UserRole.SECRETARIO);
        user.setEnabled(true);
        return user;
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {

        @Test
        void findAllDevolveUsuariosNaOrdemDoRepositorio() {
            User primeiro = usuarioExistente();
            User segundo = new User();
            when(userRepository.findAllByOrderByFullNameAsc()).thenReturn(List.of(primeiro, segundo));

            assertThat(userService.findAll()).containsExactly(primeiro, segundo);
        }

        @Test
        void findAllPublicConverteTodosOsCampos() {
            when(userRepository.findAllByOrderByFullNameAsc()).thenReturn(List.of(usuarioExistente()));

            assertThat(userService.findAllPublic()).containsExactly(new PublicUserResponse(
                    ID, "Nome Antigo", "antigo@ufscar.br", "antigo", "SECRETARIO", true));
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(booleans = false)
        void usuarioSemHabilitacaoApareceComoDesabilitado(Boolean enabled) {
            User user = usuarioExistente();
            user.setEnabled(enabled);
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));

            assertThat(userService.findPublicById(ID).enabled()).isFalse();
        }

        @Test
        void findByIdDevolveUsuarioExistente() {
            User user = usuarioExistente();
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));

            assertThat(userService.findById(ID)).isSameAs(user);
        }

        @Test
        void findByIdFalhaQuandoUsuarioNaoExiste() {
            when(userRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.findById(ID))
                    .isInstanceOf(EntityNotFoundException.class)
                    .hasMessage("Usuário não encontrado.");
        }

        @Test
        void toFormCopiaOsDadosSemExporASenha() {
            UserForm resultado = userService.toForm(usuarioExistente());

            assertThat(resultado.getId()).isEqualTo(ID);
            assertThat(resultado.getFullName()).isEqualTo("Nome Antigo");
            assertThat(resultado.getEmail()).isEqualTo("antigo@ufscar.br");
            assertThat(resultado.getUsername()).isEqualTo("antigo");
            assertThat(resultado.getRole()).isEqualTo(UserRole.SECRETARIO);
            assertThat(resultado.getPassword()).isNull();
        }
    }

    @Nested
    @DisplayName("validateBusinessRules")
    class ValidateBusinessRules {

        private BindingResult erros;

        @BeforeEach
        void setUp() {
            erros = new BeanPropertyBindingResult(form, "userForm");
        }

        private void assertUnicoErro(String campo, String codigo) {
            assertThat(erros.getFieldErrors())
                    .extracting(FieldError::getField, FieldError::getCode)
                    .containsExactly(org.assertj.core.groups.Tuple.tuple(campo, codigo));
        }

        @ParameterizedTest
        @EnumSource(value = UserRole.class, names = "ALUNO", mode = EnumSource.Mode.EXCLUDE)
        void aceitaCadastroValidoDeCadaPerfilPermitido(UserRole role) {
            form.setRole(role);

            assertThat(userService.validateBusinessRules(form, erros, false)).isTrue();
        }

        @Test
        void recusaEmailDuplicadoNoCadastro() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

            assertThat(userService.validateBusinessRules(form, erros, false)).isFalse();
            assertUnicoErro("email", "duplicate");
        }

        @Test
        void recusaUsernameDuplicadoNoCadastro() {
            when(userRepository.existsByUsername(USERNAME)).thenReturn(true);

            assertThat(userService.validateBusinessRules(form, erros, false)).isFalse();
            assertUnicoErro("username", "duplicate");
        }

        @Test
        void acumulaTodosOsErrosEncontrados() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
            when(userRepository.existsByUsername(USERNAME)).thenReturn(true);
            form.setPassword("123");
            form.setRole(UserRole.ALUNO);

            assertThat(userService.validateBusinessRules(form, erros, false)).isFalse();
            assertThat(erros.getFieldErrors()).extracting(FieldError::getField)
                    .containsExactlyInAnyOrder("email", "username", "password", "role");
        }

        @Test
        void naEdicaoDesconsideraOProprioUsuarioNaUnicidade() {
            assertThat(userService.validateBusinessRules(form, erros, true)).isTrue();

            verify(userRepository).existsByEmailAndIdNot(EMAIL, ID);
            verify(userRepository).existsByUsernameAndIdNot(USERNAME, ID);
            verify(userRepository, never()).existsByEmail(any());
            verify(userRepository, never()).existsByUsername(any());
        }

        @Test
        void recusaEmailDeOutroUsuarioNaEdicao() {
            when(userRepository.existsByEmailAndIdNot(EMAIL, ID)).thenReturn(true);

            assertThat(userService.validateBusinessRules(form, erros, true)).isFalse();
            assertUnicoErro("email", "duplicate");
        }

        @Test
        void recusaUsernameDeOutroUsuarioNaEdicao() {
            when(userRepository.existsByUsernameAndIdNot(USERNAME, ID)).thenReturn(true);

            assertThat(userService.validateBusinessRules(form, erros, true)).isFalse();
            assertUnicoErro("username", "duplicate");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void exigeSenhaNoCadastro(String senha) {
            form.setPassword(senha);

            assertThat(userService.validateBusinessRules(form, erros, false)).isFalse();
            assertUnicoErro("password", "required");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void senhaEhOpcionalNaEdicao(String senha) {
            form.setPassword(senha);

            assertThat(userService.validateBusinessRules(form, erros, true)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void recusaSenhaComCincoCaracteres(boolean editing) {
            form.setPassword("12345");

            assertThat(userService.validateBusinessRules(form, erros, editing)).isFalse();
            assertUnicoErro("password", "size");
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void aceitaSenhaComSeisCaracteres(boolean editing) {
            form.setPassword("123456");

            assertThat(userService.validateBusinessRules(form, erros, editing)).isTrue();
        }

        @Test
        void recusaPerfilAluno() {
            form.setRole(UserRole.ALUNO);

            assertThat(userService.validateBusinessRules(form, erros, false)).isFalse();
            assertUnicoErro("role", "invalid");
        }

        @Test
        void mantemReprovadoUmFormularioQueJaTinhaErros() {
            erros.rejectValue("fullName", "NotBlank");

            assertThat(userService.validateBusinessRules(form, erros, false)).isFalse();
        }
    }

    @Nested
    @DisplayName("create e createFromApi")
    class Cadastro {

        @Test
        void createGravaUsuarioHabilitadoComSenhaCodificada() {
            when(passwordEncoder.encode(SENHA)).thenReturn(SENHA_CODIFICADA);

            userService.create(form);

            verify(userRepository).save(userCaptor.capture());
            User salvo = userCaptor.getValue();
            assertThat(salvo.getFullName()).isEqualTo("Ana Silva");
            assertThat(salvo.getEmail()).isEqualTo(EMAIL);
            assertThat(salvo.getUsername()).isEqualTo(USERNAME);
            assertThat(salvo.getRole()).isEqualTo(UserRole.PROFESSOR);
            assertThat(salvo.getEnabled()).isTrue();
            assertThat(salvo.getPassword()).isEqualTo(SENHA_CODIFICADA);
        }

        @Test
        void createFromApiDevolveOUsuarioGravado() {
            when(passwordEncoder.encode(SENHA)).thenReturn(SENHA_CODIFICADA);
            when(userRepository.save(any(User.class))).thenAnswer(invocacao -> {
                User salvo = invocacao.getArgument(0);
                salvo.setId(99L);
                return salvo;
            });

            assertThat(userService.createFromApi(form)).isEqualTo(new PublicUserResponse(
                    99L, "Ana Silva", EMAIL, USERNAME, "PROFESSOR", true));
        }

        @Test
        void createFromApiRecusaEmailDuplicado() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

            assertRecusado(DuplicateResourceException.class, "Já existe um usuário com este e-mail.");
        }

        @Test
        void createFromApiRecusaUsernameDuplicado() {
            when(userRepository.existsByUsername(USERNAME)).thenReturn(true);

            assertRecusado(DuplicateResourceException.class, "Já existe um usuário com este nome de usuário.");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void createFromApiExigeSenha(String senha) {
            form.setPassword(senha);

            assertRecusado(IllegalArgumentException.class, "A senha é obrigatória.");
        }

        @Test
        void createFromApiRecusaSenhaComCincoCaracteres() {
            form.setPassword("12345");

            assertRecusado(IllegalArgumentException.class, "A senha deve ter pelo menos 6 caracteres.");
        }

        @Test
        void createFromApiAceitaSenhaComSeisCaracteres() {
            form.setPassword("123456");
            when(userRepository.save(any(User.class))).then(returnsFirstArg());

            userService.createFromApi(form);

            verify(passwordEncoder).encode("123456");
        }

        @Test
        void createFromApiRecusaPerfilAluno() {
            form.setRole(UserRole.ALUNO);

            assertRecusado(IllegalArgumentException.class,
                    "O perfil deve ser Administrador, Secretário ou Professor.");
        }

        private void assertRecusado(Class<? extends Exception> tipo, String mensagem) {
            assertThatThrownBy(() -> userService.createFromApi(form))
                    .isInstanceOf(tipo)
                    .hasMessage(mensagem);
            verify(userRepository, never()).save(any());
            verifyNoInteractions(passwordEncoder);
        }
    }

    @Nested
    @DisplayName("update e updateFromApi")
    class Edicao {

        @Test
        void updateAlteraDadosETrocaASenhaInformada() {
            User user = usuarioExistente();
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));
            when(passwordEncoder.encode(SENHA)).thenReturn(SENHA_CODIFICADA);

            userService.update(form);

            verify(userRepository).save(user);
            assertThat(user.getFullName()).isEqualTo("Ana Silva");
            assertThat(user.getEmail()).isEqualTo(EMAIL);
            assertThat(user.getUsername()).isEqualTo(USERNAME);
            assertThat(user.getRole()).isEqualTo(UserRole.PROFESSOR);
            assertThat(user.getPassword()).isEqualTo(SENHA_CODIFICADA);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void updateMantemASenhaQuandoNaoInformada(String senha) {
            User user = usuarioExistente();
            form.setPassword(senha);
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));

            userService.update(form);

            assertThat(user.getPassword()).isEqualTo(SENHA_ANTIGA);
            verifyNoInteractions(passwordEncoder);
        }

        @ParameterizedTest
        @ValueSource(booleans = {true, false})
        void updateMantemASituacaoDeBloqueio(boolean enabled) {
            User user = usuarioExistente();
            user.setEnabled(enabled);
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));

            userService.update(form);

            assertThat(user.getEnabled()).isEqualTo(enabled);
        }

        @Test
        void updateFromApiNaoDesbloqueiaOUsuario() {
            User user = usuarioExistente();
            user.setEnabled(false);
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);

            assertThat(userService.updateFromApi(form).enabled()).isFalse();
        }

        @Test
        void updateFalhaQuandoUsuarioNaoExiste() {
            when(userRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.update(form)).isInstanceOf(EntityNotFoundException.class);
            verify(userRepository, never()).save(any());
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void updateFromApiAceitaSenhaAusente(String senha) {
            User user = usuarioExistente();
            form.setPassword(senha);
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);

            assertThat(userService.updateFromApi(form)).isEqualTo(new PublicUserResponse(
                    ID, "Ana Silva", EMAIL, USERNAME, "PROFESSOR", true));
            assertThat(user.getPassword()).isEqualTo(SENHA_ANTIGA);
        }

        @Test
        void updateFromApiFalhaQuandoUsuarioNaoExiste() {
            when(userRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.updateFromApi(form)).isInstanceOf(EntityNotFoundException.class);
        }

        @Test
        void updateFromApiRecusaEmailDeOutroUsuario() {
            when(userRepository.existsByEmailAndIdNot(EMAIL, ID)).thenReturn(true);

            assertRecusado(DuplicateResourceException.class, "Já existe um usuário com este e-mail.");
        }

        @Test
        void updateFromApiRecusaUsernameDeOutroUsuario() {
            when(userRepository.existsByUsernameAndIdNot(USERNAME, ID)).thenReturn(true);

            assertRecusado(DuplicateResourceException.class, "Já existe um usuário com este nome de usuário.");
        }

        @Test
        void updateFromApiRecusaSenhaCurta() {
            form.setPassword("12345");

            assertRecusado(IllegalArgumentException.class, "A senha deve ter pelo menos 6 caracteres.");
        }

        @Test
        void updateFromApiRecusaPerfilAluno() {
            form.setRole(UserRole.ALUNO);

            assertRecusado(IllegalArgumentException.class,
                    "O perfil deve ser Administrador, Secretário ou Professor.");
        }

        private void assertRecusado(Class<? extends Exception> tipo, String mensagem) {
            assertThatThrownBy(() -> userService.updateFromApi(form))
                    .isInstanceOf(tipo)
                    .hasMessage(mensagem);
            verify(userRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("block e unblock")
    class Bloqueio {

        @Test
        void blockDesabilitaOUsuario() {
            User user = usuarioExistente();
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);

            PublicUserResponse resposta = userService.block(ID, "admin");

            verify(userRepository).save(user);
            assertThat(user.getEnabled()).isFalse();
            assertThat(resposta).isEqualTo(new PublicUserResponse(
                    ID, "Nome Antigo", "antigo@ufscar.br", "antigo", "SECRETARIO", false));
        }

        @Test
        void unblockHabilitaOUsuario() {
            User user = usuarioExistente();
            user.setEnabled(false);
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));
            when(userRepository.save(user)).thenReturn(user);

            PublicUserResponse resposta = userService.unblock(ID, "admin");

            verify(userRepository).save(user);
            assertThat(user.getEnabled()).isTrue();
            assertThat(resposta.enabled()).isTrue();
        }

        @Test
        void impedeBloquearOProprioUsuario() {
            User user = usuarioExistente();
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> userService.block(ID, "antigo"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Você não pode bloquear seu próprio usuário.");
            assertThat(user.getEnabled()).isTrue();
            verify(userRepository, never()).save(any());
        }

        @Test
        void impedeDesbloquearOProprioUsuario() {
            User user = usuarioExistente();
            user.setEnabled(false);
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> userService.unblock(ID, "antigo"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Você não pode desbloquear seu próprio usuário.");
            assertThat(user.getEnabled()).isFalse();
            verify(userRepository, never()).save(any());
        }

        @Test
        void falhaQuandoUsuarioNaoExiste() {
            when(userRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.block(ID, "admin"))
                    .isInstanceOf(EntityNotFoundException.class);
            assertThatThrownBy(() -> userService.unblock(ID, "admin"))
                    .isInstanceOf(EntityNotFoundException.class);
            verify(userRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("delete")
    class Remocao {

        @Test
        void removeOutroUsuario() {
            User user = usuarioExistente();
            when(userRepository.findById(ID)).thenReturn(Optional.of(user));

            userService.delete(ID, "admin");

            verify(userRepository).delete(user);
        }

        @Test
        void impedeRemoverOProprioUsuario() {
            when(userRepository.findById(ID)).thenReturn(Optional.of(usuarioExistente()));

            assertThatThrownBy(() -> userService.delete(ID, "antigo"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Você não pode remover seu próprio usuário.");
            verify(userRepository, never()).delete(any());
        }

        @Test
        void falhaQuandoUsuarioNaoExiste() {
            when(userRepository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.delete(ID, "admin"))
                    .isInstanceOf(EntityNotFoundException.class);
            verify(userRepository, never()).delete(any());
        }
    }
}
