package owner.backflow.web;

import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import owner.backflow.ops.SeoScorecardService;
import owner.backflow.service.AdminAuthService;
import owner.backflow.service.AdminCsrfService;
import owner.backflow.service.AdminWorkspaceInspectorService;
import owner.backflow.service.LeadAdminService;
import owner.backflow.service.LeadInboxItem;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class AdminController {
    static final String ADMIN_SESSION_KEY = "adminAuthenticated";

    private final AdminAuthService adminAuthService;
    private final AdminCsrfService adminCsrfService;
    private final LeadAdminService leadAdminService;
    private final AdminWorkspaceInspectorService adminWorkspaceInspectorService;
    private final SeoScorecardService seoScorecardService;

    public AdminController(
            AdminAuthService adminAuthService,
            AdminCsrfService adminCsrfService,
            LeadAdminService leadAdminService,
            AdminWorkspaceInspectorService adminWorkspaceInspectorService,
            SeoScorecardService seoScorecardService
    ) {
        this.adminAuthService = adminAuthService;
        this.adminCsrfService = adminCsrfService;
        this.leadAdminService = leadAdminService;
        this.adminWorkspaceInspectorService = adminWorkspaceInspectorService;
        this.seoScorecardService = seoScorecardService;
    }

    @GetMapping("/admin")
    public String admin(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(defaultValue = "") String next,
            HttpSession session,
            Model model
    ) {
        if (!adminAuthService.isConfigured()) {
            model.addAttribute("page", new PageMeta(
                    "Admin disabled | BackflowVerdict",
                    "Admin access is disabled until credentials are configured.",
                    "/admin",
                    true
            ));
            model.addAttribute("authenticated", false);
            model.addAttribute("adminConfigured", false);
            model.addAttribute("csrfToken", adminCsrfService.ensureToken(session));
            return "pages/admin";
        }

        if (!isAuthenticated(session)) {
            model.addAttribute("page", new PageMeta(
                    "Admin login | BackflowVerdict",
                    "Authenticate to view captured leads.",
                    "/admin",
                    true
            ));
            model.addAttribute("authenticated", false);
            model.addAttribute("adminConfigured", true);
            model.addAttribute("error", error != null);
            model.addAttribute("next", "acquisition".equals(next) ? "acquisition" : "");
            model.addAttribute("username", adminAuthService.username());
            model.addAttribute("csrfToken", adminCsrfService.ensureToken(session));
            return "pages/admin";
        }

        java.util.List<LeadInboxItem> inbox = leadAdminService.listInbox();
        model.addAttribute("page", new PageMeta(
                "Admin control room | BackflowVerdict",
                "View captured requests, public-provider coverage, and local storage files from one protected admin page.",
                "/admin",
                true
        ));
        model.addAttribute("authenticated", true);
        model.addAttribute("adminConfigured", true);
        model.addAttribute("inbox", inbox);
        model.addAttribute("leadCount", leadAdminService.leadCount());
        model.addAttribute("assignedLeadCount", leadAdminService.assignedLeadCount());
        model.addAttribute("unassignedLeadCount", leadAdminService.unassignedLeadCount());
        model.addAttribute("uncoveredLeadCount", leadAdminService.uncoveredLeadCount());
        model.addAttribute("issueCounts", leadAdminService.issueCounts());
        model.addAttribute("pageFamilyCounts", leadAdminService.pageFamilyCounts());
        model.addAttribute("utilityCounts", leadAdminService.utilityCounts());
        model.addAttribute("providerCoverageGaps", leadAdminService.providerCoverageGaps());
        model.addAttribute("publicProviderCount", leadAdminService.publicProviderCount());
        model.addAttribute("heldProviderCount", leadAdminService.heldProviderCount());
        model.addAttribute("storageRoot", adminWorkspaceInspectorService.storageRoot());
        model.addAttribute("storageFiles", adminWorkspaceInspectorService.listStorageFiles());
        model.addAttribute("seoScorecard", seoScorecardService.buildReport());
        model.addAttribute("username", adminAuthService.username());
        model.addAttribute("csrfToken", adminCsrfService.ensureToken(session));
        return "pages/admin";
    }

    @PostMapping("/admin/login")
    public String login(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(defaultValue = "") String next,
            @RequestParam(value = "_csrf", required = false) String csrfToken,
            HttpSession session
    ) {
        ensureAdminConfigured();
        adminCsrfService.requireValid(session, csrfToken);
        boolean opensAcquisition = "acquisition".equals(next);
        if (!adminAuthService.authenticate(username, password)) {
            return opensAcquisition ? "redirect:/admin?next=acquisition&error=1" : "redirect:/admin?error=1";
        }
        session.setAttribute(ADMIN_SESSION_KEY, Boolean.TRUE);
        adminCsrfService.rotate(session);
        return opensAcquisition ? "redirect:/admin/acquisition" : "redirect:/admin";
    }

    @PostMapping("/admin/logout")
    public String logout(
            @RequestParam(value = "_csrf", required = false) String csrfToken,
            HttpSession session
    ) {
        adminCsrfService.requireValid(session, csrfToken);
        session.invalidate();
        return "redirect:/admin";
    }

    @PostMapping("/admin/leads/{leadId}/assign")
    public String assignLead(
            @PathVariable String leadId,
            @RequestParam String providerId,
            @RequestParam(value = "note", required = false) String note,
            @RequestParam(value = "_csrf", required = false) String csrfToken,
            HttpSession session
    ) {
        ensureAdminConfigured();
        if (!isAuthenticated(session)) {
            return "redirect:/admin";
        }
        adminCsrfService.requireValid(session, csrfToken);
        try {
            leadAdminService.assignLead(leadId, providerId, note, adminAuthService.username());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping(value = "/admin/export.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> exportJson(HttpSession session) {
        ensureAdminConfigured();
        if (!isAuthenticated(session)) {
            return redirectToLogin();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"backflowpath-leads.json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(leadAdminService.exportJson());
    }

    @GetMapping(value = "/admin/export.csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv(HttpSession session) {
        ensureAdminConfigured();
        if (!isAuthenticated(session)) {
            return redirectToLogin();
        }
        MediaType csvMediaType = new MediaType("text", "csv", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"backflowpath-leads.csv\"")
                .contentType(csvMediaType)
                .body(leadAdminService.exportCsv());
    }

    @GetMapping(value = "/admin/seo-scorecard.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> seoScorecardJson(HttpSession session) {
        ensureAdminConfigured();
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header(HttpHeaders.LOCATION, "/admin")
                    .build();
        }
        return ResponseEntity.ok(seoScorecardService.buildReport());
    }

    @GetMapping(value = "/admin/seo-rewrite-queue.csv", produces = "text/csv")
    public ResponseEntity<String> seoRewriteQueueCsv(HttpSession session) {
        ensureAdminConfigured();
        if (!isAuthenticated(session)) {
            return redirectToLogin();
        }
        MediaType csvMediaType = new MediaType("text", "csv", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"backflowpath-seo-rewrite-queue.csv\"")
                .contentType(csvMediaType)
                .body(seoScorecardService.exportRewriteQueueCsv());
    }

    @GetMapping(value = "/admin/seo-query-rewrite-queue.csv", produces = "text/csv")
    public ResponseEntity<String> seoQueryRewriteQueueCsv(HttpSession session) {
        ensureAdminConfigured();
        if (!isAuthenticated(session)) {
            return redirectToLogin();
        }
        MediaType csvMediaType = new MediaType("text", "csv", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"backflowpath-seo-query-rewrite-queue.csv\"")
                .contentType(csvMediaType)
                .body(seoScorecardService.exportQueryRewriteQueueCsv());
    }

    @GetMapping(value = "/admin/seo-deep-fact-queue.csv", produces = "text/csv")
    public ResponseEntity<String> seoDeepFactQueueCsv(HttpSession session) {
        ensureAdminConfigured();
        if (!isAuthenticated(session)) {
            return redirectToLogin();
        }
        MediaType csvMediaType = new MediaType("text", "csv", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"backflowpath-seo-deep-fact-queue.csv\"")
                .contentType(csvMediaType)
                .body(seoScorecardService.exportDeepFactQueueCsv());
    }

    private ResponseEntity<String> redirectToLogin() {
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, "/admin")
                .build();
    }

    private boolean isAuthenticated(HttpSession session) {
        Object authenticated = session.getAttribute(ADMIN_SESSION_KEY);
        return Boolean.TRUE.equals(authenticated);
    }

    private void ensureAdminConfigured() {
        if (!adminAuthService.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Admin credentials are not configured.");
        }
    }
}
