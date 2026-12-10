package br.ufscar.pescd.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.core.authority.AuthorityUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoleRedirectServiceTest {

    private final RoleRedirectService service = new RoleRedirectService();

    @ParameterizedTest
    @CsvSource({
            "ROLE_ADMIN,      /admin/users",
            "ROLE_SECRETARIO, /secretary/offers",
            "ROLE_PROFESSOR,  /dashboard/professor",
            "ROLE_ALUNO,      /aluno/ofertas"
    })
    void cadaPerfilTemSeuDestino(String role, String destino) {
        assertThat(service.resolveRedirectPath(AuthorityUtils.createAuthorityList(role))).isEqualTo(destino);
    }

    @Test
    void perfilDesconhecidoVaiParaODashboard() {
        assertThat(service.resolveRedirectPath(AuthorityUtils.createAuthorityList("ROLE_OUTRO")))
                .isEqualTo("/dashboard");
    }

    @Test
    void semPerfilVaiParaODashboard() {
        assertThat(service.resolveRedirectPath(List.of())).isEqualTo("/dashboard");
    }

    @ParameterizedTest
    @CsvSource({
            "ROLE_ALUNO,     ROLE_ADMIN,      /admin/users",
            "ROLE_PROFESSOR, ROLE_SECRETARIO, /secretary/offers",
            "ROLE_ALUNO,     ROLE_PROFESSOR,  /dashboard/professor"
    })
    void comVariosPerfisPrevaleceODeMaiorPrioridade(String primeiro, String segundo, String destino) {
        assertThat(service.resolveRedirectPath(AuthorityUtils.createAuthorityList(primeiro, segundo)))
                .isEqualTo(destino);
    }
}
