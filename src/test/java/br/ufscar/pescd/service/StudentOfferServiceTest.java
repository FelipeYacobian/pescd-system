package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.DocumentationForm;
import br.ufscar.pescd.dto.ReportForm;
import br.ufscar.pescd.dto.StudentEnrollmentDetailsResponse;
import br.ufscar.pescd.dto.StudentOfferSummaryResponse;
import br.ufscar.pescd.dto.UserSummaryResponse;
import br.ufscar.pescd.dto.WorkPlanForm;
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
import br.ufscar.pescd.enums.UserRole;
import br.ufscar.pescd.repository.DocumentationRepository;
import br.ufscar.pescd.repository.OfferStudentRepository;
import br.ufscar.pescd.repository.ReportRepository;
import br.ufscar.pescd.repository.StatusChangeLogRepository;
import br.ufscar.pescd.repository.UserRepository;
import br.ufscar.pescd.repository.WorkPlanRepository;
import br.ufscar.pescd.storage.SeaweedFsStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * (#H) Testes de unidade do StudentOfferService (AL.01 a AL.04) e do reenvio do plano (Mud2).
 */
@ExtendWith(MockitoExtension.class)
class StudentOfferServiceTest {

    private static final long ENROLLMENT_ID = 7L;
    private static final long SUPERVISOR_ID = 3L;
    private static final String USERNAME = "aluno1";
    private static final byte[] PDF = "%PDF-1.4 conteudo".getBytes();

    @Mock private OfferStudentRepository offerStudentRepository;
    @Mock private UserRepository userRepository;
    @Mock private WorkPlanRepository workPlanRepository;
    @Mock private DocumentationRepository documentationRepository;
    @Mock private ReportRepository reportRepository;
    @Mock private StatusChangeLogRepository statusChangeLogRepository;
    @Mock private OfferApiMapper offerApiMapper;
    @Mock private SeaweedFsStorageService storageService;

    @InjectMocks private StudentOfferService service;

    private User student;
    private User supervisor;
    private Offer offer;
    private OfferStudent enrollment;

    @BeforeEach
    void setUp() {
        student = user(1L, USERNAME, UserRole.ALUNO);
        supervisor = user(SUPERVISOR_ID, "levada", UserRole.PROFESSOR);

        offer = new Offer();
        offer.setStatus(OfferStatus.EM_ANDAMENTO);

        enrollment = new OfferStudent();
        enrollment.setId(ENROLLMENT_ID);
        enrollment.setOffer(offer);
        enrollment.setStudent(student);
        enrollment.setStatus(StudentOfferStatus.NAO_ENVIADO);
    }

    private static User user(Long id, String username, UserRole role) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRole(role);
        return user;
    }

    private void givenEnrollment() {
        when(offerStudentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));
    }

    private static MockMultipartFile pdf() {
        return new MockMultipartFile("file", "plano.pdf", "application/pdf", PDF);
    }

    private static WorkPlanForm workPlanForm(MultipartFile file) {
        WorkPlanForm form = new WorkPlanForm();
        form.setDisciplineCode("DC-1001");
        form.setDisciplineName("Algoritmos");
        form.setDisciplineCourse("Ciência da Computação");
        form.setSupervisorId(SUPERVISOR_ID);
        form.setFile(file);
        return form;
    }

    @Nested
    class GetEnrollment {

        @Test
        void retornaInscricaoDoAlunoLogado() {
            givenEnrollment();

            assertThat(service.getEnrollment(ENROLLMENT_ID, USERNAME)).isSameAs(enrollment);
        }

        @Test
        void negaAcessoAInscricaoDeOutroAluno() {
            // Q-2: antes lançava IllegalArgumentException (HTTP 400); acesso a dado de outro aluno é 403.
            givenEnrollment();

            assertThatThrownBy(() -> service.getEnrollment(ENROLLMENT_ID, "outro.aluno"))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessage("Esta inscrição não pertence ao aluno logado.");
        }

        @Test
        void lancaErroQuandoInscricaoNaoExiste() {
            when(offerStudentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getEnrollment(ENROLLMENT_ID, USERNAME))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Inscrição não encontrada.");
        }
    }

    @Nested
    class Listagens {

        @Test
        void listaInscricoesDoAlunoParaApi() {
            when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(student));
            when(offerStudentRepository.findByStudent(student)).thenReturn(List.of(enrollment));
            StudentOfferSummaryResponse summary = mock(StudentOfferSummaryResponse.class);
            when(offerApiMapper.toStudentOfferSummary(enrollment)).thenReturn(summary);

            assertThat(service.listEnrollmentsForApi(USERNAME)).containsExactly(summary);
        }

        @Test
        void lancaErroQuandoAlunoNaoExiste() {
            when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findStudentEnrollments(USERNAME))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Aluno não encontrado.");
        }

        @Test
        void listaProfessoresParaEscolhaDoSupervisor() {
            when(userRepository.findByRole(UserRole.PROFESSOR)).thenReturn(List.of(supervisor));
            UserSummaryResponse summary = mock(UserSummaryResponse.class);
            when(offerApiMapper.toUserSummary(supervisor)).thenReturn(summary);

            assertThat(service.listProfessorsForApi()).containsExactly(summary);
        }

        @Test
        void detalhesDaInscricaoPelaApi() {
            givenEnrollment();
            StudentEnrollmentDetailsResponse details = mock(StudentEnrollmentDetailsResponse.class);
            when(offerApiMapper.toStudentEnrollmentDetails(enrollment)).thenReturn(details);

            assertThat(service.getEnrollmentDetailsForApi(ENROLLMENT_ID, USERNAME)).isSameAs(details);
        }

        @Test
        void enviosAusentesVoltamNulos() {
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            when(documentationRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());

            assertThat(service.getWorkPlan(enrollment)).isNull();
            assertThat(service.getDocumentation(enrollment)).isNull();
            assertThat(service.getReport(enrollment)).isNull();
        }

        @Test
        void historicoDeStatusVemDoRepositorio() {
            List<StatusChangeLog> logs = List.of(new StatusChangeLog());
            when(statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(enrollment)).thenReturn(logs);

            assertThat(service.getStatusLogs(enrollment)).isSameAs(logs);
        }
    }

    @Nested
    class SubmitWorkPlan {

        @Test
        void enviaPlanoArmazenandoPdfEDefinindoSupervisor() {
            givenEnrollment();
            when(userRepository.findById(SUPERVISOR_ID)).thenReturn(Optional.of(supervisor));
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            when(storageService.store(PDF, "plano.pdf", "application/pdf")).thenReturn("3,abc");

            service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(pdf()));

            ArgumentCaptor<WorkPlan> saved = ArgumentCaptor.forClass(WorkPlan.class);
            verify(workPlanRepository).save(saved.capture());
            assertThat(saved.getValue().getFileFid()).isEqualTo("3,abc");
            assertThat(saved.getValue().getDisciplineCode()).isEqualTo("DC-1001");
            assertThat(enrollment.getSupervisor()).isSameAs(supervisor);
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.PLANO_ENVIADO);
        }

        @Test
        void reenvioAposReprovacaoLimpaParecerAnteriorESubstituiArquivo() {
            enrollment.setStatus(StudentOfferStatus.PLANO_REPROVADO);
            givenEnrollment();
            WorkPlan rejected = new WorkPlan();
            rejected.setFileFid("1,old");
            rejected.setSupervisorParecer("Faltou o cronograma");
            rejected.setSupervisorRejectedAt(LocalDateTime.now());
            when(userRepository.findById(SUPERVISOR_ID)).thenReturn(Optional.of(supervisor));
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(rejected));
            when(storageService.store(any(), anyString(), anyString())).thenReturn("2,new");

            service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(pdf()));

            verify(storageService).delete("1,old");
            assertThat(rejected.getFileFid()).isEqualTo("2,new");
            assertThat(rejected.getSupervisorParecer()).isNull();
            assertThat(rejected.getSupervisorRejectedAt()).isNull();
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.PLANO_ENVIADO);

            ArgumentCaptor<StatusChangeLog> log = ArgumentCaptor.forClass(StatusChangeLog.class);
            verify(statusChangeLogRepository).save(log.capture());
            assertThat(log.getValue().getPreviousStatus()).isEqualTo(StudentOfferStatus.PLANO_REPROVADO);
            assertThat(log.getValue().getDescription()).contains("reenviado");
        }

        @Test
        void recusaQuandoPlanoJaFoiEnviado() {
            enrollment.setStatus(StudentOfferStatus.PLANO_ENVIADO);
            givenEnrollment();

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(pdf())))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Plano enviado");
            verify(workPlanRepository, never()).save(any());
        }

        @Test
        void recusaQuandoOfertaNaoEstaEmAndamento() {
            offer.setStatus(OfferStatus.CONCLUIDA);
            givenEnrollment();

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(pdf())))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Esta ação só é permitida em ofertas em andamento.");
        }

        @Test
        void recusaSupervisorQueNaoEProfessor() {
            givenEnrollment();
            when(userRepository.findById(SUPERVISOR_ID)).thenReturn(Optional.of(student));

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(pdf())))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Professor supervisor inválido.");
        }

        @Test
        void versaoApiRetornaDetalhesAtualizados() {
            givenEnrollment();
            when(userRepository.findById(SUPERVISOR_ID)).thenReturn(Optional.of(supervisor));
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            StudentEnrollmentDetailsResponse details = mock(StudentEnrollmentDetailsResponse.class);
            when(offerApiMapper.toStudentEnrollmentDetails(enrollment)).thenReturn(details);

            assertThat(service.submitWorkPlanForApi(ENROLLMENT_ID, USERNAME, workPlanForm(pdf()))).isSameAs(details);
        }
    }

    @Nested
    class ValidacaoDoPdf {

        private void givenValidSupervisor() {
            givenEnrollment();
            when(userRepository.findById(SUPERVISOR_ID)).thenReturn(Optional.of(supervisor));
        }

        @Test
        void arquivoAusenteEObrigatorio() {
            givenValidSupervisor();

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(null)))
                    .hasMessage("O arquivo é obrigatório.");
        }

        @Test
        void arquivoVazioEObrigatorio() {
            givenValidSupervisor();
            MockMultipartFile empty = new MockMultipartFile("file", "plano.pdf", "application/pdf", new byte[0]);

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(empty)))
                    .hasMessage("O arquivo é obrigatório.");
        }

        @Test
        void arquivoMaiorQue5MbERecusado() {
            givenValidSupervisor();
            MockMultipartFile big = new MockMultipartFile("file", "plano.pdf", "application/pdf",
                    new byte[5 * 1024 * 1024 + 1]);

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(big)))
                    .hasMessage("O arquivo deve ter no máximo 5 MB.");
        }

        @Test
        void arquivoQueNaoEPdfERecusado() {
            givenValidSupervisor();
            MockMultipartFile txt = new MockMultipartFile("file", "plano.txt", "text/plain", PDF);

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(txt)))
                    .hasMessage("O arquivo deve estar no formato PDF.");
        }

        @Test
        void aceitaPdfPelaExtensaoMesmoSemContentType() {
            givenValidSupervisor();
            when(workPlanRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            MockMultipartFile semTipo = new MockMultipartFile("file", "PLANO.PDF", null, PDF);

            service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(semTipo));

            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.PLANO_ENVIADO);
        }

        @Test
        void arquivoSemNomeESemTipoPdfERecusado() {
            givenValidSupervisor();
            MockMultipartFile semNome = new MockMultipartFile("file", null, "image/png", PDF);

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(semNome)))
                    .hasMessage("O arquivo deve estar no formato PDF.");
        }

        @Test
        void falhaDeLeituraViraErroDeNegocio() throws IOException {
            givenValidSupervisor();
            MultipartFile broken = mock(MultipartFile.class);
            when(broken.isEmpty()).thenReturn(false);
            when(broken.getSize()).thenReturn(10L);
            when(broken.getContentType()).thenReturn("application/pdf");
            when(broken.getBytes()).thenThrow(new IOException("disco"));

            assertThatThrownBy(() -> service.submitWorkPlan(ENROLLMENT_ID, USERNAME, workPlanForm(broken)))
                    .hasMessage("Não foi possível ler o arquivo enviado.");
        }
    }

    @Nested
    class SubmitDocumentation {

        private DocumentationForm form() {
            DocumentationForm form = new DocumentationForm();
            form.setInstitutionName("UFSCar");
            form.setDisciplineName("Cálculo");
            form.setDisciplineCourse("Engenharia");
            form.setWorkloadHours(60);
            form.setFile(pdf());
            return form;
        }

        @Test
        void enviaDocumentacao() {
            givenEnrollment();
            when(documentationRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            when(storageService.store(any(), anyString(), anyString())).thenReturn("4,doc");

            service.submitDocumentation(ENROLLMENT_ID, USERNAME, form());

            ArgumentCaptor<Documentation> saved = ArgumentCaptor.forClass(Documentation.class);
            verify(documentationRepository).save(saved.capture());
            assertThat(saved.getValue().getWorkloadHours()).isEqualTo(60);
            assertThat(saved.getValue().getFileFid()).isEqualTo("4,doc");
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.DOCUMENTACAO_ENVIADA);
        }

        @Test
        void recusaQuandoAlunoJaEnviouPlano() {
            enrollment.setStatus(StudentOfferStatus.PLANO_ENVIADO);
            givenEnrollment();

            assertThatThrownBy(() -> service.submitDocumentation(ENROLLMENT_ID, USERNAME, form()))
                    .isInstanceOf(IllegalArgumentException.class);
            verify(documentationRepository, never()).save(any());
        }

        @Test
        void versaoApiRetornaDetalhesAtualizados() {
            givenEnrollment();
            when(documentationRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            StudentEnrollmentDetailsResponse details = mock(StudentEnrollmentDetailsResponse.class);
            when(offerApiMapper.toStudentEnrollmentDetails(enrollment)).thenReturn(details);

            assertThat(service.submitDocumentationForApi(ENROLLMENT_ID, USERNAME, form())).isSameAs(details);
        }
    }

    @Nested
    class SubmitReport {

        private ReportForm form() {
            ReportForm form = new ReportForm();
            form.setFrequency(90);
            form.setFile(pdf());
            return form;
        }

        @Test
        void enviaRelatorioAposPlanoAprovado() {
            enrollment.setStatus(StudentOfferStatus.PLANO_APROVADO);
            givenEnrollment();
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());

            service.submitReport(ENROLLMENT_ID, USERNAME, form());

            ArgumentCaptor<Report> saved = ArgumentCaptor.forClass(Report.class);
            verify(reportRepository).save(saved.capture());
            assertThat(saved.getValue().getFrequency()).isEqualTo(90);
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.RELATORIO_ENVIADO);
        }

        @Test
        void recusaRelatorioAntesDaAprovacaoDoPlano() {
            enrollment.setStatus(StudentOfferStatus.PLANO_ENVIADO);
            givenEnrollment();

            assertThatThrownBy(() -> service.submitReport(ENROLLMENT_ID, USERNAME, form()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Plano enviado");
        }

        @Test
        void recusaRelatorioComPlanoReprovado() {
            enrollment.setStatus(StudentOfferStatus.PLANO_REPROVADO);
            givenEnrollment();

            assertThatThrownBy(() -> service.submitReport(ENROLLMENT_ID, USERNAME, form()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Plano reprovado");
        }

        @Test
        void reenviaRelatorioReprovadoSubstituindoArquivoELimpandoParecer() {
            enrollment.setStatus(StudentOfferStatus.RELATORIO_REPROVADO);
            givenEnrollment();
            Report rejected = new Report();
            rejected.setFileFid("1,old");
            rejected.setSupervisorParecer("Revisar as conclusões");
            rejected.setSupervisorRejectedAt(LocalDateTime.now().minusHours(1));
            rejected.setSupervisorFrequencia(80);
            rejected.setSupervisorNotaSugestao(GradeOption.C);
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.of(rejected));
            when(storageService.store(any(), anyString(), anyString())).thenReturn("2,new");

            service.submitReport(ENROLLMENT_ID, USERNAME, form());

            verify(storageService).delete("1,old");
            assertThat(rejected.getFileFid()).isEqualTo("2,new");
            assertThat(rejected.getSupervisorParecer()).isNull();
            assertThat(rejected.getSupervisorRejectedAt()).isNull();
            assertThat(rejected.getSupervisorFrequencia()).isNull();
            assertThat(rejected.getSupervisorNotaSugestao()).isNull();
            assertThat(rejected.getSupervisorApprovedAt()).isNull();
            assertThat(rejected.getSubmittedAt()).isNotNull();
            assertThat(enrollment.getStatus()).isEqualTo(StudentOfferStatus.RELATORIO_ENVIADO);

            ArgumentCaptor<StatusChangeLog> log = ArgumentCaptor.forClass(StatusChangeLog.class);
            verify(statusChangeLogRepository).save(log.capture());
            assertThat(log.getValue().getPreviousStatus()).isEqualTo(StudentOfferStatus.RELATORIO_REPROVADO);
            assertThat(log.getValue().getDescription()).contains("reenviado");
        }

        @Test
        void versaoApiRetornaDetalhesAtualizados() {
            enrollment.setStatus(StudentOfferStatus.PLANO_APROVADO);
            givenEnrollment();
            when(reportRepository.findByOfferStudent(enrollment)).thenReturn(Optional.empty());
            StudentEnrollmentDetailsResponse details = mock(StudentEnrollmentDetailsResponse.class);
            when(offerApiMapper.toStudentEnrollmentDetails(enrollment)).thenReturn(details);

            assertThat(service.submitReportForApi(ENROLLMENT_ID, USERNAME, form())).isSameAs(details);
        }
    }
}
