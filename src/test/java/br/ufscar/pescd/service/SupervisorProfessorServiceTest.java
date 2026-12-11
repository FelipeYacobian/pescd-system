package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.ApprovePlanFormDTO;
import br.ufscar.pescd.dto.ApproveReportFormDTO;
import br.ufscar.pescd.dto.OfferDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentSummaryResponse;
import br.ufscar.pescd.dto.ReportDetailsResponse;
import br.ufscar.pescd.dto.SupervisorDashboardDTO;
import br.ufscar.pescd.dto.WorkPlanDetailsResponse;
import br.ufscar.pescd.entity.Offer;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.StatusChangeLog;
import br.ufscar.pescd.entity.User;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.enums.GradeOption;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.ReportRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.WorkPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * (#H) Testes de unidade do SupervisorProfessorService (PS.01, PS.02, PS.03).
 */
@ExtendWith(MockitoExtension.class)
class SupervisorProfessorServiceTest {

    private static final long OFFER_ID = 10L;
    private static final long STUDENT_ID = 20L;

    @Mock private OfferStudentRepository offerStudentRepository;
    @Mock private WorkPlanRepository workPlanRepository;
    @Mock private ReportRepository reportRepository;
    @Mock private StatusChangeLogRepository statusChangeLogRepository;
    @Mock private OfferApiMapper offerApiMapper;

    @InjectMocks private SupervisorProfessorService service;

    private User supervisor;
    private User otherProfessor;
    private OfferStudent enrollment;

    @BeforeEach
    void setUp() {
        supervisor = professor(1L, "levada");
        otherProfessor = professor(2L, "outro");

        Offer offer = new Offer();
        offer.setId(OFFER_ID);
        offer.setSemester("2026/2");

        enrollment = new OfferStudent();
        enrollment.setId(99L);
        enrollment.setOffer(offer);
        enrollment.setSupervisor(supervisor);
    }

    private static User professor(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRole(UserRole.PROFESSOR);
        return user;
    }

    private void givenEnrollmentWithStatus(StudentOfferStatus status) {
        enrollment.setStatus(status);
        when(offerStudentRepository.findByOffer_IdAndStudent_Id(OFFER_ID, STUDENT_ID))
                .thenReturn(Optional.of(enrollment));
    }

    @Nested
    class GetEnrollmentForSupervisor {

        @Test
        void retornaInscricaoQuandoProfessorESupervisor() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);

            assertThat(service.getEnrollmentForSupervisor(OFFER_ID, STUDENT_ID, supervisor))
                    .isSameAs(enrollment);
        }

        @Test
        void lancaErroQuandoInscricaoNaoExiste() {
            when(offerStudentRepository.findByOffer_IdAndStudent_Id(OFFER_ID, STUDENT_ID))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getEnrollmentForSupervisor(OFFER_ID, STUDENT_ID, supervisor))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Inscrição não encontrada.");
        }

        @Test
        void negaAcessoQuandoProfessorNaoEOSupervisor() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);

            assertThatThrownBy(() -> service.getEnrollmentForSupervisor(OFFER_ID, STUDENT_ID, otherProfessor))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Nested
    class Dashboard {

        @Test
        void agrupaPorOfertaEOrdenaPorSemestreDecrescente() {
            Offer antiga = new Offer();
            antiga.setSemester("2025/1");
            Offer recente = new Offer();
            recente.setSemester("2026/2");
            OfferStudent a = new OfferStudent();
            a.setOffer(antiga);
            OfferStudent b = new OfferStudent();
            b.setOffer(recente);
            OfferStudent c = new OfferStudent();
            c.setOffer(recente);
            when(offerStudentRepository.findBySupervisor(supervisor)).thenReturn(List.of(a, b, c));

            List<SupervisorDashboardDTO> dashboard = service.getDashboard(supervisor);

            assertThat(dashboard).hasSize(2);
            assertThat(dashboard.get(0).getOffer()).isSameAs(recente);
            assertThat(dashboard.get(0).getSupervisedStudents()).containsExactlyInAnyOrder(b, c);
            assertThat(dashboard.get(1).getOffer()).isSameAs(antiga);
        }

        @Test
        void dashboardVazioQuandoNaoSupervisionaNinguem() {
            when(offerStudentRepository.findBySupervisor(supervisor)).thenReturn(List.of());

            assertThat(service.getDashboard(supervisor)).isEmpty();
            assertThat(service.getDashboardForApi(supervisor)).isEmpty();
        }

        @Test
        void dashboardDaApiConverteCadaOferta() {
            when(offerStudentRepository.findBySupervisor(supervisor)).thenReturn(List.of(enrollment));
            OfferDetailsResponse response = mock(OfferDetailsResponse.class);
            when(offerApiMapper.toOfferDetails(enrollment.getOffer(), List.of(enrollment))).thenReturn(response);

            assertThat(service.getDashboardForApi(supervisor)).containsExactly(response);
        }
    }

    @Nested
    class ApprovePlan {

        @Test
        void aprovaPlanoEnviadoRegistrandoParecerELog() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);
            WorkPlan plan = new WorkPlan();
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(plan));

            service.approvePlan(OFFER_ID, STUDENT_ID, supervisor, "Plano adequado");

            assertThat(plan.getSupervisorParecer()).isEqualTo("Plano adequado");
            assertThat(plan.getSupervisorApprovedAt()).isNotNull();
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.PLANO_APROVADO);
            verify(workPlanRepository).save(plan);
            verify(offerStudentRepository).save(enrollment);

            ArgumentCaptor<StatusChangeLog> log = ArgumentCaptor.forClass(StatusChangeLog.class);
            verify(statusChangeLogRepository).save(log.capture());
            assertThat(log.getValue().getPreviousStatus()).isEqualTo(StudentOfferStatus.PLANO_ENVIADO);
            assertThat(log.getValue().getNewStatus()).isEqualTo(StudentOfferStatus.PLANO_APROVADO);
        }

        @Test
        void recusaAprovarQuandoStatusNaoEPlanoEnviado() {
            givenEnrollmentWithStatus(StudentOfferStatus.NAO_ENVIADO);

            assertThatThrownBy(() -> service.approvePlan(OFFER_ID, STUDENT_ID, supervisor, "ok"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Não enviado");
            verify(workPlanRepository, never()).save(any());
            verify(statusChangeLogRepository, never()).save(any());
        }

        @Test
        void lancaErroQuandoPlanoNaoEncontrado() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.approvePlan(OFFER_ID, STUDENT_ID, supervisor, "ok"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Plano de trabalho não encontrado.");
        }

        @Test
        void versaoApiRetornaResumoAtualizado() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(new WorkPlan()));
            OfferStudentSummaryResponse summary = mock(OfferStudentSummaryResponse.class);
            when(offerApiMapper.toOfferStudentSummary(enrollment)).thenReturn(summary);
            ApprovePlanFormDTO form = new ApprovePlanFormDTO();
            form.setParecer("ok");

            assertThat(service.approvePlanForApi(OFFER_ID, STUDENT_ID, supervisor, form)).isSameAs(summary);
        }
    }

    @Nested
    class RejectPlan {

        @Test
        void reprovaPlanoEnviadoGuardandoParecerEReabrindoEnvio() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);
            WorkPlan plan = new WorkPlan();
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(plan));

            service.rejectPlan(OFFER_ID, STUDENT_ID, supervisor, "Faltou o cronograma");

            assertThat(plan.getSupervisorParecer()).isEqualTo("Faltou o cronograma");
            assertThat(plan.getSupervisorRejectedAt()).isNotNull();
            assertThat(plan.getSupervisorApprovedAt()).isNull();
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.PLANO_REPROVADO);
            verify(workPlanRepository).save(plan);

            ArgumentCaptor<StatusChangeLog> log = ArgumentCaptor.forClass(StatusChangeLog.class);
            verify(statusChangeLogRepository).save(log.capture());
            assertThat(log.getValue().getPreviousStatus()).isEqualTo(StudentOfferStatus.PLANO_ENVIADO);
            assertThat(log.getValue().getNewStatus()).isEqualTo(StudentOfferStatus.PLANO_REPROVADO);
            assertThat(log.getValue().getDescription()).contains("Faltou o cronograma");
        }

        @Test
        void exigeParecerParaReprovar() {
            assertThatThrownBy(() -> service.rejectPlan(OFFER_ID, STUDENT_ID, supervisor, "  "))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("O parecer é obrigatório para reprovar o plano.");
            assertThatThrownBy(() -> service.rejectPlan(OFFER_ID, STUDENT_ID, supervisor, null))
                    .isInstanceOf(IllegalArgumentException.class);
            verify(offerStudentRepository, never()).save(any());
        }

        @Test
        void recusaReprovarQuandoPlanoJaFoiAprovado() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_APROVADO);

            assertThatThrownBy(() -> service.rejectPlan(OFFER_ID, STUDENT_ID, supervisor, "motivo"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Plano aprovado");
            verify(workPlanRepository, never()).save(any());
        }

        @Test
        void outroProfessorNaoPodeReprovar() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);

            assertThatThrownBy(() -> service.rejectPlan(OFFER_ID, STUDENT_ID, otherProfessor, "motivo"))
                    .isInstanceOf(AccessDeniedException.class);
        }

        @Test
        void parecerLongoEAbreviadoNoLogDeStatus() {
            String parecer = "x".repeat(400);

            String description = SupervisorProfessorService.rejectionLogDescription(parecer);

            assertThat(description).hasSize(255).endsWith("...");
            assertThat(SupervisorProfessorService.rejectionLogDescription("curto")).endsWith("Parecer: curto");
        }

        @Test
        void versaoApiRetornaResumoAtualizado() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(new WorkPlan()));
            OfferStudentSummaryResponse summary = mock(OfferStudentSummaryResponse.class);
            when(offerApiMapper.toOfferStudentSummary(enrollment)).thenReturn(summary);
            ApprovePlanFormDTO form = new ApprovePlanFormDTO();
            form.setParecer("Refazer objetivos");

            assertThat(service.rejectPlanForApi(OFFER_ID, STUDENT_ID, supervisor, form)).isSameAs(summary);
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.PLANO_REPROVADO);
        }
    }

    @Nested
    class ApproveReport {

        private ApproveReportFormDTO form() {
            ApproveReportFormDTO form = new ApproveReportFormDTO();
            form.setParecer("Bom relatório");
            form.setFrequencia(95);
            form.setNotaSugestao(GradeOption.A);
            return form;
        }

        @Test
        void aprovaRelatorioEnviadoCopiandoDadosDoFormulario() {
            givenEnrollmentWithStatus(StudentOfferStatus.RELATORIO_ENVIADO);
            Report report = new Report();
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(report));

            service.approveReport(OFFER_ID, STUDENT_ID, supervisor, form());

            assertThat(report.getSupervisorParecer()).isEqualTo("Bom relatório");
            assertThat(report.getSupervisorFrequencia()).isEqualTo(95);
            assertThat(report.getSupervisorNotaSugestao()).isEqualTo(GradeOption.A);
            assertThat(report.getSupervisorApprovedAt()).isNotNull();
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR);
            verify(reportRepository).save(report);
        }

        @Test
        void recusaAprovarQuandoStatusNaoERelatorioEnviado() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_APROVADO);

            assertThatThrownBy(() -> service.approveReport(OFFER_ID, STUDENT_ID, supervisor, form()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Plano aprovado");
            verify(reportRepository, never()).save(any());
        }

        @Test
        void lancaErroQuandoRelatorioNaoEncontrado() {
            givenEnrollmentWithStatus(StudentOfferStatus.RELATORIO_ENVIADO);
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.approveReport(OFFER_ID, STUDENT_ID, supervisor, form()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Relatório não encontrado.");
        }

        @Test
        void versaoApiRetornaResumoAtualizado() {
            givenEnrollmentWithStatus(StudentOfferStatus.RELATORIO_ENVIADO);
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(new Report()));
            OfferStudentSummaryResponse summary = mock(OfferStudentSummaryResponse.class);
            when(offerApiMapper.toOfferStudentSummary(enrollment)).thenReturn(summary);

            assertThat(service.approveReportForApi(OFFER_ID, STUDENT_ID, supervisor, form())).isSameAs(summary);
        }

        @Test
        void reprovaRelatorioSalvandoParecerTimestampEHistorico() {
            givenEnrollmentWithStatus(StudentOfferStatus.RELATORIO_ENVIADO);
            Report report = new Report();
            report.setSupervisorFrequencia(85);
            report.setSupervisorNotaSugestao(GradeOption.B);
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(report));

            service.rejectReport(OFFER_ID, STUDENT_ID, supervisor, "Revisar as conclusões");

            assertThat(report.getSupervisorParecer()).isEqualTo("Revisar as conclusões");
            assertThat(report.getSupervisorRejectedAt()).isNotNull();
            assertThat(report.getSupervisorApprovedAt()).isNull();
            assertThat(report.getSupervisorFrequencia()).isNull();
            assertThat(report.getSupervisorNotaSugestao()).isNull();
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.RELATORIO_REPROVADO);
            verify(reportRepository).save(report);

            ArgumentCaptor<StatusChangeLog> log = ArgumentCaptor.forClass(StatusChangeLog.class);
            verify(statusChangeLogRepository).save(log.capture());
            assertThat(log.getValue().getPreviousStatus()).isEqualTo(StudentOfferStatus.RELATORIO_ENVIADO);
            assertThat(log.getValue().getNewStatus()).isEqualTo(StudentOfferStatus.RELATORIO_REPROVADO);
            assertThat(log.getValue().getDescription()).contains("Revisar as conclusões");
        }

        @Test
        void exigeParecerParaReprovarRelatorio() {
            assertThatThrownBy(() -> service.rejectReport(OFFER_ID, STUDENT_ID, supervisor, " "))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("O parecer é obrigatório para reprovar o relatório.");
            verify(reportRepository, never()).save(any());
        }

        @Test
        void impedeReprovarRelatorioComStatusDiferenteDeEnviado() {
            givenEnrollmentWithStatus(StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR);

            assertThatThrownBy(() -> service.rejectReport(OFFER_ID, STUDENT_ID, supervisor, "motivo"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Relatório aprovado pelo supervisor");
            verify(reportRepository, never()).save(any());
        }

        @Test
        void versaoApiReprovaRelatorioERetornaResumo() {
            givenEnrollmentWithStatus(StudentOfferStatus.RELATORIO_ENVIADO);
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(new Report()));
            OfferStudentSummaryResponse summary = mock(OfferStudentSummaryResponse.class);
            when(offerApiMapper.toOfferStudentSummary(enrollment)).thenReturn(summary);

            assertThat(service.rejectReportForApi(OFFER_ID, STUDENT_ID, supervisor, "Corrigir análise"))
                    .isSameAs(summary);
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.RELATORIO_REPROVADO);
        }
    }

    @Nested
    class Consultas {

        @Test
        void detalhesDaInscricaoPelaApi() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);
            OfferStudentDetailsResponse details = mock(OfferStudentDetailsResponse.class);
            when(offerApiMapper.toOfferStudentDetails(enrollment)).thenReturn(details);

            assertThat(service.getEnrollmentDetailsForApi(OFFER_ID, STUDENT_ID, supervisor)).isSameAs(details);
        }

        @Test
        void detalhesDoPlanoPelaApi() {
            givenEnrollmentWithStatus(StudentOfferStatus.PLANO_ENVIADO);
            WorkPlan plan = new WorkPlan();
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(plan));
            WorkPlanDetailsResponse details = mock(WorkPlanDetailsResponse.class);
            when(offerApiMapper.toWorkPlanDetails(plan)).thenReturn(details);

            assertThat(service.getWorkPlanDetailsForApi(OFFER_ID, STUDENT_ID, supervisor)).isSameAs(details);
        }

        @Test
        void detalhesDoRelatorioPelaApi() {
            givenEnrollmentWithStatus(StudentOfferStatus.RELATORIO_ENVIADO);
            Report report = new Report();
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(report));
            ReportDetailsResponse details = mock(ReportDetailsResponse.class);
            when(offerApiMapper.toReportDetails(report)).thenReturn(details);

            assertThat(service.getReportDetailsForApi(OFFER_ID, STUDENT_ID, supervisor)).isSameAs(details);
        }

        @Test
        void historicoDeStatusVemDoRepositorio() {
            List<StatusChangeLog> logs = List.of(new StatusChangeLog());
            when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(enrollment)).thenReturn(logs);

            assertThat(service.getStatusLogs(enrollment)).isSameAs(logs);
        }
    }
}
