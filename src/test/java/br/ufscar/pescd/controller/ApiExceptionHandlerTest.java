package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.ApiErrorResponse;
import br.ufscar.pescd.exception.BusinessRuleException;
import br.ufscar.pescd.exception.DuplicateResourceException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiExceptionHandlerTest {

    private static final String CAMINHO = "/api/teste";

    @Mock
    private HttpServletRequest request;

    @Mock
    private MethodArgumentNotValidException erroDeValidacao;

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @BeforeEach
    void setUp() {
        when(request.getRequestURI()).thenReturn(CAMINHO);
    }

    private static ApiErrorResponse assertErro(
            ResponseEntity<ApiErrorResponse> resposta, HttpStatus status, String mensagem) {
        assertThat(resposta.getStatusCode()).isEqualTo(status);
        ApiErrorResponse corpo = resposta.getBody();
        assertThat(corpo).isNotNull();
        assertThat(corpo.status()).isEqualTo(status.value());
        assertThat(corpo.error()).isEqualTo(status.getReasonPhrase());
        assertThat(corpo.message()).isEqualTo(mensagem);
        assertThat(corpo.path()).isEqualTo(CAMINHO);
        assertThat(corpo.timestamp()).isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES));
        return corpo;
    }

    @Test
    void erroDeValidacaoDevolve400ComOsCamposInvalidos() {
        BindingResult binding = new BeanPropertyBindingResult(new Object(), "form");
        binding.addError(new FieldError("form", "nome", "O nome é obrigatório."));
        binding.addError(new FieldError("form", "email", "Informe um e-mail válido."));
        when(erroDeValidacao.getBindingResult()).thenReturn(binding);

        ResponseEntity<ApiErrorResponse> resposta = handler.handleValidation(erroDeValidacao, request);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().path()).isEqualTo(CAMINHO);
        assertThat(resposta.getBody().validationErrors()).containsExactly(
                entry("nome", "O nome é obrigatório."),
                entry("email", "Informe um e-mail válido."));
    }

    @Test
    void erroDeValidacaoSemCamposDevolveMapaVazio() {
        when(erroDeValidacao.getBindingResult())
                .thenReturn(new BeanPropertyBindingResult(new Object(), "form"));

        ResponseEntity<ApiErrorResponse> resposta = handler.handleValidation(erroDeValidacao, request);

        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().validationErrors()).isEmpty();
    }

    @Test
    void recursoDuplicadoDevolve409() {
        ApiErrorResponse corpo = assertErro(
                handler.handleDuplicate(new DuplicateResourceException("Já existe."), request),
                HttpStatus.CONFLICT, "Já existe.");

        assertThat(corpo.validationErrors()).isNull();
    }

    static Stream<RuntimeException> errosDeRegraDeNegocio() {
        return Stream.of(
                new BusinessRuleException("Regra violada."),
                new IllegalArgumentException("Regra violada."),
                new ConstraintViolationException("Regra violada.", Set.of()));
    }

    @ParameterizedTest
    @MethodSource("errosDeRegraDeNegocio")
    void regraDeNegocioVioladaDevolve400(RuntimeException erro) {
        assertErro(handler.handleBusinessRule(erro, request), HttpStatus.BAD_REQUEST, "Regra violada.");
    }

    @Test
    void entidadeInexistenteDevolve404() {
        assertErro(handler.handleNotFound(new EntityNotFoundException("Não encontrado."), request),
                HttpStatus.NOT_FOUND, "Não encontrado.");
    }

    @Test
    void credenciaisInvalidasDevolvem401SemExporOMotivo() {
        assertErro(handler.handleBadCredentials(new BadCredentialsException("detalhe interno"), request),
                HttpStatus.UNAUTHORIZED, "Nome de usuário ou senha inválidos.");
    }

    @Test
    void acessoNegadoDevolve403() {
        assertErro(handler.handleAccessDenied(new AccessDeniedException("Sem permissão."), request),
                HttpStatus.FORBIDDEN, "Sem permissão.");
    }
}
