package owner.backflow.web;

import com.fasterxml.jackson.databind.json.JsonMapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import owner.backflow.config.AppSiteProperties;
import owner.backflow.service.AdminAuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AcquisitionDashboardController {
    private static final Logger LOG = LoggerFactory.getLogger(AcquisitionDashboardController.class);
    private static final Set<Integer> PERIODS = Set.of(7, 30, 90);
    private static final Set<String> SOURCES = Set.of("google_search", "bing_search");
    private final AdminAuthService auth;
    private final URI endpoint;
    private final String token;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    public AcquisitionDashboardController(
            AdminAuthService auth,
            AppSiteProperties site,
            ProductController product,
            @Value("${app.ops.verification-token:}") String token
    ) {
        this.auth = auth;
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
        var session = request.getSession(false);
        if (!auth.isConfigured() || session == null
                || !Boolean.TRUE.equals(session.getAttribute(AdminController.ADMIN_SESSION_KEY))) {
            return "redirect:/admin?next=acquisition";
        }

        int period = PERIODS.contains(days) ? days : 30;
        String searchEngine = SOURCES.contains(source) ? source : "";
        String path = pagePath.strip().toLowerCase(Locale.ROOT);
        path = path.substring(0, Math.min(path.length(), 220));
        model.addAttribute("page", new PageMeta(
                "Search acquisition | BackflowPath", "Private product conversion dashboard.", "/admin/acquisition", true));
        model.addAttribute("period", period);
        model.addAttribute("source", searchEngine);
        model.addAttribute("path", path);

        Funnel funnel = load(period);
        if (funnel == null) {
            model.addAttribute("available", false);
        } else {
            String pathFilter = path;
            List<FunnelRow> rows = funnel.rows().stream()
                    .filter(row -> matches(row.landingPath(), row.source(), pathFilter, searchEngine)).toList();
            List<SignupRow> unlinked = funnel.unlinkedSignups().stream()
                    .filter(row -> matches(row.landingPath(), row.source(), pathFilter, searchEngine)).toList();
            model.addAttribute("rows", rows);
            model.addAttribute("unlinked", unlinked);
            model.addAttribute("totals", Totals.from(rows));
        }
        return "pages/admin-acquisition";
    }

    private Funnel load(int days) {
        if (endpoint == null || token.isBlank()) return null;
        var request = HttpRequest.newBuilder(URI.create(endpoint + "?days=" + days))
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

    public record Funnel(List<FunnelRow> rows, List<SignupRow> unlinkedSignups) {}

    public record FunnelRow(String landingPath, String source, long visitors, long samples, long signups,
                            long sampleSignups, long firstReports, long secondInspections,
                            long returnedOnLaterDay) {}

    public record SignupRow(String landingPath, String source, long signups, long sampleSignups,
                            long firstReports, long secondInspections, long returnedOnLaterDay) {}

    public record Totals(long visitors, long samples, long signups, long sampleSignups,
                         long firstReports, long secondInspections, long returnedOnLaterDay) {
        static Totals from(List<FunnelRow> rows) {
            long visitors = 0, samples = 0, signups = 0, sampleSignups = 0;
            long firstReports = 0, secondInspections = 0, returnedOnLaterDay = 0;
            for (FunnelRow row : rows) {
                visitors += row.visitors();
                samples += row.samples();
                signups += row.signups();
                sampleSignups += row.sampleSignups();
                firstReports += row.firstReports();
                secondInspections += row.secondInspections();
                returnedOnLaterDay += row.returnedOnLaterDay();
            }
            return new Totals(visitors, samples, signups, sampleSignups, firstReports,
                    secondInspections, returnedOnLaterDay);
        }
    }
}
