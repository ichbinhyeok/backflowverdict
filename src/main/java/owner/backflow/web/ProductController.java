package owner.backflow.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.Set;
import owner.backflow.config.AppSiteProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

@Controller
public class ProductController {
    static final String GUIDES_PATH = "/blog";
    static final String PORTLAND_GUIDE_PATH = GUIDES_PATH + "/portland-backflow-test-report-example";
    static final String SOLO_GUIDE_PATH = GUIDES_PATH + "/backflow-testing-software-for-solo-testers";
    static final String RETEST_GUIDE_PATH = GUIDES_PATH + "/backflow-test-tracking-spreadsheet";
    static final String RETEST_CSV_PATH = RETEST_GUIDE_PATH + "/sample.csv";
    static final String PORTLAND_PRACTICE_PATH = PORTLAND_GUIDE_PATH + "/practice";
    static final String PORTLAND_SAMPLE_INVOICE_PATH = PORTLAND_GUIDE_PATH + "/sample-invoice.pdf";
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
        documentPractice(model);
        documentExamples(model);
        model.addAttribute("portlandGuidePath", PORTLAND_GUIDE_PATH);
        return page(model, "/demo", "product-demo", "Backflow test report and invoice generator",
                "Try a Portland backflow inspection on your phone. Enter readings and sign to download a PNWS-AWWA report and customer invoice without an account.");
    }

    @GetMapping({GUIDES_PATH, GUIDES_PATH + "/"})
    String guides(Model model) {
        if (!active()) throw new NotFoundException("Page not found.");
        model.addAttribute("portlandGuidePath", PORTLAND_GUIDE_PATH);
        model.addAttribute("soloGuidePath", SOLO_GUIDE_PATH);
        model.addAttribute("retestGuidePath", RETEST_GUIDE_PATH);
        return page(model, GUIDES_PATH, "product-guides", "Field guides for backflow testers",
                "Practical guides for backflow testing companies, from preparing field reports to filing with your water supplier.");
    }

    @GetMapping({PORTLAND_GUIDE_PATH, PORTLAND_GUIDE_PATH + "/"})
    String portlandReportGuide(Model model) {
        if (!active()) throw new NotFoundException("Page not found.");
        model.addAttribute("guide", OregonReportGuide.find("portland"));
        documentPractice(model);
        model.addAttribute("soloGuidePath", SOLO_GUIDE_PATH);
        return page(model, PORTLAND_GUIDE_PATH, "product-guide-portland", "Portland backflow test report form and example",
                "Get the blank PNWS-AWWA form, see a completed Portland report, and make your own signed practice report and invoice PDF without an account.");
    }

    @PostMapping(value = PORTLAND_PRACTICE_PATH, consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<PracticeFiles> portlandPracticeFiles(
            @RequestParam String check1, @RequestParam String check2, @RequestParam String signature
    ) {
        if (!active()) throw new NotFoundException("Page not found.");
        if (!ReportSamplePdf.isReading(check1) || !ReportSamplePdf.isReading(check2)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter readings from 0 to 99.9 psid, with at most one decimal place.");
        }
        PracticeSignature ink = PracticeSignature.parse(signature);
        byte[] report = ReportSamplePdf.render(OregonReportGuide.find("portland"), check1, check2, ink);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex")
                .body(new PracticeFiles(report, PracticeInvoicePdf.render()));
    }

    @GetMapping({SOLO_GUIDE_PATH, SOLO_GUIDE_PATH + "/"})
    String soloTesterGuide(Model model) {
        if (!active()) throw new NotFoundException("Page not found.");
        model.addAttribute("portlandGuidePath", PORTLAND_GUIDE_PATH);
        model.addAttribute("retestGuidePath", RETEST_GUIDE_PATH);
        documentExamples(model);
        return page(model, SOLO_GUIDE_PATH, "product-guide-solo", "Backflow testing software for solo testers",
                "Compare BackflowPath, Syncta and Backflow Base at 10 and 30 tests per month. Check filing routes and try a report and invoice from one inspection.");
    }

    @GetMapping({RETEST_GUIDE_PATH, RETEST_GUIDE_PATH + "/"})
    String retestGuide(Model model) {
        if (!active()) throw new NotFoundException("Page not found.");
        model.addAttribute("sampleCsvPath", RETEST_CSV_PATH);
        return page(model, RETEST_GUIDE_PATH, "product-guide-retests", "Backflow test tracking spreadsheet and CSV template",
                "Download a sample backflow assembly register. Track serial numbers and annual test due dates, then use the same assembly record for the next inspection.");
    }

    @GetMapping(value = RETEST_CSV_PATH, produces = "text/csv")
    ResponseEntity<Resource> sampleRetestCsv() {
        if (!active()) throw new NotFoundException("Sample not found.");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header("X-Robots-Tag", "noindex")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("backflow-assembly-tracker-sample.csv").build().toString())
                .body(new ClassPathResource("examples/backflow-assembly-tracker-sample.csv"));
    }

    private static void documentPractice(Model model) {
        model.addAttribute("practicePath", PORTLAND_PRACTICE_PATH);
        model.addAttribute("practiceVisitFee", PracticeInvoicePdf.VISIT_FEE);
        model.addAttribute("sampleSignature", PracticeSignature.EXAMPLE_JSON);
    }

    private static void documentExamples(Model model) {
        model.addAttribute("sampleReportPath", OregonReportGuide.find("portland").samplePath() + "?check1=2.1&check2=2.3&signed=true");
        model.addAttribute("sampleInvoicePath", PORTLAND_SAMPLE_INVOICE_PATH);
    }

    @GetMapping(value = PORTLAND_SAMPLE_INVOICE_PATH, produces = MediaType.APPLICATION_PDF_VALUE)
    ResponseEntity<byte[]> portlandSampleInvoice() {
        if (!active()) throw new NotFoundException("Page not found.");
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_PDF)
                .header("X-Robots-Tag", "noindex")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename("backflowpath-sample-invoice.pdf").build().toString())
                .body(PracticeInvoicePdf.render());
    }

    @GetMapping({"/pricing", "/pricing/"})
    ModelAndView pricing(Model model) {
        if (!active()) {
            RedirectView redirect = new RedirectView("/claim-listing");
            redirect.setStatusCode(HttpStatus.MOVED_PERMANENTLY);
            redirect.setExposeModelAttributes(false);
            return new ModelAndView(redirect);
        }
        model.addAttribute("soloGuidePath", SOLO_GUIDE_PATH);
        model.addAttribute("retestGuidePath", RETEST_GUIDE_PATH);
        String view = page(model, "/pricing", "product-pricing", "Free beta for backflow testing companies",
                "BackflowPath is free during beta. Create a company workspace without a credit card.");
        return new ModelAndView(view, model.asMap());
    }

    private String page(Model model, String path, String template, String title, String description) {
        String origin = site.baseUrl().replaceAll("/+$", "");
        boolean article = path.equals(PORTLAND_GUIDE_PATH) || path.equals(SOLO_GUIDE_PATH) || path.equals(RETEST_GUIDE_PATH);
        model.addAttribute("page", new PageMeta(title + " | BackflowPath", description, origin + path, !indexable(),
                null, origin + "/images/product/field-inspection.jpg", article ? "article" : "website", null, article ? GUIDES_UPDATED : null,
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

    public record PracticeFiles(byte[] reportPdf, byte[] invoicePdf) {}
}
