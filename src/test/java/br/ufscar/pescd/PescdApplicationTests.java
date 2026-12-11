package br.ufscar.pescd;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Teste de integração: sobe o contexto completo do Spring e precisa do PostgreSQL
 * (docker compose up -d). Fica fora do ./mvnw test padrão; rode com:
 *   ./mvnw test -Dtest.excludedGroups=
 */
@Tag("integration")
@SpringBootTest
class PescdApplicationTests {

	@Test
	void contextLoads() {
	}

}
