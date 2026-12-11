package br.ufscar.pescd.controller;

import br.ufscar.pescd.dto.DocumentationForm;
import br.ufscar.pescd.dto.ReportForm;
import br.ufscar.pescd.dto.StudentEnrollmentDetailsResponse;
import br.ufscar.pescd.dto.StudentOfferSummaryResponse;
import br.ufscar.pescd.dto.UserSummaryResponse;
import br.ufscar.pescd.dto.WorkPlanForm;
import br.ufscar.pescd.entity.Documentation;
import br.ufscar.pescd.entity.OfferStudent;
import br.ufscar.pescd.entity.Report;
import br.ufscar.pescd.entity.WorkPlan;
import br.ufscar.pescd.service.StudentOfferService;
import br.ufscar.pescd.storage.SeaweedFsStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentOfferApiControllerTest {

    private static final Long ID = 20L;
    private static final String USERNAME = "ana";
    private static final String FID = "3,01637037d6";
    private static final byte[] PDF = {'%', 'P', 'D', 'F'};

    @Mock
    private StudentOfferService studentOfferService;

    @Mock
    private SeaweedFsStorageService storageService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private StudentOfferApiController controller;

    private final StudentEnrollmentDetailsResponse detalhes =
            new StudentEnrollmentDetailsResponse(null, null, null, null, null, List.of());

    @BeforeEach
    void setUp() {
        // lenient: listProfessors() não usa o usuário autenticado.
        lenient().when(authentication.getName()).thenReturn(USERNAME);
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {

        @Test
        void listEnrollmentsDevolveAsInscricoesDoAluno() {
            List<StudentOfferSummaryResponse> inscricoes = List.of(new StudentOfferSummaryResponse(null, null));
            when(studentOfferService.listEnrollmentsForApi(USERNAME)).thenReturn(inscricoes);

            assertThat(controller.listEnrollments(authentication)).isEqualTo(inscricoes);
        }

        @Test
        void enrollmentDetailsDevolveAInscricaoDoAluno() {
            when(studentOfferService.getEnrollmentDetailsForApi(ID, USERNAME)).thenReturn(detalhes);

            assertThat(controller.enrollmentDetails(ID, authentication)).isSameAs(detalhes);
        }

        @Test
        void enrollmentDetailsPropagaInscricaoDeOutroAluno() {
            when(studentOfferService.getEnrollmentDetailsForApi(ID, USERNAME))
                    .thenThrow(new IllegalArgumentException("Esta inscrição não pertence ao aluno logado."));

            assertThatThrownBy(() -> controller.enrollmentDetails(ID, authentication))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void listProfessorsDevolveOsProfessores() {
            List<UserSummaryResponse> professores =
                    List.of(new UserSummaryResponse(1L, "Prof", "prof@ufscar.br", "prof"));
            when(studentOfferService.listProfessorsForApi()).thenReturn(professores);

            assertThat(controller.listProfessors()).isEqualTo(professores);
        }
    }

    @Nested
    @DisplayName("envios")
    class Envios {

        private final IllegalArgumentException recusa = new IllegalArgumentException("Ação indisponível.");

        @Test
        void submitWorkPlanEnviaOPlanoDoAluno() {
            WorkPlanForm form = new WorkPlanForm();
            when(studentOfferService.submitWorkPlanForApi(ID, USERNAME, form)).thenReturn(detalhes);

            assertThat(controller.submitWorkPlan(ID, form, authentication)).isSameAs(detalhes);
        }

        @Test
        void submitWorkPlanPropagaRecusa() {
            WorkPlanForm form = new WorkPlanForm();
            when(studentOfferService.submitWorkPlanForApi(ID, USERNAME, form)).thenThrow(recusa);

            assertThatThrownBy(() -> controller.submitWorkPlan(ID, form, authentication)).isSameAs(recusa);
        }

        @Test
        void submitDocumentationEnviaADocumentacaoDoAluno() {
            DocumentationForm form = new DocumentationForm();
            when(studentOfferService.submitDocumentationForApi(ID, USERNAME, form)).thenReturn(detalhes);

            assertThat(controller.submitDocumentation(ID, form, authentication)).isSameAs(detalhes);
        }

        @Test
        void submitDocumentationPropagaRecusa() {
            DocumentationForm form = new DocumentationForm();
            when(studentOfferService.submitDocumentationForApi(ID, USERNAME, form)).thenThrow(recusa);

            assertThatThrownBy(() -> controller.submitDocumentation(ID, form, authentication)).isSameAs(recusa);
        }

        @Test
        void submitReportEnviaORelatorioDoAluno() {
            ReportForm form = new ReportForm();
            when(studentOfferService.submitReportForApi(ID, USERNAME, form)).thenReturn(detalhes);

            assertThat(controller.submitReport(ID, form, authentication)).isSameAs(detalhes);
        }

        @Test
        void submitReportPropagaRecusa() {
            ReportForm form = new ReportForm();
            when(studentOfferService.submitReportForApi(ID, USERNAME, form)).thenThrow(recusa);

            assertThatThrownBy(() -> controller.submitReport(ID, form, authentication)).isSameAs(recusa);
        }
    }

    @Nested
    @DisplayName("downloads")
    class Downloads {

        private final OfferStudent inscricao = new OfferStudent();

        private void comInscricao() {
            when(studentOfferService.getEnrollment(ID, USERNAME)).thenReturn(inscricao);
        }

        private WorkPlan plano(String fileName) {
            WorkPlan plano = new WorkPlan();
            plano.setFileName(fileName);
            plano.setFileFid(FID);
            return plano;
        }

        private void assertPdf(ResponseEntity<byte[]> resposta, String fileName) {
            assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(resposta.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
            assertThat(resposta.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                    .isEqualTo("inline; filename=\"" + fileName + "\"; filename*=UTF-8''" + fileName);
            assertThat(resposta.getBody()).isEqualTo(PDF);
        }

        private void assertNaoEncontrado(ResponseEntity<byte[]> resposta) {
            assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            verifyNoInteractions(storageService);
        }

        @Test
        void downloadWorkPlanDevolveOPdf() {
            comInscricao();
            when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano("plano.pdf"));
            when(storageService.read(FID)).thenReturn(PDF);

            assertPdf(controller.downloadWorkPlan(ID, authentication), "plano.pdf");
        }

        @Test
        void arquivoSemNomeRecebeNomePadrao() {
            comInscricao();
            when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano(null));
            when(storageService.read(FID)).thenReturn(PDF);

            assertPdf(controller.downloadWorkPlan(ID, authentication), "arquivo.pdf");
        }

        @Test
        void downloadWorkPlanDevolve404SemPlano() {
            comInscricao();

            assertNaoEncontrado(controller.downloadWorkPlan(ID, authentication));
        }

        @Test
        void downloadWorkPlanPropagaFalhaDoArmazenamento() {
            comInscricao();
            when(studentOfferService.getWorkPlan(inscricao)).thenReturn(plano("plano.pdf"));
            when(storageService.read(FID)).thenThrow(new IllegalStateException("SeaweedFS fora do ar"));

            assertThatThrownBy(() -> controller.downloadWorkPlan(ID, authentication))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        void downloadDocumentationDevolveOPdf() {
            Documentation documentacao = new Documentation();
            documentacao.setFileName("doc.pdf");
            documentacao.setFileFid(FID);
            comInscricao();
            when(studentOfferService.getDocumentation(inscricao)).thenReturn(documentacao);
            when(storageService.read(FID)).thenReturn(PDF);

            assertPdf(controller.downloadDocumentation(ID, authentication), "doc.pdf");
        }

        @Test
        void downloadDocumentationDevolve404SemDocumentacao() {
            comInscricao();

            assertNaoEncontrado(controller.downloadDocumentation(ID, authentication));
        }

        @Test
        void downloadReportDevolveOPdf() {
            Report relatorio = new Report();
            relatorio.setFileName("relatorio.pdf");
            relatorio.setFileFid(FID);
            comInscricao();
            when(studentOfferService.getReport(inscricao)).thenReturn(relatorio);
            when(storageService.read(FID)).thenReturn(PDF);

            assertPdf(controller.downloadReport(ID, authentication), "relatorio.pdf");
        }

        @Test
        void downloadReportDevolve404SemRelatorio() {
            comInscricao();

            assertNaoEncontrado(controller.downloadReport(ID, authentication));
        }

        @Test
        void naoBaixaArquivoDeInscricaoDeOutroAluno() {
            when(studentOfferService.getEnrollment(ID, USERNAME))
                    .thenThrow(new IllegalArgumentException("Esta inscrição não pertence ao aluno logado."));

            assertThatThrownBy(() -> controller.downloadWorkPlan(ID, authentication))
                    .isInstanceOf(IllegalArgumentException.class);
            verifyNoInteractions(storageService);
        }
    }
}
