package br.ufscar.pescd.service;

import br.ufscar.pescd.dto.ApprovePlanFormDTO;
import br.ufscar.pescd.dto.ApproveReportFormDTO;
import br.ufscar.pescd.dto.OfferDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentDetailsResponse;
import br.ufscar.pescd.dto.OfferStudentSummaryResponse;
import br.ufscar.pescd.dto.ReportDetailsResponse;
import br.ufscar.pescd.dto.SupervisorDashboardDTO;
import br.ufscar.pescd.dto.WorkPlanDetailsResponse;
import br.ufscar.pescd.entity.*;
import br.ufscar.pescd.enums.StudentOfferStatus;
import br.ufscar.pescd.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SupervisorProfessorService {

    private static final int LOG_DESCRIPTION_MAX = 255;
    private static final String PLAN_REJECTION_LOG_PREFIX = "Plano de trabalho reprovado pelo supervisor. Parecer: ";
    private static final String REPORT_REJECTION_LOG_PREFIX = "Relatório reprovado pelo supervisor. Parecer: ";

    private final OfferStudentRepository offerStudentRepository;
    private final WorkPlanRepository workPlanRepository;
    private final ReportRepository reportRepository;
    private final StatusChangeLogRepository statusChangeLogRepository;
    private final OfferApiMapper offerApiMapper;

    public SupervisorProfessorService(
            OfferStudentRepository offerStudentRepository,
            WorkPlanRepository workPlanRepository,
            ReportRepository reportRepository,
            StatusChangeLogRepository statusChangeLogRepository,
            OfferApiMapper offerApiMapper
    ) {
        this.offerStudentRepository = offerStudentRepository;
        this.workPlanRepository = workPlanRepository;
        this.reportRepository = reportRepository;
        this.statusChangeLogRepository = statusChangeLogRepository;
        this.offerApiMapper = offerApiMapper;
    }

    // (O-2 / Sonar java:S6809) Os métodos públicos @Transactional não chamam uns aos outros
    // via "this": essas chamadas não passam pelo proxy do Spring, então as anotações do método
    // chamado (ex.: readOnly) eram ignoradas. Cada operação pública delega para um método
    // privado (find*/build*/do*), e só os públicos definem a transação.

    // -------------------------------------------------------------------------
    // PS.01 — Dashboard
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<SupervisorDashboardDTO> getDashboard(User professor) {
        return buildDashboard(professor);
    }

    @Transactional(readOnly = true)
    public List<OfferDetailsResponse> getDashboardForApi(User professor) {
        return buildDashboard(professor).stream()
                .map(item -> offerApiMapper.toOfferDetails(item.getOffer(), item.getSupervisedStudents()))
                .toList();
    }

    @Transactional(readOnly = true)
    public OfferStudentDetailsResponse getEnrollmentDetailsForApi(Long offerId, Long studentId, User professor) {
        return offerApiMapper.toOfferStudentDetails(findEnrollmentForSupervisor(offerId, studentId, professor));
    }

    // -------------------------------------------------------------------------
    // PS.02 — Aprovar Plano de Trabalho
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public OfferStudent getEnrollmentForSupervisor(Long offerId, Long studentId, User professor) {
        return findEnrollmentForSupervisor(offerId, studentId, professor);
    }

    @Transactional(readOnly = true)
    public WorkPlan getWorkPlan(OfferStudent offerStudent) {
        return findWorkPlan(offerStudent);
    }

    @Transactional(readOnly = true)
    public WorkPlanDetailsResponse getWorkPlanDetailsForApi(Long offerId, Long studentId, User professor) {
        OfferStudent os = findEnrollmentForSupervisor(offerId, studentId, professor);
        return offerApiMapper.toWorkPlanDetails(findWorkPlan(os));
    }

    @Transactional
    public void approvePlan(Long offerId, Long studentId, User professor, String parecer) {
        doApprovePlan(findEnrollmentForSupervisor(offerId, studentId, professor), parecer);
    }

    @Transactional
    public OfferStudentSummaryResponse approvePlanForApi(
            Long offerId,
            Long studentId,
            User professor,
            ApprovePlanFormDTO form
    ) {
        OfferStudent os = findEnrollmentForSupervisor(offerId, studentId, professor);
        doApprovePlan(os, form.getParecer());
        return offerApiMapper.toOfferStudentSummary(os);
    }

    // -------------------------------------------------------------------------
    // PS.04 (Mud2) — Reprovar Plano de Trabalho
    // -------------------------------------------------------------------------

    /**
     * O supervisor reprova o plano enviado. O aluno recebe o parecer e o sistema
     * reabre o envio do plano (status PLANO_REPROVADO -> aluno pode reenviar).
     */
    @Transactional
    public void rejectPlan(Long offerId, Long studentId, User professor, String parecer) {
        requireParecer(parecer);
        doRejectPlan(findEnrollmentForSupervisor(offerId, studentId, professor), parecer);
    }

    @Transactional
    public OfferStudentSummaryResponse rejectPlanForApi(
            Long offerId,
            Long studentId,
            User professor,
            ApprovePlanFormDTO form
    ) {
        requireParecer(form.getParecer());
        OfferStudent os = findEnrollmentForSupervisor(offerId, studentId, professor);
        doRejectPlan(os, form.getParecer());
        return offerApiMapper.toOfferStudentSummary(os);
    }

    /** A coluna description do log tem 255 caracteres; pareceres longos são abreviados ali (o texto completo fica no plano). */
    static String rejectionLogDescription(String parecer) {
        String description = PLAN_REJECTION_LOG_PREFIX + parecer;
        return description.length() <= LOG_DESCRIPTION_MAX
                ? description
                : description.substring(0, LOG_DESCRIPTION_MAX - 3) + "...";
    }

    // -------------------------------------------------------------------------
    // PS.03 — Aprovar Relatório
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Report getReport(OfferStudent offerStudent) {
        return findReport(offerStudent);
    }

    @Transactional(readOnly = true)
    public List<StatusChangeLog> getStatusLogs(OfferStudent offerStudent) {
        return statusChangeLogRepository.findByOfferStudentOrderByChangedAtAsc(offerStudent);
    }

    @Transactional(readOnly = true)
    public ReportDetailsResponse getReportDetailsForApi(Long offerId, Long studentId, User professor) {
        OfferStudent os = findEnrollmentForSupervisor(offerId, studentId, professor);
        return offerApiMapper.toReportDetails(findReport(os));
    }

    @Transactional
    public void approveReport(Long offerId, Long studentId, User professor, ApproveReportFormDTO form) {
        doApproveReport(findEnrollmentForSupervisor(offerId, studentId, professor), form);
    }

    @Transactional
    public OfferStudentSummaryResponse approveReportForApi(
            Long offerId,
            Long studentId,
            User professor,
            ApproveReportFormDTO form
    ) {
        OfferStudent os = findEnrollmentForSupervisor(offerId, studentId, professor);
        doApproveReport(os, form);
        return offerApiMapper.toOfferStudentSummary(os);
    }

    @Transactional
    public void rejectReport(Long offerId, Long studentId, User professor, String parecer) {
        requireReportParecer(parecer);
        doRejectReport(findEnrollmentForSupervisor(offerId, studentId, professor), parecer);
    }

    @Transactional
    public OfferStudentSummaryResponse rejectReportForApi(
            Long offerId,
            Long studentId,
            User professor,
            String parecer
    ) {
        requireReportParecer(parecer);
        OfferStudent os = findEnrollmentForSupervisor(offerId, studentId, professor);
        doRejectReport(os, parecer);
        return offerApiMapper.toOfferStudentSummary(os);
    }

    static String reportRejectionLogDescription(String parecer) {
        String description = REPORT_REJECTION_LOG_PREFIX + parecer;
        return description.length() <= LOG_DESCRIPTION_MAX
                ? description
                : description.substring(0, LOG_DESCRIPTION_MAX - 3) + "...";
    }

    // -------------------------------------------------------------------------
    // Implementação (privada, sem anotações de transação)
    // -------------------------------------------------------------------------

    private List<SupervisorDashboardDTO> buildDashboard(User professor) {
        Map<Offer, List<OfferStudent>> byOffer = offerStudentRepository.findBySupervisor(professor).stream()
                .collect(Collectors.groupingBy(OfferStudent::getOffer));

        return byOffer.entrySet().stream()
                .map(entry -> new SupervisorDashboardDTO(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(
                        dto -> dto.getOffer().getSemester(),
                        Comparator.reverseOrder()
                ))
                .collect(Collectors.toList());
    }

    private OfferStudent findEnrollmentForSupervisor(Long offerId, Long studentId, User professor) {
        OfferStudent os = offerStudentRepository
                .findByOffer_IdAndStudent_Id(offerId, studentId)
                .orElseThrow(() -> new IllegalArgumentException("Inscrição não encontrada."));

        if (!professor.equals(os.getSupervisor())) {
            throw new AccessDeniedException("Você não é o supervisor deste aluno nesta oferta.");
        }
        return os;
    }

    private WorkPlan findWorkPlan(OfferStudent offerStudent) {
        return workPlanRepository.findByOfferStudent(offerStudent)
                .orElseThrow(() -> new IllegalArgumentException("Plano de trabalho não encontrado."));
    }

    private Report findReport(OfferStudent offerStudent) {
        return reportRepository.findByOfferStudent(offerStudent)
                .orElseThrow(() -> new IllegalArgumentException("Relatório não encontrado."));
    }

    private void doApprovePlan(OfferStudent os, String parecer) {
        requireStatus(os, StudentOfferStatus.PLANO_ENVIADO);

        WorkPlan plan = findWorkPlan(os);
        plan.setSupervisorParecer(parecer);
        plan.setSupervisorApprovedAt(LocalDateTime.now());
        workPlanRepository.save(plan);

        changeStatus(os, StudentOfferStatus.PLANO_APROVADO, "Plano de trabalho aprovado pelo professor supervisor");
    }

    private void doRejectPlan(OfferStudent os, String parecer) {
        requireStatus(os, StudentOfferStatus.PLANO_ENVIADO);

        WorkPlan plan = findWorkPlan(os);
        plan.setSupervisorParecer(parecer);
        plan.setSupervisorApprovedAt(null);
        plan.setSupervisorRejectedAt(LocalDateTime.now());
        workPlanRepository.save(plan);

        changeStatus(os, StudentOfferStatus.PLANO_REPROVADO, rejectionLogDescription(parecer));
    }

    private void doApproveReport(OfferStudent os, ApproveReportFormDTO form) {
        requireStatus(os, StudentOfferStatus.RELATORIO_ENVIADO);

        Report report = findReport(os);
        report.setSupervisorParecer(form.getParecer());
        report.setSupervisorFrequencia(form.getFrequencia());
        report.setSupervisorNotaSugestao(form.getNotaSugestao());
        report.setSupervisorApprovedAt(LocalDateTime.now());
        report.setSupervisorRejectedAt(null);
        reportRepository.save(report);

        changeStatus(os, StudentOfferStatus.RELATORIO_APROVADO_SUPERVISOR,
                "Relatório aprovado pelo professor supervisor");
    }

    private void doRejectReport(OfferStudent os, String parecer) {
        requireStatus(os, StudentOfferStatus.RELATORIO_ENVIADO);

        Report report = findReport(os);
        report.setSupervisorParecer(parecer);
        report.setSupervisorFrequencia(null);
        report.setSupervisorNotaSugestao(null);
        report.setSupervisorApprovedAt(null);
        report.setSupervisorRejectedAt(LocalDateTime.now());
        reportRepository.save(report);

        changeStatus(os, StudentOfferStatus.RELATORIO_REPROVADO,
                reportRejectionLogDescription(parecer));
    }

    private void requireParecer(String parecer) {
        if (parecer == null || parecer.isBlank()) {
            throw new IllegalArgumentException("O parecer é obrigatório para reprovar o plano.");
        }
    }

    private void requireReportParecer(String parecer) {
        if (parecer == null || parecer.isBlank()) {
            throw new IllegalArgumentException("O parecer é obrigatório para reprovar o relatório.");
        }
    }

    // -------------------------------------------------------------------------
    // Utilitários — validação e log de status
    // -------------------------------------------------------------------------

    /**
     * Garante que a inscrição está no status esperado antes de uma ação do supervisor.
     * (P-2) Extraído de approvePlan/approveReport, onde a mesma verificação estava duplicada.
     */
    private void requireStatus(OfferStudent os, StudentOfferStatus expected) {
        if (os.getStatus() != expected) {
            throw new IllegalArgumentException(
                    "Ação indisponível: o status atual é \""
                    + os.getStatus().getDisplayName() + "\".");
        }
    }

    private void changeStatus(OfferStudent os, StudentOfferStatus newStatus, String description) {
        StatusChangeLog log = new StatusChangeLog();
        log.setOfferStudent(os);
        log.setPreviousStatus(os.getStatus());
        log.setNewStatus(newStatus);
        log.setDescription(description);
        statusChangeLogRepository.save(log);

        os.setStatus(newStatus);
        offerStudentRepository.save(os);
    }
}
