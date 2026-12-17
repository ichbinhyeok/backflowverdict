package owner.backflow.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.Set;
import owner.backflow.config.AppSiteProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

@Controller
public class ProductController {
    static final String GUIDES_PATH = "/blog";
    static final String PORTLAND_GUIDE_PATH = GUIDES_PATH + "/portland-backflow-test-report-example";
    static final LocalDate GUIDES_UPDATED = LocalDate.of(2026, 12, 18);

    private final AppSiteProperties site;
    private final String mode;
    private final String workspace;

    public ProductController(
            AppSiteProperties site,
            @Value("${app.product.mode:reference}") String mode,
            @Value("${app.product.workspace-url:}") String workspace
    ) {
        if (!Set.of("reference", "preview", "live").contains(mode)) {
            throw new IllegalArgumentException("Choose reference, preview or live product mode.");
        }
        this.site = site;
        this.mode = mode;
        this.workspace = active() ? workspaceBaseUrl(workspace) : "";
    }

    public boolean active() {
        return !mode.equals("reference");
    }

    public boolean indexable() {
        return mode.equals("live");
    }

    String workspaceUrl() {
        return workspace;
    }

    String home(Model model) {
        return page(model, "/", "product-home", "Backflow testing software for small contractors",
                "Record backflow readings in the field, prepare water supplier reports and invoice customers with BackflowPath.");
    }

    @GetMapping({"/demo", "/demo/"})
    String demo(Model model) {
        if (!active()) throw new NotFoundException("Page not found.");
        model.addAttribute("practiceGuide", OregonReportGuide.find("portland"));
        return page(model, "/demo", "product-demo", "Try a sample backflow inspection",
                "Record two practice readings, sign an inspection and preview a Portland report without creating an account.");
    }

    @GetMapping({GUIDES_PATH, GUIDES_PATH + "/"})
    String guides(Model model) {
        if (!active()) throw new NotFoundException("Page not found.");
        model.addAttribute("portlandGuidePath", PORTLAND_GUIDE_PATH);
        return page(model, GUIDES_PATH, "product-guides", "Field guides for backflow testers",
                "Practical guides for backflow testing companies, from preparing field reports to filing with your water supplier.");
    }

    @GetMapping({PORTLAND_GUIDE_PATH, PORTLAND_GUIDE_PATH + "/"})
    String portlandReportGuide(Model model) {
        if (!active()) throw new NotFoundException("Page not found.");
        model.addAttribute("guide", OregonReportGuide.find("portland"));
        return page(model, PORTLAND_GUIDE_PATH, "product-guide-portland", "How to fill out a Portland backflow test report",
                "Open a signed PNWS-AWWA practice example, match Portland’s sticker to the report fields, and see how to send the PDF.");
    }

    @GetMapping({"/pricing", "/pricing/"})
    ModelAndView pricing(Model model) {
        if (!active()) {
            RedirectView redirect = new RedirectView("/claim-listing");
            redirect.setStatusCode(HttpStatus.MOVED_PERMANENTLY);
            redirect.setExposeModelAttributes(false);
            return new ModelAndView(redirect);
        }
        String view = page(model, "/pricing", "product-pricing", "Free beta for backflow testing companies",
                "BackflowPath is free during beta. Create a company workspace without a credit card.");
        return new ModelAndView(view, model.asMap());
    }

    private String page(Model model, String path, String template, String title, String description) {
        String origin = site.baseUrl().replaceAll("/+$", "");
        model.addAttribute("page", new PageMeta(title + " | BackflowPath", description, origin + path, !indexable(),
                null, origin + "/images/product/field-inspection.jpg", "website", null, null,
                "Backflow tester using a phone beside an assembly"));
        model.addAttribute("workspace", workspace);
        return "pages/" + template;
    }

    private static String workspaceBaseUrl(String value) {
        URI url = URI.create(value.strip());
        String host = url.getHost();
        String path = url.getRawPath();
        boolean https = "https".equalsIgnoreCase(url.getScheme());
        boolean local = "http".equalsIgnoreCase(url.getScheme())
                && ("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host));
        if (host == null || !(https || local) || url.getUserInfo() != null || url.getRawQuery() != null
                || url.getRawFragment() != null || !path.matches("(?:/workspace)?/?")) {
            throw new IllegalArgumentException("Set a workspace URL using HTTPS or a local development address.");
        }
        return url.toString().replaceAll("/+$", "");
    }
}
