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
 * Mud2 (PS.04) acrescentou o status PLANO_REPROVADO ao enum StudentOfferStatus.
 *
 * O Hibernate cria uma restrição CHECK com os valores do enum nas colunas de status,
 * mas o ddl-auto=update não atualiza restrições de tabelas que já existem. Em bancos
 * criados antes da Mud2, salvar PLANO_REPROVADO violaria a restrição antiga.
 *
 * Esta migração remove apenas essas restrições antigas de status de inscrição (se
 * existirem). Bancos novos não são afetados: o Hibernate já cria a restrição com o novo valor.
 */
@Component
@Order(0)
public class StatusConstraintMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StatusConstraintMigration.class);

    /** tabela -> restrição gerada pelo Hibernate para o enum StudentOfferStatus. */
    private static final List<String[]> LEGACY_CONSTRAINTS = List.of(
            new String[]{"offer_students", "offer_students_status_check"},
            new String[]{"status_change_logs", "status_change_logs_new_status_check"},
            new String[]{"status_change_logs", "status_change_logs_previous_status_check"},
            new String[]{"offer_student_status_logs", "offer_student_status_logs_new_status_check"},
            new String[]{"offer_student_status_logs", "offer_student_status_logs_previous_status_check"}
    );

    private final JdbcTemplate jdbcTemplate;

    public StatusConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String[] item : LEGACY_CONSTRAINTS) {
            String table = item[0];
            String constraint = item[1];
            String definition = jdbcTemplate.query(
                    "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conname = ?",
                    rs -> rs.next() ? rs.getString(1) : null,
                    constraint);
            if (definition != null && !definition.contains("PLANO_REPROVADO")) {
                jdbcTemplate.execute("ALTER TABLE " + table + " DROP CONSTRAINT " + constraint);
                log.info("Mud2: removida a restrição antiga {} da tabela {}.", constraint, table);
            }
        }
    }
}
