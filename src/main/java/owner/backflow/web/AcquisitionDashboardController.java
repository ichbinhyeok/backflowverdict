package owner.backflow.web;

import com.fasterxml.jackson.databind.json.JsonMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import owner.backflow.config.AppSiteProperties;
import owner.backflow.service.AdminAuthService;
import owner.backflow.service.AdminCsrfService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class AcquisitionDashboardController {
    private static final Logger LOG = LoggerFactory.getLogger(AcquisitionDashboardController.class);
    private static final Set<Integer> PERIODS = Set.of(7, 30, 90);
    private static final Set<String> SOURCES = Set.of("google_search", "bing_search", "direct", "resource", "ai_referral");
    private static final String PORTLAND_GUIDE = "/cities/oregon/portland/submit-backflow-report";
    private static final String QA_COOKIE = "bfp_acquisition_qa";
    private final AdminAuthService auth;
    private final AdminCsrfService csrf;
    private final URI endpoint;
    private final String token;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    public AcquisitionDashboardController(
            AdminAuthService auth,
            AdminCsrfService csrf,
            AppSiteProperties site,
            ProductController product,
            @Value("${app.ops.verification-token:}") String token
    ) {
        this.auth = auth;
        this.csrf = csrf;
        this.token = token;
        String workspace = product.workspaceUrl();
        String sameSiteWorkspace = site.baseUrl().replaceAll("/+$", "") + "/workspace";
        this.endpoint = workspace.equals(sameSiteWorkspace)
                ? URI.create(workspace + "/api/ops/acquisition/funnel")
                : null;
    }

    @GetMapping("/admin/acquisition")
    public String show(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "") String source,
            @RequestParam(defaultValue = "") String pagePath,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model
    ) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader("X-Robots-Tag", "noindex, nofollow");
        if (!isAdmin(request)) {
            return "redirect:/admin?next=acquisition";
        }

        int period = PERIODS.contains(days) ? days : 30;
        String channel = SOURCES.contains(source) ? source : "";
        String path = pagePath.strip().toLowerCase(Locale.ROOT);
        path = path.substring(0, Math.min(path.length(), 220));
        model.addAttribute("page", new PageMeta(
                "Acquisition | BackflowPath", "Private product conversion dashboard.", "/admin/acquisition", true));
        model.addAttribute("period", period);
        model.addAttribute("source", channel);
        model.addAttribute("path", path);
        model.addAttribute("csrfToken", csrf.ensureToken(request.getSession(false)));
        model.addAttribute("qaActive", request.getCookies() != null && Arrays.stream(request.getCookies())
                .map(Cookie::getName).anyMatch(QA_COOKIE::equals));

        Funnel funnel = load(period);
        if (funnel == null) {
            model.addAttribute("available", false);
        } else {
            String pathFilter = path;
            List<FunnelRow> rows = funnel.rows().stream()
                    .filter(row -> matches(row.landingPath(), row.source(), pathFilter, channel)).toList();
            List<SignupRow> unlinked = funnel.unlinkedSignups().stream()
                    .filter(row -> matches(row.landingPath(), row.source(), pathFilter, channel)).toList();
            model.addAttribute("rows", rows);
            model.addAttribute("unlinked", unlinked);
            if (funnel.qaRows() != null) {
                model.addAttribute("qaRows", funnel.qaRows().stream()
                        .filter(row -> matches(row.landingPath(), row.source(), pathFilter, channel)).toList());
            }
            if (funnel.qaUnlinkedSignups() != null) {
                model.addAttribute("qaUnlinked", funnel.qaUnlinkedSignups().stream()
                        .filter(row -> matches(row.landingPath(), row.source(), pathFilter, channel)).toList());
            }
            model.addAttribute("totals", Totals.from(rows));
        }
        return "pages/admin-acquisition";
    }

    @PostMapping("/admin/acquisition/qa")
    public String qa(
            @RequestParam(value = "_csrf", required = false) String csrfToken,
            @RequestParam(defaultValue = "false") boolean stop,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        if (!isAdmin(request)) return "redirect:/admin?next=acquisition";
        csrf.requireValid(request.getSession(false), csrfToken);
        QaSession qa = stop ? new QaSession("", 0) : startQa();
        for (String name : List.of("bfp_acquisition", "bfp_visitor", "bfp_practice", "bfp_practice_download")) {
            cookie(response, name, "", 0, false, request.isSecure());
        }
        cookie(response, QA_COOKIE, qa.marker(), qa.seconds(), true, request.isSecure());
        return "redirect:" + (stop ? "/admin/acquisition" : PORTLAND_GUIDE);
    }

    private boolean isAdmin(HttpServletRequest request) {
        var session = request.getSession(false);
        return auth.isConfigured() && session != null
                && Boolean.TRUE.equals(session.getAttribute(AdminController.ADMIN_SESSION_KEY));
    }

    private static void cookie(HttpServletResponse response, String name, String value, long seconds,
                               boolean httpOnly, boolean secure) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value).path("/")
                .maxAge(seconds).sameSite("Lax").httpOnly(httpOnly).secure(secure).build().toString());
    }

    private QaSession startQa() {
        if (endpoint == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Internal QA is unavailable.");
        }
        var request = HttpRequest.newBuilder(endpoint.resolve("qa"))
                .timeout(Duration.ofSeconds(5))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-Desk-Request", "field-desk")
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        try {
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                QaSession qa = json.readValue(response.body(), QaSession.class);
                if (qa.marker() != null && qa.marker().matches("[0-9a-f.-]{100,120}")
                        && qa.seconds() > 0 && qa.seconds() <= 14_400) return qa;
            }
        } catch (IOException failure) {
            LOG.warn("Could not start an acquisition QA session.", failure);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Internal QA is unavailable.");
    }

    private Funnel load(int days) {
        if (endpoint == null || token.isBlank()) return null;
        var request = HttpRequest.newBuilder(URI.create(endpoint + "?includeQa=true&includeDownloads=true&days=" + days))
                .timeout(Duration.ofSeconds(5))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.USER_AGENT, "BackflowPath acquisition dashboard")
                .GET().build();
        try {
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                LOG.warn("The workspace acquisition endpoint returned HTTP {}.", response.statusCode());
                return null;
            }
            Funnel funnel = json.readValue(response.body(), Funnel.class);
            return funnel.rows() != null && funnel.unlinkedSignups() != null ? funnel : null;
        } catch (IOException failure) {
            LOG.warn("Could not load the workspace acquisition dashboard.", failure);
            return null;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private static boolean matches(String page, String source, String pathFilter, String sourceFilter) {
        return page.contains(pathFilter) && (sourceFilter.isEmpty() || source.equals(sourceFilter));
    }

    public static String sourceLabel(String source) {
        return switch (source) {
            case "google_search" -> "Google";
            case "bing_search" -> "Bing";
            case "ai_referral" -> "AI referral";
            case "direct" -> "Direct";
            default -> "Resource";
        };
    }

    private record QaSession(String marker, long seconds) {}

    public record Funnel(List<FunnelRow> rows, List<SignupRow> unlinkedSignups,
                         List<FunnelRow> qaRows, List<SignupRow> qaUnlinkedSignups) {}

    public record FunnelRow(String landingPath, String source, long visitors, long samples, long signups,
                            long sampleSignups, long firstReports, long secondInspections,
                            long returnedOnLaterDay, long sampleDownloads) {}

    public record SignupRow(String landingPath, String source, long signups, long sampleSignups,
                            long firstReports, long secondInspections, long returnedOnLaterDay) {}

    public record Totals(long visitors, long samples, long sampleDownloads, long signups, long sampleSignups,
                         long firstReports, long secondInspections, long returnedOnLaterDay) {
        static Totals from(List<FunnelRow> rows) {
            long visitors = 0, samples = 0, sampleDownloads = 0, signups = 0, sampleSignups = 0;
            long firstReports = 0, secondInspections = 0, returnedOnLaterDay = 0;
            for (FunnelRow row : rows) {
                visitors += row.visitors();
                samples += row.samples();
                sampleDownloads += row.sampleDownloads();
                signups += row.signups();
                sampleSignups += row.sampleSignups();
                firstReports += row.firstReports();
                secondInspections += row.secondInspections();
                returnedOnLaterDay += row.returnedOnLaterDay();
            }
            return new Totals(visitors, samples, sampleDownloads, signups, sampleSignups, firstReports,
                    secondInspections, returnedOnLaterDay);
        }
    }
}
