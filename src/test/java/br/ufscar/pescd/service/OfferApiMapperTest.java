package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.DocumentationDetailsResponse;
import br.ufscar.pescd.dto.OfferDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentSummaryResponse;
import br.ufscar.pescd.dto.OfferSummaryResponse;
import br.ufscar.pescd.dto.ReportDetailsResponse;
import br.ufscar.pescd.dto.ResponsibleCloseOfferSummaryResponse;
import br.ufscar.pescd.dto.StatusLogResponse;
import br.ufscar.pescd.dto.StudentEnrollmentDetailsResponse;
import br.ufscar.pescd.dto.StudentOfferSummaryResponse;
import br.ufscar.pescd.dto.UserSummaryResponse;
import br.ufscar.pescd.dto.WorkPlanDetailsResponse;
import br.ufscar.pescd.entity.Documentation;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.enums.GradeOption;
import br.ufscar.pescd.enums.OfferStatus;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.repository.DocumentationRepository;
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.ReportRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.WorkPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferApiMapperTest {

    private static final LocalDateTime ENVIO = LocalDateTime.of(2026, 5, 10, 14, 30);
    private static final LocalDateTime APROVACAO = LocalDateTime.of(2026, 6, 1, 9, 0);
    private static final LocalDateTime REPROVACAO = LocalDateTime.of(2026, 5, 20, 16, 0);

    @Mock
    private OfferStudentRepository offerStudentRepository;

    @Mock
    private WorkPlanRepository workPlanRepository;

    @Mock
    private DocumentationRepository documentationRepository;

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private StatusChangeLogRepository statusChangeLogRepository;

    @InjectMocks
    private OfferApiMapper mapper;

    private User aluno;
    private User professor;
    private Offer oferta;
    private OfferStudent inscricao;

    @BeforeEach
    void setUp() {
        aluno = usuario(1L, "aluno");
        professor = usuario(2L, "professor");

        oferta = new Offer();
        oferta.setId(10L);
        oferta.setName("Oferta PESCD");
        oferta.setSemester("2026/1");
        oferta.setStartDate(LocalDate.of(2026, 3, 3));
        oferta.setEndDate(LocalDate.of(2026, 7, 10));
        oferta.setStatus(OfferStatus.EM_ANDAMENTO);
        oferta.setResponsibleProfessor(professor);

        inscricao = inscricao(20L, StudentOfferStatus.NAO_ENVIADO);
    }

    private static User usuario(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setFullName("Nome " + username);
        user.setEmail(username + "@ufscar.br");
        user.setUsername(username);
        return user;
    }

    private static UserSummaryResponse resumo(Long id, String username) {
        return new UserSummaryResponse(id, "Nome " + username, username + "@ufscar.br", username);
    }

    private OfferStudent inscricao(Long id, StudentOfferStatus status) {
        OfferStudent os = new OfferStudent();
        os.setId(id);
        os.setOffer(oferta);
        os.setStudent(aluno);
        os.setStatus(status);
        os.setCreatedAt(ENVIO);
        return os;
    }

    private static Report relatorioConcluido(Integer frequencia, GradeOption nota) {
        Report report = new Report();
        report.setResponsavelFrequencia(frequencia);
        report.setResponsavelNota(nota);
        report.setResponsavelApprovedAt(APROVACAO);
        return report;
    }

    private static Documentation documentacaoConcluida(Integer frequencia, GradeOption nota) {
        Documentation documentation = new Documentation();
        documentation.setResponsavelFrequencia(frequencia);
        documentation.setResponsavelNota(nota);
        documentation.setResponsavelApprovedAt(APROVACAO);
        return documentation;
    }

    // lenient: em ofertas com vários alunos, o mesmo método é chamado com inscrições diferentes.
    private void comRelatorio(OfferStudent os, Report report) {
        lenient().when(reportRepository.findByOfferStudent(os)).thenReturn(Optional.of(report));
    }

    private void comDocumentacao(OfferStudent os, Documentation documentation) {
        lenient().when(documentationRepository.findByOfferStudent(os)).thenReturn(Optional.of(documentation));
    }

    // ---------------------------------------------------------------- usuário

    @Test
    void toUserSummaryCopiaOsDados() {
        assertThat(mapper.toUserSummary(professor)).isEqualTo(resumo(2L, "professor"));
    }

    @Test
    void toUserSummaryDevolveNullParaUsuarioAusente() {
        assertThat(mapper.toUserSummary(null)).isNull();
    }

    // ----------------------------------------------------------------- oferta

    @Test
    void toOfferSummaryCopiaTodosOsCampos() {
        oferta.setStatus(OfferStatus.CONCLUIDA);
        oferta.setCreatedAt(ENVIO);
        oferta.setClosureRequestedAt(APROVACAO);
        oferta.setClosedAt(APROVACAO.plusDays(1));
        oferta.setLessonsLearned("Lições");
        oferta.setClosureRequestedBy(professor);
        oferta.setClosedBy(usuario(3L, "secretario"));
        when(offerStudentRepository.countByOffer(oferta)).thenReturn(4L);

        assertThat(mapper.toOfferSummary(oferta)).isEqualTo(new OfferSummaryResponse(
                10L, "Oferta PESCD", "2026/1",
                LocalDate.of(2026, 3, 3), LocalDate.of(2026, 7, 10),
                OfferStatus.CONCLUIDA, "Concluída",
                ENVIO, APROVACAO, APROVACAO.plusDays(1), "Lições",
                resumo(2L, "professor"), resumo(2L, "professor"), resumo(3L, "secretario"),
                4L));
    }

    @Test
    void toOfferSummaryAceitaOfertaSemResponsavelNemEncerramento() {
        oferta.setResponsibleProfessor(null);

        OfferSummaryResponse resultado = mapper.toOfferSummary(oferta);

        assertThat(resultado.responsibleProfessor()).isNull();
        assertThat(resultado.closureRequestedBy()).isNull();
        assertThat(resultado.closedBy()).isNull();
    }

    @Test
    void toOfferDetailsIncluiOsAlunos() {
        OfferDetailsResponse resultado = mapper.toOfferDetails(oferta, List.of(inscricao));

        assertThat(resultado.offer().id()).isEqualTo(10L);
        assertThat(resultado.students()).extracting(OfferStudentSummaryResponse::enrollmentId)
                .containsExactly(20L);
    }

    @Test
    void toOfferDetailsAceitaOfertaSemAlunos() {
        assertThat(mapper.toOfferDetails(oferta, List.of()).students()).isEmpty();
    }

    // -------------------------------------------------------------- inscrição

    @Test
    void toOfferStudentSummarySemNenhumEnvio() {
        assertThat(mapper.toOfferStudentSummary(inscricao)).isEqualTo(new OfferStudentSummaryResponse(
                20L, resumo(1L, "aluno"), null,
                StudentOfferStatus.NAO_ENVIADO, "Não enviado", ENVIO,
                false, false, false, null, null, null, null));
    }

    @Test
    void toOfferStudentSummaryConcluidoPorRelatorio() {
        inscricao.setSupervisor(professor);
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(new WorkPlan()));
        comRelatorio(inscricao, relatorioConcluido(90, GradeOption.A));

        OfferStudentSummaryResponse resultado = mapper.toOfferStudentSummary(inscricao);

        assertThat(resultado.supervisor()).isEqualTo(resumo(2L, "professor"));
        assertThat(resultado.hasWorkPlan()).isTrue();
        assertThat(resultado.hasReport()).isTrue();
        assertThat(resultado.hasDocumentation()).isFalse();
        assertThat(resultado.completionSource()).isEqualTo("REPORT");
        assertThat(resultado.finalFrequency()).isEqualTo(90);
        assertThat(resultado.finalGrade()).isEqualTo(GradeOption.A);
        assertThat(resultado.finalGradeLabel()).isEqualTo("A — Excelente");
    }

    @Test
    void toOfferStudentSummaryConcluidoPorDocumentacao() {
        comDocumentacao(inscricao, documentacaoConcluida(75, GradeOption.C));

        OfferStudentSummaryResponse resultado = mapper.toOfferStudentSummary(inscricao);

        assertThat(resultado.hasDocumentation()).isTrue();
        assertThat(resultado.hasReport()).isFalse();
        assertThat(resultado.completionSource()).isEqualTo("DOCUMENTATION");
        assertThat(resultado.finalFrequency()).isEqualTo(75);
        assertThat(resultado.finalGrade()).isEqualTo(GradeOption.C);
    }

    @Test
    void relatorioConcluidoTemPrioridadeSobreDocumentacao() {
        comRelatorio(inscricao, relatorioConcluido(90, GradeOption.A));
        comDocumentacao(inscricao, documentacaoConcluida(75, GradeOption.C));

        OfferStudentSummaryResponse resultado = mapper.toOfferStudentSummary(inscricao);

        assertThat(resultado.completionSource()).isEqualTo("REPORT");
        assertThat(resultado.finalFrequency()).isEqualTo(90);
        assertThat(resultado.finalGrade()).isEqualTo(GradeOption.A);
    }

    @Test
    void enviosAindaNaoAvaliadosNaoContamComoConclusao() {
        comRelatorio(inscricao, new Report());
        comDocumentacao(inscricao, new Documentation());

        OfferStudentSummaryResponse resultado = mapper.toOfferStudentSummary(inscricao);

        assertThat(resultado.hasReport()).isTrue();
        assertThat(resultado.hasDocumentation()).isTrue();
        assertThat(resultado.completionSource()).isNull();
        assertThat(resultado.finalFrequency()).isNull();
        assertThat(resultado.finalGrade()).isNull();
        assertThat(resultado.finalGradeLabel()).isNull();
    }

    @Test
    void toOfferStudentDetailsReuneOfertaInscricaoEHistorico() {
        when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(inscricao))
                .thenReturn(List.of(log(1L, null, StudentOfferStatus.NAO_ENVIADO)));

        OfferStudentDetailsResponse resultado = mapper.toOfferStudentDetails(inscricao);

        assertThat(resultado.offer().id()).isEqualTo(10L);
        assertThat(resultado.enrollment().enrollmentId()).isEqualTo(20L);
        assertThat(resultado.statusLogs()).extracting(StatusLogResponse::id).containsExactly(1L);
    }

    @Test
    void toStudentOfferSummaryReuneOfertaEInscricao() {
        StudentOfferSummaryResponse resultado = mapper.toStudentOfferSummary(inscricao);

        assertThat(resultado.offer().id()).isEqualTo(10L);
        assertThat(resultado.enrollment().enrollmentId()).isEqualTo(20L);
    }

    @Test
    void toStudentEnrollmentDetailsSemEnviosDevolveCamposNulos() {
        StudentEnrollmentDetailsResponse resultado = mapper.toStudentEnrollmentDetails(inscricao);

        assertThat(resultado.workPlan()).isNull();
        assertThat(resultado.documentation()).isNull();
        assertThat(resultado.report()).isNull();
        assertThat(resultado.statusLogs()).isEmpty();
    }

    @Test
    void toStudentEnrollmentDetailsIncluiOsEnvios() {
        WorkPlan plano = new WorkPlan();
        plano.setId(31L);
        Documentation documentacao = new Documentation();
        documentacao.setId(32L);
        Report relatorio = new Report();
        relatorio.setId(33L);
        when(workPlanRepository.findByOfferStudent(inscricao)).thenReturn(Optional.of(plano));
        comDocumentacao(inscricao, documentacao);
        comRelatorio(inscricao, relatorio);

        StudentEnrollmentDetailsResponse resultado = mapper.toStudentEnrollmentDetails(inscricao);

        assertThat(resultado.workPlan().id()).isEqualTo(31L);
        assertThat(resultado.documentation().id()).isEqualTo(32L);
        assertThat(resultado.report().id()).isEqualTo(33L);
    }

    // ----------------------------------------------- resumo de encerramento

    @Test
    void resumoDeEncerramentoCalculaEstatisticas() {
        OfferStudent porRelatorio = inscricao(21L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        OfferStudent outroPorRelatorio = inscricao(22L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        OfferStudent porDocumentacao = inscricao(23L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        comRelatorio(porRelatorio, relatorioConcluido(100, GradeOption.A));
        comRelatorio(outroPorRelatorio, relatorioConcluido(80, GradeOption.B));
        comDocumentacao(porDocumentacao, documentacaoConcluida(90, GradeOption.A));

        ResponsibleCloseOfferSummaryResponse resultado = mapper.toResponsibleCloseSummary(
                oferta, List.of(porRelatorio, outroPorRelatorio, porDocumentacao), true);

        assertThat(resultado.offer().id()).isEqualTo(10L);
        assertThat(resultado.students()).hasSize(3);
        assertThat(resultado.averageFrequency()).isEqualByComparingTo("90.00");
        assertThat(resultado.reportCompletions()).isEqualTo(2);
        assertThat(resultado.documentationCompletions()).isEqualTo(1);
        assertThat(resultado.gradeDistribution()).isEqualTo(Map.of("A", 2L, "B", 1L));
    }

    @Test
    void mediaDeFrequenciaEhArredondadaParaDuasCasas() {
        OfferStudent a = inscricao(21L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        OfferStudent b = inscricao(22L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        OfferStudent c = inscricao(23L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        comRelatorio(a, relatorioConcluido(100, GradeOption.A));
        comRelatorio(b, relatorioConcluido(100, GradeOption.A));
        comRelatorio(c, relatorioConcluido(0, GradeOption.E));

        // 200 / 3 = 66,666...
        assertThat(mapper.toResponsibleCloseSummary(oferta, List.of(a, b, c), true).averageFrequency())
                .isEqualByComparingTo("66.67");
    }

    @Test
    void mediaIgnoraAlunosSemFrequenciaMasConsideraFrequenciaZero() {
        OfferStudent zero = inscricao(21L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        OfferStudent cinquenta = inscricao(22L, StudentOfferStatus.CONCLUIDO_RESPONSAVEL);
        comRelatorio(zero, relatorioConcluido(0, GradeOption.E));
        comRelatorio(cinquenta, relatorioConcluido(50, GradeOption.D));

        ResponsibleCloseOfferSummaryResponse resultado = mapper.toResponsibleCloseSummary(
                oferta, List.of(zero, cinquenta, inscricao), false);

        assertThat(resultado.averageFrequency()).isEqualByComparingTo("25.00");
        assertThat(resultado.gradeDistribution()).isEqualTo(Map.of("E", 1L, "D", 1L));
    }

    @Test
    void resumoDeEncerramentoSemAlunosNaoTemMedia() {
        ResponsibleCloseOfferSummaryResponse resultado =
                mapper.toResponsibleCloseSummary(oferta, List.of(), false);

        assertThat(resultado.students()).isEmpty();
        assertThat(resultado.averageFrequency()).isNull();
        assertThat(resultado.reportCompletions()).isZero();
        assertThat(resultado.documentationCompletions()).isZero();
        assertThat(resultado.gradeDistribution()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void resumoDeEncerramentoRepassaSePodeEncerrar(boolean canClose) {
        assertThat(mapper.toResponsibleCloseSummary(oferta, List.of(), canClose).canClose())
                .isEqualTo(canClose);
    }

    // -------------------------------------------------------------- histórico

    private StatusChangeLog log(Long id, StudentOfferStatus anterior, StudentOfferStatus novo) {
        StatusChangeLog log = new StatusChangeLog();
        log.setId(id);
        log.setPreviousStatus(anterior);
        log.setNewStatus(novo);
        log.setDescription("Descrição");
        log.setChangedAt(ENVIO);
        return log;
    }

    @Test
    void toStatusLogTraduzOsDoisStatus() {
        assertThat(mapper.toStatusLog(log(1L, StudentOfferStatus.NAO_ENVIADO, StudentOfferStatus.PLANO_ENVIADO)))
                .isEqualTo(new StatusLogResponse(1L,
                        StudentOfferStatus.NAO_ENVIADO, "Não enviado",
                        StudentOfferStatus.PLANO_ENVIADO, "Plano enviado",
                        "Descrição", ENVIO));
    }

    @Test
    void toStatusLogAceitaStatusAnteriorAusente() {
        StatusLogResponse resultado = mapper.toStatusLog(log(1L, null, StudentOfferStatus.NAO_ENVIADO));

        assertThat(resultado.previousStatus()).isNull();
        assertThat(resultado.previousStatusLabel()).isNull();
    }

    @Test
    void toStatusLogsMantemAOrdemDoRepositorio() {
        when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(inscricao)).thenReturn(List.of(
                log(2L, null, StudentOfferStatus.NAO_ENVIADO),
                log(1L, StudentOfferStatus.NAO_ENVIADO, StudentOfferStatus.PLANO_ENVIADO)));

        assertThat(mapper.toStatusLogs(inscricao)).extracting(StatusLogResponse::id).containsExactly(2L, 1L);
    }

    // ----------------------------------------------------------------- envios

    @Test
    void toWorkPlanDetailsCopiaTodosOsCampos() {
        WorkPlan plano = new WorkPlan();
        plano.setId(31L);
        plano.setDisciplineCode("1001");
        plano.setDisciplineName("Algoritmos");
        plano.setDisciplineCourse("Computação");
        plano.setFileName("plano.pdf");
        plano.setContentType("application/pdf");
        plano.setSubmittedAt(ENVIO);
        plano.setSupervisorParecer("Adequado");
        plano.setSupervisorApprovedAt(APROVACAO);
        plano.setSupervisorRejectedAt(REPROVACAO);

        assertThat(mapper.toWorkPlanDetails(plano)).isEqualTo(new WorkPlanDetailsResponse(
                31L, "1001", "Algoritmos", "Computação", "plano.pdf", "application/pdf",
                ENVIO, "Adequado", APROVACAO, REPROVACAO));
    }

    @Test
    void toReportDetailsCopiaTodosOsCampos() {
        Report relatorio = relatorioConcluido(85, GradeOption.A);
        relatorio.setId(33L);
        relatorio.setFrequency(95);
        relatorio.setFileName("relatorio.pdf");
        relatorio.setContentType("application/pdf");
        relatorio.setSubmittedAt(ENVIO);
        relatorio.setSupervisorParecer("Parecer S");
        relatorio.setSupervisorFrequencia(90);
        relatorio.setSupervisorNotaSugestao(GradeOption.B);
        relatorio.setSupervisorApprovedAt(ENVIO.plusDays(1));
        relatorio.setSupervisorRejectedAt(null);
        relatorio.setResponsavelParecer("Parecer R");

        assertThat(mapper.toReportDetails(relatorio)).isEqualTo(new ReportDetailsResponse(
                33L, 95, "relatorio.pdf", "application/pdf", ENVIO,
                "Parecer S", 90, GradeOption.B, "B — Bom", ENVIO.plusDays(1), null,
                "Parecer R", 85, GradeOption.A, "A — Excelente", APROVACAO));
    }

    @Test
    void toReportDetailsSemAvaliacaoNaoTemRotulosDeNota() {
        ReportDetailsResponse resultado = mapper.toReportDetails(new Report());

        assertThat(resultado.supervisorNotaSugestaoLabel()).isNull();
        assertThat(resultado.responsavelNotaLabel()).isNull();
    }

    @Test
    void toDocumentationDetailsCopiaTodosOsCampos() {
        Documentation documentacao = documentacaoConcluida(100, GradeOption.D);
        documentacao.setId(32L);
        documentacao.setInstitutionName("UFSCar");
        documentacao.setDisciplineName("Algoritmos");
        documentacao.setDisciplineCourse("Computação");
        documentacao.setWorkloadHours(60);
        documentacao.setFileName("doc.pdf");
        documentacao.setContentType("application/pdf");
        documentacao.setSubmittedAt(ENVIO);
        documentacao.setResponsavelParecer("Parecer R");

        assertThat(mapper.toDocumentationDetails(documentacao)).isEqualTo(new DocumentationDetailsResponse(
                32L, "UFSCar", "Algoritmos", "Computação", 60, "doc.pdf", "application/pdf", ENVIO,
                "Parecer R", 100, GradeOption.D, "D — Insuficiente", APROVACAO));
    }

    @Test
    void toDocumentationDetailsSemAvaliacaoNaoTemRotuloDeNota() {
        assertThat(mapper.toDocumentationDetails(new Documentation()).responsavelNotaLabel()).isNull();
    }
}
