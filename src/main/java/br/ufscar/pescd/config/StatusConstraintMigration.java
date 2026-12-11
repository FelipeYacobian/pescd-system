package br.ufscar.pescd.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mud2 e Mud3 acrescentaram status de reprovação ao enum StudentOfferStatus.
 *
 * O Hibernate cria uma restrição CHECK com os valores do enum nas colunas de status,
 * mas o ddl-auto=update não atualiza restrições de tabelas que já existem. Em bancos
 * criados antes dessas mudanças, salvar um status de reprovação violaria a restrição antiga.
 *
 * Esta migração remove apenas essas restrições antigas de status de inscrição (se
 * existirem). Bancos novos não são afetados: o Hibernate já cria a restrição com o novo valor.
 */
@Component
@Order(0)
public class StatusConstraintMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StatusConstraintMigration.class);

    /**
     * Restrição gerada pelo Hibernate para o enum StudentOfferStatus e o comando que a remove.
     * Os comandos são textos fixos, sem montagem dinâmica de SQL (regra java:S2077 do Sonar).
     */
    private record LegacyConstraint(String name, String dropSql) {
    }

    private static final List<LegacyConstraint> LEGACY_CONSTRAINTS = List.of(
            new LegacyConstraint("offer_students_status_check",
                    "ALTER TABLE offer_students DROP CONSTRAINT offer_students_status_check"),
            new LegacyConstraint("status_change_logs_new_status_check",
                    "ALTER TABLE status_change_logs DROP CONSTRAINT status_change_logs_new_status_check"),
            new LegacyConstraint("status_change_logs_previous_status_check",
                    "ALTER TABLE status_change_logs DROP CONSTRAINT status_change_logs_previous_status_check"),
            new LegacyConstraint("offer_student_status_logs_new_status_check",
                    "ALTER TABLE offer_student_status_logs DROP CONSTRAINT offer_student_status_logs_new_status_check"),
            new LegacyConstraint("offer_student_status_logs_previous_status_check",
                    "ALTER TABLE offer_student_status_logs DROP CONSTRAINT offer_student_status_logs_previous_status_check")
    );

    private final JdbcTemplate jdbcTemplate;

    public StatusConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (LegacyConstraint constraint : LEGACY_CONSTRAINTS) {
            String definition = jdbcTemplate.query(
                    "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conname = ?",
                    rs -> rs.next() ? rs.getString(1) : null,
                    constraint.name());
            if (definition != null && (!definition.contains("PLANO_REPROVADO")
                    || !definition.contains("RELATORIO_REPROVADO"))) {
                jdbcTemplate.execute(constraint.dropSql());
                log.info("Mud3: removida a restrição antiga {}.", constraint.name());
            }
        }
    }
}
