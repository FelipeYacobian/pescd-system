package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.OfferView;
import br.ufscar.pescd.security.RoleRedirectService;
import br.ufscar.pescd.service.OfferService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private OfferService offerService;

    @Mock
    private RoleRedirectService roleRedirectService;

    @InjectMocks
    private AuthController controller;

    @Test
    void loginExibeATelaDeLogin() {
        assertThat(controller.login()).isEqualTo("login");
    }

    @Test
    void accessDeniedExibeATelaDeAcessoNegado() {
        assertThat(controller.accessDenied()).isEqualTo("access-denied");
    }

    @Test
    void homeExibeAsOfertasPublicas() {
        Model model = new ExtendedModelMap();
        List<OfferView> ofertas = List.of(new OfferView("Oferta", "2026/1",
                LocalDate.of(2026, 3, 3), LocalDate.of(2026, 7, 10), "Professor", 2L));
        when(offerService.findPublicOffers()).thenReturn(ofertas);

        assertThat(controller.home(model)).isEqualTo("index");
        assertThat(model.getAttribute("offers")).isEqualTo(ofertas);
    }

    @Test
    void dashboardSemAutenticacaoVaiParaOLogin() {
        assertThat(controller.dashboard(null)).isEqualTo("redirect:/login");
        verifyNoInteractions(roleRedirectService);
    }

    @Test
    void dashboardComAutenticacaoNaoConfirmadaVaiParaOLogin() {
        Authentication naoConfirmada = UsernamePasswordAuthenticationToken.unauthenticated("ana", "senha");

        assertThat(controller.dashboard(naoConfirmada)).isEqualTo("redirect:/login");
        verifyNoInteractions(roleRedirectService);
    }

    @Test
    void dashboardAutenticadoVaiParaODestinoDoPerfil() {
        Authentication autenticada = UsernamePasswordAuthenticationToken.authenticated(
                "ana", null, AuthorityUtils.createAuthorityList("ROLE_ALUNO"));
        when(roleRedirectService.resolveRedirectPath(autenticada.getAuthorities())).thenReturn("/aluno/ofertas");

        assertThat(controller.dashboard(autenticada)).isEqualTo("redirect:/aluno/ofertas");
    }

    @Test
    void dashboardsDeSecretarioEProfessorExibemAMesmaTela() {
        assertThat(controller.secretarioDashboard()).isEqualTo("dashboard");
        assertThat(controller.professorDashboard()).isEqualTo("dashboard");
    }
}
