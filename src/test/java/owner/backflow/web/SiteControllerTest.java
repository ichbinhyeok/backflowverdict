package owner.backflow.web;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import owner.backflow.data.model.UtilityRecord;
import owner.backflow.files.BackflowRegistryService;
import owner.backflow.ops.FreshnessAuditService;
import owner.backflow.service.LeadRoutingService;

@SpringBootTest(properties = {
        "app.ops.verification-token=test-ops-token",
        "app.ops.current-date=2026-06-29",
        "app.site.ga-measurement-id=G-TEST123",
        "app.site.support-email=support@backflowpath.com",
        "app.site.support-phone=+1-555-0100"
})
@AutoConfigureMockMvc
class SiteControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FreshnessAuditService freshnessAuditService;

    @Autowired
    private BackflowRegistryService registryService;

    @Test
    void queenCreekUtilityLoadsStructuredFilingFee() {
        UtilityRecord utility = registryService.findUtilityById("queen-creek-water").orElseThrow();

        assertEquals("$14.95", utility.costBand().filingFee().amount());
        assertEquals("$14.95", utility.reportWorkflow().filingFee().amount());
    }

    @Test
    void homePageLoads() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("What happened with your water-control device?")))
                .andExpect(content().string(containsString("I received a test notice")))
                .andExpect(content().string(containsString("It is leaking or discharging")))
                .andExpect(content().string(containsString("home-query")))
                .andExpect(content().string(containsString("action=\"/notice-finder\"")))
                .andExpect(content().string(containsString("/backflow-preventer/")))
                .andExpect(content().string(containsString("href=\"/backflow-preventer-repair-kits/\"")))
                .andExpect(content().string(containsString("href=\"/backflow-preventer-installation/\"")))
                .andExpect(content().string(containsString("Compare RPZ with other backflow preventers")))
                .andExpect(content().string(containsString("/vacuum-breaker/")))
                .andExpect(content().string(containsString("/backwater-valve/")))
                .andExpect(content().string(containsString("Official and commercial routes kept separate")))
                .andExpect(content().string(not(containsString("Request a quote"))))
                .andExpect(content().string(not(containsString("Protocol v4.2 compliance engine"))))
                .andExpect(content().string(not(containsString("JSON is the source of truth"))))
                .andExpect(content().string(containsString("Organization")))
                .andExpect(content().string(containsString("WebSite")))
                .andExpect(content().string(containsString("SearchAction")))
                .andExpect(content().string(containsString("/notice-finder?q={search_term_string}")))
                .andExpect(content().string(containsString("support@backflowpath.com")))
                .andExpect(content().string(containsString("gtag/js?id=G\\-TEST123")))
                .andExpect(content().string(containsString("window.dataLayer = window.dataLayer || [];")))
                .andExpect(content().string(containsString("function gtag(){dataLayer.push(arguments);}")))
                .andExpect(content().string(containsString("src=\"/verdict.js?v=20261012\"")))
                .andExpect(content().string(containsString("href=\"/submit-backflow-report\"")))
                .andExpect(content().string(containsString("href=\"/about\"")))
                .andExpect(content().string(containsString("href=\"/methodology\"")))
                .andExpect(content().string(containsString("href=\"/editorial-standards\"")))
                .andExpect(content().string(containsString("href=\"/corrections\"")))
                .andExpect(content().string(containsString("href=\"/contact\"")));
    }

    @Test
    void publicIndexPagesLoad() throws Exception {
        String statesHelpPath = htmlHref(LeadRoutingService.requestHelpPath("", "/states", "", "state-index"));
        String metrosHelpPath = htmlHref(LeadRoutingService.requestHelpPath("", "/metros", "", "metro-index"));
        String guidesHelpPath = htmlHref(LeadRoutingService.requestHelpPath("", "/guides", "", "guide-index"));

        mockMvc.perform(get("/states"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Start with a state guide, then open the exact utility page.")))
                .andExpect(content().string(containsString("Browse by state")))
                .andExpect(content().string(containsString("Fastest local drops")))
                .andExpect(content().string(containsString("/cities/texas/buda/submit-backflow-report")))
                .andExpect(content().string(containsString(statesHelpPath)));

        mockMvc.perform(get("/metros"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Compare nearby utilities and public provider coverage in one place.")))
                .andExpect(content().string(containsString("Browse by metro")))
                .andExpect(content().string(containsString(metrosHelpPath)));

        mockMvc.perform(get("/guides"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Answer common backflow questions without losing the local rule.")))
                .andExpect(content().string(containsString("Browse guides")))
                .andExpect(content().string(containsString(guidesHelpPath)));

        mockMvc.perform(get("/privacy"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Privacy and request handling")))
                .andExpect(content().string(containsString("BackflowVerdict does not sell or fan out a request through a private dispatch queue.")))
                .andExpect(content().string(containsString("noindex,follow")))
                .andExpect(content().string(containsString("gtag/js?id=G-TEST123")));

        mockMvc.perform(get("/about"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("What BackflowVerdict is built to do")))
                .andExpect(content().string(containsString("Authority first")));

        mockMvc.perform(get("/methodology"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("How BackflowVerdict verifies local rules")))
                .andExpect(content().string(containsString("verification-code-tl")));

        mockMvc.perform(get("/editorial-standards"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Writing rules for a source-backed compliance site")))
                .andExpect(content().string(containsString("Do not blur the authority layer")));

        mockMvc.perform(get("/corrections"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("How BackflowVerdict handles errors and stale rules")))
                .andExpect(content().string(containsString("Verify against the source")));

        mockMvc.perform(get("/contact"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contact BackflowVerdict")))
                .andExpect(content().string(containsString("support@backflowpath.com")))
                .andExpect(content().string(containsString("+1-555-0100")))
                .andExpect(content().string(containsString(htmlHref(
                        LeadRoutingService.requestHelpPath("", "/contact", "", "contact")
                ))));
    }

    @Test
    void highIntentSeoHubPagesLoad() throws Exception {
        mockMvc.perform(get("/claim-listing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Claim or correct a BackflowVerdict provider listing")));

        mockMvc.perform(get("/official-backflow-tester-lists"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Official backflow tester lists by utility")))
                .andExpect(content().string(containsString("Austin Water Cross-Connection Control")));

        mockMvc.perform(get("/states/texas/approved-backflow-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Texas approved backflow tester lists by utility")))
                .andExpect(content().string(containsString("Austin Water Cross-Connection Control")));

        mockMvc.perform(get("/backflow-reporting-portals"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backflow reporting portals for backflow testing")))
                .andExpect(content().string(containsString("BSI backflow reporting")))
                .andExpect(content().string(containsString("SwiftComply and C3Swift reporting")))
                .andExpect(content().string(containsString("VEPO Envirotrax reporting")))
                .andExpect(content().string(containsString("Aqua and TrackMyBackflow reporting")))
                .andExpect(content().string(containsString("Tokay WebTest reporting")))
                .andExpect(content().string(containsString("SpryBackflow reporting")))
                .andExpect(content().string(containsString("Portal lookup database")))
                .andExpect(content().string(containsString("Open SwiftComply matrix")))
                .andExpect(content().string(containsString("Owner checklist")))
                .andExpect(content().string(containsString("Priority portal routes")))
                .andExpect(content().string(containsString("Portal lookup intent")))
                .andExpect(content().string(containsString("Portal comparison")))
                .andExpect(content().string(containsString("Notice or device ID")))
                .andExpect(content().string(containsString("mapped utility workflows")))
                .andExpect(content().string(containsString("Portal access still depends on accepted credentials")))
                .andExpect(content().string(containsString("Questions to answer before filing a report")))
                .andExpect(content().string(containsString("Can any backflow tester submit through Backflow reporting portals")))
                .andExpect(content().string(containsString("ItemList")))
                .andExpect(content().string(containsString("/cities/texas/dallas/submit-backflow-report")))
                .andExpect(content().string(containsString("FAQPage")));

        mockMvc.perform(get("/backflow-reporting-portals/bsi"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BSI for backflow testing")))
                .andExpect(content().string(containsString("/cities/arizona/queen-creek/backflow-testing")))
                .andExpect(content().string(containsString("City of League City Backflow Testing Program")));

        mockMvc.perform(get("/backflow-reporting-portals/weirs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("WEIRS for backflow testing")))
                .andExpect(content().string(containsString("Portal comparison")))
                .andExpect(content().string(containsString("Notice or device ID")))
                .andExpect(content().string(containsString("WEIRS database")))
                .andExpect(content().string(containsString("Complete online Test and Maintenance Report submitted through WEIRS")));

        mockMvc.perform(get("/backflow-reporting-portals/swiftcomply"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>SwiftComply portal by city | BackflowVerdict</title>")))
                .andExpect(content().string(containsString("SwiftComply for backflow testing")))
                .andExpect(content().string(containsString("ItemList")))
                .andExpect(content().string(containsString("/cities/texas/dallas/submit-backflow-report")));

        mockMvc.perform(get("/backflow-reporting-portals/vepo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>VEPO / Envirotrax portal by city | BackflowVerdict</title>")))
                .andExpect(content().string(containsString("VEPO/Envirotrax for backflow testing")))
                .andExpect(content().string(containsString("City of Fort Worth Water Backflow Program")))
                .andExpect(content().string(containsString("City of Irving Cross Connections and Backflow")));

        mockMvc.perform(get("/backflow-reporting-portals/aqua"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>TrackMyBackflow portal by city | BackflowVerdict</title>")))
                .andExpect(content().string(containsString("Aqua/TrackMyBackflow for backflow testing")))
                .andExpect(content().string(containsString("City of Euless Cross-Connection Control Program")))
                .andExpect(content().string(containsString("City of Buena Park Water Backflow Reporting")));

        mockMvc.perform(get("/backflow-reporting-portals/tokay"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>Tokay WebTest portal by utility | BackflowVerdict</title>")))
                .andExpect(content().string(containsString("Tokay WebTest for backflow testing")))
                .andExpect(content().string(containsString("City of Oxnard Water Division Backflow Prevention")))
                .andExpect(content().string(containsString("Dublin San Ramon Services District Backflow Testing")));

        mockMvc.perform(get("/backflow-reporting-portals/sprybackflow"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>SpryBackflow portal by utility | BackflowVerdict</title>")))
                .andExpect(content().string(containsString("SpryBackflow for backflow testing")))
                .andExpect(content().string(containsString("Aurora Water Backflow Prevention")))
                .andExpect(content().string(containsString("City of Greeley Cross-Connection Control Program")));

        mockMvc.perform(get("/submit-backflow-report"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Find where your backflow test report must be submitted")))
                .andExpect(content().string(containsString("SpryBackflow")))
                .andExpect(content().string(containsString("Your water supplier sets the deadline and where to send the report.")))
                .andExpect(content().string(containsString("Search ")))
                .andExpect(content().string(containsString("Official route and next action")))
                .andExpect(content().string(containsString("data-route-count")))
                .andExpect(content().string(containsString("data-route-empty")))
                .andExpect(content().string(containsString("<span>Keep:</span>")))
                .andExpect(content().string(containsString("/utilities/texas/austin-water-utilities/")))
                .andExpect(content().string(containsString("/utilities/texas/dallas-water-utilities/")))
                .andExpect(content().string(containsString("ItemList")))
                .andExpect(content().string(containsString("FAQPage")));
    }

    @Test
    void providerPageEncodesTrackedAuthoritySourceLinks() throws Exception {
        mockMvc.perform(get("/providers/austin-1st-home-commercial-services/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        htmlHref(CtaPaths.trackedPath(
                                "https://services.austintexas.gov/water/weirs/index.cfm?fuseaction=report.publicWSCTechEmployer&tt=1",
                                "provider-profile",
                                "",
                                "austin-1st-home-commercial-services",
                                "authority-source",
                                "/providers/austin-1st-home-commercial-services/"
                        ))
                )));
    }

    private String htmlHref(String value) {
        return value.replace("&", "&amp;");
    }

    @Test
    void legacyCustomerBriefRoutesReturnNotFound() throws Exception {
        mockMvc.perform(get("/vendors/customer-briefs"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/vendors/customer-brief-demo"))
                .andExpect(status().isNotFound());
    }

    @Test
    void legacyProviderAcquisitionRoutesPreserveSearchEquity() throws Exception {
        mockMvc.perform(get("/for-providers"))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl("/claim-listing"));

        mockMvc.perform(get("/pricing"))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl("/claim-listing"));

        mockMvc.perform(get("/for-providers/"))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl("/claim-listing"));

        mockMvc.perform(get("/pricing/"))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl("/claim-listing"));
    }

    @Test
    void sitemapAndCanonicalUseConfiguredBackflowVerdictBaseUrl() throws Exception {
        mockMvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://backflowpath.com/")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("http://localhost:8080/"))));

        mockMvc.perform(get("/utilities/texas/dallas-water-utilities/").header("Host", "review.backflow.test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<link rel=\"canonical\" href=\"https://backflowpath.com/utilities/texas/dallas-water-utilities/\">")))
                .andExpect(content().string(containsString("noindex,follow")))
                .andExpect(header().string("X-Robots-Tag", "noindex,follow"))
                .andExpect(content().string(containsString("property=\"og:title\"")))
                .andExpect(content().string(containsString("property=\"og:image:width\" content=\"512\"")))
                .andExpect(content().string(containsString("property=\"og:image:alt\" content=\"Dallas backflow reports | SwiftComply | BackflowVerdict\"")))
                .andExpect(content().string(containsString("property=\"article:modified_time\" content=\"2026-06-29\"")))
                .andExpect(content().string(containsString("name=\"twitter:card\" content=\"summary_large_image\"")))
                .andExpect(content().string(containsString("name=\"twitter:image:alt\" content=\"Dallas backflow reports | SwiftComply | BackflowVerdict\"")))
                .andExpect(content().string(containsString("gtag/js?id=G\\-TEST123")))
                .andExpect(content().string(containsString("src=\"/verdict.js?v=20261012\"")));
    }

    @Test
    void previewHostsStayOutOfDiscoveryFiles() throws Exception {
        mockMvc.perform(get("/robots.txt").header("Host", "review.backflow.test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Disallow: /")))
                .andExpect(content().string(not(containsString("Sitemap:"))));

        mockMvc.perform(get("/sitemap.xml").header("Host", "review.backflow.test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<urlset")))
                .andExpect(content().string(not(containsString("<url><loc>"))))
                .andExpect(content().string(not(containsString("/states/texas/backflow-testing"))));

        mockMvc.perform(get("/sitemap-index.xml").header("Host", "review.backflow.test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<sitemapindex")))
                .andExpect(content().string(not(containsString("<sitemap><loc>"))))
                .andExpect(content().string(not(containsString("/sitemap.xml"))));
    }

    @Test
    void faviconRouteRedirectsToSvg() throws Exception {
        mockMvc.perform(get("/favicon.ico"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/favicon.svg"));
    }

    @Test
    void utilityPageLoadsFromJson() throws Exception {
        mockMvc.perform(get("/utilities/texas/grand-prairie-water-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Grand Prairie utility backflow testing requirements")))
                .andExpect(content().string(containsString("Fast answer")))
                .andExpect(content().string(containsString("Who, when, and what device?")))
                .andExpect(content().string(containsString("Choose the task on your notice")))
                .andExpect(content().string(containsString("The device failed")))
                .andExpect(content().string(containsString("Submit or confirm the report")))
                .andExpect(content().string(containsString("Who can produce an accepted result?")))
                .andExpect(content().string(containsString("Official sources")))
                .andExpect(content().string(containsString("Annual testing is required")))
                .andExpect(content().string(containsString("\"@type\":\"Service\"")))
                .andExpect(content().string(containsString("\"serviceType\":\"Backflow testing compliance guidance\"")))
                .andExpect(content().string(containsString("\"@type\":\"DefinedTermSet\"")))
                .andExpect(content().string(containsString("\"name\":\"Governing utility\"")))
                .andExpect(content().string(containsString("\"name\":\"Report route\"")))
                .andExpect(content().string(containsString("official record")))
                .andExpect(content().string(containsString("Exact workflow")))
                .andExpect(content().string(not(containsString("Office staff: create annual brief"))))
                .andExpect(content().string(not(containsString("Office staff: create failed-test brief"))))
                .andExpect(content().string(containsString("FAQPage")))
                .andExpect(content().string(containsString("BreadcrumbList")))
                .andExpect(content().string(containsString("Submission route")))
                .andExpect(content().string(containsString("Last verified")))
                .andExpect(content().string(containsString("/corrections")));

        mockMvc.perform(get("/utilities/texas/garland-water-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Garland")))
                .andExpect(content().string(containsString("10 days of the test")));

        mockMvc.perform(get("/utilities/texas/irving-cross-connections-backflow/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Irving utility backflow testing requirements")))
                .andExpect(content().string(containsString("VEPO")))
                .andExpect(content().string(containsString("within 10 days after testing")))
                .andExpect(content().string(containsString("Tester credentials, Test kit calibration forms, Envirotrax registration")));

        mockMvc.perform(get("/utilities/texas/college-station-water-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("College Station utility backflow testing requirements")))
                .andExpect(content().string(containsString("within 30 days after testing")))
                .andExpect(content().string(containsString("TCEQ-certified BPAT status, City of College Station tester registration, Fireline or general tester category when applicable")));

        mockMvc.perform(get("/utilities/arizona/phoenix-water-services/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("City of Phoenix Backflow Prevention Program")))
                .andExpect(content().string(containsString("work order")));

        mockMvc.perform(get("/utilities/california/san-diego-public-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("San Diego")))
                .andExpect(content().string(containsString("approved tester list")));

        mockMvc.perform(get("/utilities/california/riverside-public-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Riverside Public Utilities")))
                .andExpect(content().string(containsString("accepted reports")));

        mockMvc.perform(get("/utilities/california/roseville-water-utility/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Roseville")))
                .andExpect(content().string(containsString("30 days")));

        mockMvc.perform(get("/utilities/california/san-jose-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("San Jose Water")))
                .andExpect(content().string(containsString("fire services")));

        mockMvc.perform(get("/utilities/colorado/denver-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Denver Water")))
                .andExpect(content().string(containsString("$250 penalty")));

        mockMvc.perform(get("/utilities/colorado/fort-collins-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fort Collins Utilities")))
                .andExpect(content().string(containsString("48 hours of installation")));

        mockMvc.perform(get("/utilities/colorado/greeley-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Greeley")))
                .andExpect(content().string(containsString("Spry Backflow")));

        mockMvc.perform(get("/utilities/colorado/aurora-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SpryBackflow")))
                .andExpect(content().string(containsString("Report packet")))
                .andExpect(content().string(containsString("annual due-date clue")))
                .andExpect(content().string(containsString("SpryBackflow online result submission")));

        mockMvc.perform(get("/utilities/colorado/westminster-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Westminster")))
                .andExpect(content().string(containsString("domestic, irrigation, and fire line services")));

        mockMvc.perform(get("/utilities/florida/tampa-water-department/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tampa")))
                .andExpect(content().string(containsString("seven calendar days")))
                .andExpect(content().string(containsString("Which backflow reporting portal does")));

        mockMvc.perform(get("/utilities/florida/fort-lauderdale-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fort Lauderdale")))
                .andExpect(content().string(containsString("$250 fine")));

        mockMvc.perform(get("/utilities/florida/west-palm-beach-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("West Palm Beach")))
                .andExpect(content().string(containsString("approved contractors list")));

        mockMvc.perform(get("/utilities/florida/palm-beach-county-water-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Palm Beach County Water Utilities")))
                .andExpect(content().string(containsString("compliance workflow")));

        mockMvc.perform(get("/utilities/arizona/tempe-backflow-prevention/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tempe")))
                .andExpect(content().string(containsString("anniversary date")));

        mockMvc.perform(get("/utilities/arizona/glendale-water-services/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Glendale")))
                .andExpect(content().string(containsString("one business day")));

        mockMvc.perform(get("/utilities/arizona/avondale-water-services/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Avondale")))
                .andExpect(content().string(containsString("approved tester")));

        mockMvc.perform(get("/utilities/california/sacramento-water-quality/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sacramento")))
                .andExpect(content().string(containsString("approved tester list")));

        mockMvc.perform(get("/utilities/california/santa-clara-water-sewer-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Santa Clara")))
                .andExpect(content().string(containsString("three or more stories")));

        mockMvc.perform(get("/utilities/california/fresno-water-division/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fresno")))
                .andExpect(content().string(containsString("9,700 backflow devices")));

        mockMvc.perform(get("/utilities/california/modesto-cross-connection-control/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Modesto")))
                .andExpect(content().string(containsString("certified tester list")));

        mockMvc.perform(get("/utilities/california/sacramento-suburban-water-district/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sacramento Suburban Water District")))
                .andExpect(content().string(containsString("approved tester")));

        mockMvc.perform(get("/utilities/california/san-francisco-public-utilities-commission/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("San Francisco Public Utilities Commission")))
                .andExpect(content().string(containsString("certified tester list")));

        mockMvc.perform(get("/utilities/colorado/longmont-water-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Longmont")))
                .andExpect(content().string(containsString("91 days past due")));

        mockMvc.perform(get("/utilities/colorado/thornton-water-services/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thornton")))
                .andExpect(content().string(containsString("Backflow Solutions")));

        mockMvc.perform(get("/utilities/colorado/grand-junction-water-services/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Grand Junction")))
                .andExpect(content().string(containsString("PVBAs")));

        mockMvc.perform(get("/utilities/colorado/castle-rock-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Castle Rock Water")))
                .andExpect(content().string(containsString("Only certified testers")));

        mockMvc.perform(get("/utilities/colorado/englewood-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Englewood")))
                .andExpect(content().string(containsString("new cross-connections")));

        mockMvc.perform(get("/utilities/colorado/arvada-water/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Arvada")))
                .andExpect(content().string(containsString("July 31")));

        mockMvc.perform(get("/utilities/florida/tallahassee-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tallahassee")))
                .andExpect(content().string(containsString("biennial")));

        mockMvc.perform(get("/utilities/florida/orange-county-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Orange County Utilities")))
                .andExpect(content().string(containsString("Registered Backflow Testers and Irrigation Contractors")));

        mockMvc.perform(get("/utilities/florida/orlando-utilities-commission/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Orlando Utilities Commission")))
                .andExpect(content().string(containsString("termination of water service")));

        mockMvc.perform(get("/utilities/florida/jea-backflow-program/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("JEA Backflow Program")))
                .andExpect(content().string(containsString("$35")));

        mockMvc.perform(get("/utilities/florida/sarasota-county-public-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sarasota County Public Utilities")))
                .andExpect(content().string(containsString("hazard ID")));

        mockMvc.perform(get("/utilities/florida/manatee-county-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Manatee County Utilities")))
                .andExpect(content().string(containsString("30 days")));

        mockMvc.perform(get("/utilities/california/anaheim-cross-connection-control/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Anaheim")))
                .andExpect(content().string(containsString("Orange County Health Care Agency certified tester")))
                .andExpect(content().string(containsString("photo of the assembly during the test")));

        mockMvc.perform(get("/utilities/california/patterson-annual-test-program/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Patterson")))
                .andExpect(content().string(containsString("January")));

        mockMvc.perform(get("/utilities/colorado/aspen-cross-connection-control-program/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aspen")))
                .andExpect(content().string(containsString("BSI")));

        mockMvc.perform(get("/utilities/colorado/durango-backflow-prevention/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Durango")))
                .andExpect(content().string(containsString("within five days")));

        mockMvc.perform(get("/utilities/florida/hillsborough-county-backflow-testing/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hillsborough County")))
                .andExpect(content().string(containsString("48 hours")))
                .andExpect(content().string(containsString("test-kit calibration")));

        mockMvc.perform(get("/utilities/texas/austin-water-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("gauge serial")));

        mockMvc.perform(get("/utilities/texas/fort-worth-water-utilities/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Incomplete, missing, or inaccurate reports in VEPO")));

        mockMvc.perform(get("/utilities/florida/seminole-county-cross-connection-control-program/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Seminole County")))
                .andExpect(content().string(containsString("20 days")));

        mockMvc.perform(get("/utilities/arizona/prescott-backflow-prevention/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Prescott")))
                .andExpect(content().string(containsString("approved backflow tester")));

        mockMvc.perform(get("/utilities/arizona/prescott-valley-backflow-prevention/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Prescott Valley")))
                .andExpect(content().string(containsString("not specifically endorsed")));

        mockMvc.perform(get("/utilities/california/pasadena-water-and-power/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pasadena Water and Power")))
                .andExpect(content().string(containsString("Los Angeles County certified")));

        mockMvc.perform(get("/utilities/california/santa-rosa-backflow-prevention/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Santa Rosa")))
                .andExpect(content().string(containsString("30-day shutoff notice")));

        mockMvc.perform(get("/utilities/colorado/parker-water-and-sanitation-district/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Parker Water and Sanitation District")))
                .andExpect(content().string(containsString("10 days")));

        mockMvc.perform(get("/utilities/colorado/lafayette-backflow-compliance/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lafayette")))
                .andExpect(content().string(containsString("May 31")));

        mockMvc.perform(get("/utilities/florida/lee-county-cross-connection-control/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lee County Utilities")))
                .andExpect(content().string(containsString("customer portal")));

        mockMvc.perform(get("/utilities/florida/jupiter-backflow-prevention-details/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jupiter")))
                .andExpect(content().string(containsString("three notices")));
    }

    @Test
    void utilityPageSurfacesSourceAndSubmissionBeforeCommercialLayer() throws Exception {
        String html = mockMvc.perform(get("/utilities/texas/dallas-water-utilities/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        org.junit.jupiter.api.Assertions.assertTrue(
                html.indexOf("Evidence ledger") < html.indexOf("Commercial handoff"),
                "Source block should appear before the provider layer."
        );
        org.junit.jupiter.api.Assertions.assertTrue(
                html.indexOf("Submission route") < html.indexOf("Commercial handoff"),
                "Submission path should appear before the provider layer."
        );
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("\"@type\":\"WebPage\""));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("\"dateModified\":\"2026-06-29\""));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("\"citation\""));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("Dallas Water Utilities backflow test reports page"));
    }

    @Test
    void stateGuideAndEvergreenGuideLoad() throws Exception {
        mockMvc.perform(get("/states/texas/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Texas backflow testing requirements")))
                .andExpect(content().string(containsString("href=\"/notice-finder\">Find from notice")))
                .andExpect(content().string(containsString("href=\"#state-city-routes\">Browse city routes")))
                .andExpect(content().string(containsString("Browse 27 city routes")))
                .andExpect(content().string(containsString("Browse all 28 utility pages")))
                .andExpect(content().string(containsString("Fort Worth")))
                .andExpect(content().string(containsString("All live utilities")))
                .andExpect(content().string(containsString("Best local drops")))
                .andExpect(content().string(containsString("BreadcrumbList")));

        mockMvc.perform(get("/states/arizona/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Arizona backflow testing requirements")))
                .andExpect(content().string(containsString("Phoenix")))
                .andExpect(content().string(containsString("Representative state")));

        mockMvc.perform(get("/guides/failed-backflow-test-next-steps"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Failed backflow test next steps")))
                .andExpect(content().string(containsString("Use this guide with local utility pages")))
                .andExpect(content().string(containsString("Best next local pages")))
                .andExpect(content().string(containsString("BreadcrumbList")))
                .andExpect(content().string(containsString("/methodology#verification-code-tl")))
                .andExpect(content().string(containsString("/editorial-standards")))
                .andExpect(content().string(containsString("/corrections")));

        mockMvc.perform(get("/guides/how-we-verify-backflow-rules"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("How we verify local backflow rules")))
                .andExpect(content().string(containsString("Metro clusters where this guide matters")));

        mockMvc.perform(get("/guides/backflow-test-notice-next-steps"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backflow test notice: what to do next")))
                .andExpect(content().string(containsString("Turn the notice into the right next page")))
                .andExpect(content().string(containsString("Priority local routes")))
                .andExpect(content().string(containsString("/cities/texas/austin/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/texas/dallas/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/texas/fort-worth/annual-backflow-testing")))
                .andExpect(content().string(containsString("/utilities/colorado/aurora-water/")))
                .andExpect(content().string(containsString("/utilities/florida/hillsborough-county-backflow-testing/annual-testing")))
                .andExpect(content().string(containsString("/guides/backflow-reporting-portals")))
                .andExpect(content().string(containsString("/guides/failed-backflow-test-next-steps")))
                .andExpect(content().string(containsString("/guides/backflow-test-cost")));

        mockMvc.perform(get("/guides/backflow-reporting-portals"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backflow reporting portals")))
                .andExpect(content().string(containsString("Find my portal")))
                .andExpect(content().string(containsString("Dallas Water Utilities")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/bsi")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/swiftcomply")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/weirs")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/vepo")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/aqua")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/tokay")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/sprybackflow")))
                .andExpect(content().string(containsString("/cities/texas/austin/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/texas/dallas/submit-backflow-report")));

        mockMvc.perform(get("/guides/anniversary-date-vs-calendar-deadline"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backflow test due dates: anniversary date vs calendar deadline")))
                .andExpect(content().string(containsString("Tempe")));

        mockMvc.perform(get("/guides/county-certified-vs-utility-approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("County-certified vs utility-approved testers")))
                .andExpect(content().string(containsString("Pasadena")));

        mockMvc.perform(get("/guides/residential-vs-commercial-backflow-rules"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Residential vs commercial backflow rules")))
                .andExpect(content().string(containsString("Fort Worth")));
    }

    @Test
    void failedTestPageLoadsForUtility() throws Exception {
        mockMvc.perform(get("/utilities/texas/fort-worth-water-utilities/failed-test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fort Worth Water Backflow Program failed backflow test next steps")))
                .andExpect(content().string(containsString("Failure closeout facts")))
                .andExpect(content().string(containsString("Repair is not the closeout event")))
                .andExpect(content().string(containsString("Proof to keep")))
                .andExpect(content().string(containsString("HowTo")))
                .andExpect(content().string(containsString("What the failed notice means")))
                .andExpect(content().string(containsString("Need repair, retest, or provider coordination?")))
                .andExpect(content().string(not(containsString("Create failed-test brief"))))
                .andExpect(content().string(not(containsString("Create failed-test customer brief"))))
                .andExpect(content().string(containsString("BreadcrumbList")));
    }

    @Test
    void noticeFinderRoutesNoticeTermsToSpecificPages() throws Exception {
        mockMvc.perform(get("/notice-finder"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Turn a backflow notice into the right next page")))
                .andExpect(content().string(containsString("Euless TrackMyBackflow Hazard ID")))
                .andExpect(content().string(containsString("Austin WEIRS approved tester")))
                .andExpect(content().string(containsString("Notice clue routes")))
                .andExpect(content().string(containsString("Jump to a named portal family")))
                .andExpect(content().string(containsString("Popular notice routes")))
                .andExpect(content().string(containsString("Highest-evidence routes")))
                .andExpect(content().string(containsString("Notice FAQ")))
                .andExpect(content().string(containsString("Which portal names can the notice finder route")))
                .andExpect(content().string(containsString("WebApplication")))
                .andExpect(content().string(containsString("Backflow notice finder")))
                .andExpect(content().string(containsString("FAQPage")))
                .andExpect(content().string(containsString("/cities/texas/euless/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/california/oxnard/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/california/pleasanton/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/california/san-ramon/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/texas/irving/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/texas/fort-worth/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/colorado/aurora/backflow-reporting-portal")));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Euless TrackMyBackflow Hazard ID"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Routes for")))
                .andExpect(content().string(containsString("Best first")))
                .andExpect(content().string(containsString("If the first match is not it")))
                .andExpect(content().string(containsString("Euless backflow notice route")))
                .andExpect(content().string(containsString("/cities/texas/euless/backflow-reporting-portal")))
                .andExpect(content().string(containsString("Aqua/TrackMyBackflow")));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Austin WEIRS submit test report"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Austin backflow notice route")))
                .andExpect(content().string(containsString("href=\"/cities/texas/austin/submit-backflow-report\" aria-label=\"Open top route for Austin backflow notice route\"")))
                .andExpect(content().string(containsString("/cities/texas/austin/submit-backflow-report")))
                .andExpect(content().string(containsString("WEIRS")));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Oxnard Tokay approved tester"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Oxnard backflow notice route")))
                .andExpect(content().string(containsString("href=\"/cities/california/oxnard/approved-backflow-testers\" aria-label=\"Open top route for Oxnard backflow notice route\"")))
                .andExpect(content().string(containsString("/cities/california/oxnard/approved-backflow-testers")))
                .andExpect(content().string(containsString("Tokay WebTest")));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Aurora SpryBackflow"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aurora backflow notice route")))
                .andExpect(content().string(containsString("/cities/colorado/aurora/backflow-reporting-portal")))
                .andExpect(content().string(containsString("SpryBackflow")));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Dallas failed backflow retest"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas backflow notice route")))
                .andExpect(content().string(containsString("/cities/texas/dallas/failed-backflow-test")));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Dallas SwiftComply annual notice"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas backflow notice route")))
                .andExpect(content().string(containsString("Your likely next steps")))
                .andExpect(content().string(containsString("Schedule required testing")))
                .andExpect(content().string(containsString("Where to submit")))
                .andExpect(content().string(containsString("Who can test it")))
                .andExpect(content().string(containsString("href=\"/cities/texas/dallas/annual-backflow-testing\" aria-label=\"Open top route for Dallas backflow notice route\"")))
                .andExpect(content().string(containsString("/cities/texas/dallas/annual-backflow-testing")))
                .andExpect(content().string(containsString("Show all matched routes")));
    }

    @Test
    void noticeFinderTopRouteMatchesHighIntentQueryMatrix() throws Exception {
        String[][] cases = {
                {"Dallas SwiftComply annual notice", "/cities/texas/dallas/annual-backflow-testing"},
                {"Dallas SwiftComply submit report", "/cities/texas/dallas/submit-backflow-report"},
                {"Dallas failed backflow retest", "/cities/texas/dallas/failed-backflow-test"},
                {"Dallas irrigation backflow testing", "/cities/texas/dallas/irrigation-backflow-testing"},
                {"Dallas fire line backflow testing", "/cities/texas/dallas/fire-line-backflow-testing"},
                {"Austin WEIRS submit test report", "/cities/texas/austin/submit-backflow-report"},
                {"Austin WEIRS approved tester", "/cities/texas/austin/approved-backflow-testers"},
                {"Austin annual backflow notice", "/cities/texas/austin/annual-backflow-testing"},
                {"Euless TrackMyBackflow Hazard ID", "/cities/texas/euless/backflow-reporting-portal"},
                {"Euless submit backflow report", "/cities/texas/euless/submit-backflow-report"},
                {"Fort Worth Envirotrax submit report", "/cities/texas/fort-worth/submit-backflow-report"},
                {"Fort Worth annual backflow testing", "/cities/texas/fort-worth/annual-backflow-testing"},
                {"Fort Worth failed backflow test", "/cities/texas/fort-worth/failed-backflow-test"},
                {"Irving Envirotrax failed test", "/cities/texas/irving/failed-backflow-test"},
                {"Irving Envirotrax submit report", "/cities/texas/irving/submit-backflow-report"},
                {"Oxnard Tokay approved tester", "/cities/california/oxnard/approved-backflow-testers"},
                {"Oxnard Tokay submit report", "/cities/california/oxnard/submit-backflow-report"},
                {"Anaheim SwiftComply approved tester", "/cities/california/anaheim/approved-backflow-testers"},
                {"Anaheim SwiftComply annual notice", "/cities/california/anaheim/annual-backflow-testing"},
                {"Aurora SpryBackflow", "/cities/colorado/aurora/backflow-reporting-portal"},
                {"Aurora SpryBackflow submit report", "/cities/colorado/aurora/submit-backflow-report"},
                {"Aurora fire line backflow testing", "/cities/colorado/aurora/backflow-testing"},
                {"Longmont SwiftComply submit report", "/cities/colorado/longmont/submit-backflow-report"},
                {"Buena Park Aqua Hazard ID", "/cities/california/buena-park/backflow-reporting-portal"},
                {"Pleasanton Aqua approved tester", "/cities/california/pleasanton/approved-backflow-testers"},
                {"Phoenix approved backflow tester", "/cities/arizona/phoenix/approved-backflow-testers"},
                {"Tempe annual backflow notice", "/cities/arizona/tempe/annual-backflow-testing"},
                {"Tampa annual backflow testing", "/cities/florida/tampa/annual-backflow-testing"},
                {"Fort Lauderdale failed backflow test", "/cities/florida/fort-lauderdale/failed-backflow-test"},
                {"Seminole County approved backflow tester", "/utilities/florida/seminole-county-cross-connection-control-program/approved-testers"}
        };

        for (String[] item : cases) {
            assertNoticeFinderTopRoute(item[0], item[1]);
        }
    }

    @Test
    void annualTestingAndFocusPagesLoadWhenConfigured() throws Exception {
        mockMvc.perform(get("/utilities/texas/dallas-water-utilities/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas Water Utilities Backflow Prevention Program annual backflow testing")))
                .andExpect(content().string(containsString("SwiftComply")))
                .andExpect(content().string(containsString("Procedure facts")))
                .andExpect(content().string(containsString("What has to line up before this item is closed")))
                .andExpect(content().string(containsString("Proof to keep")))
                .andExpect(content().string(containsString("HowTo")))
                .andExpect(content().string(containsString("source=/utilities/texas/dallas-water-utilities/annual-testing")))
                .andExpect(content().string(containsString("State compliance layer")))
                .andExpect(content().string(not(containsString("Office staff: create annual brief"))))
                .andExpect(content().string(not(containsString("Create annual customer brief"))))
                .andExpect(content().string(containsString("BreadcrumbList")))
                .andExpect(content().string(containsString("\"@type\":\"WebPage\"")))
                .andExpect(content().string(containsString("\"dateModified\":\"2026-06-29\"")))
                .andExpect(content().string(containsString("\"item\":{\"@id\":\"https://backflowpath.com/\"")))
                .andExpect(content().string(containsString("\"name\":\"Dallas Water Utilities Backflow Prevention Program\"")));

        mockMvc.perform(get("/utilities/texas/lewisville-water-utilities/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lewisville")))
                .andExpect(content().string(containsString("BSI Online")));

        mockMvc.perform(get("/utilities/texas/college-station-water-utilities/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fire line backflow rules")))
                .andExpect(content().string(containsString("fireline testers")))
                .andExpect(content().string(containsString("FAQPage")));

        mockMvc.perform(get("/utilities/arizona/tucson-water/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reclaimed water")));

        mockMvc.perform(get("/utilities/arizona/mesa-water-resources/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fire contractors")));

        mockMvc.perform(get("/utilities/california/san-diego-public-utilities/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fire protection")));

        mockMvc.perform(get("/utilities/california/san-jose-water/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("licensed Cross Connection Specialists")));

        mockMvc.perform(get("/utilities/california/roseville-water-utility/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fire sprinklers")));

        mockMvc.perform(get("/utilities/california/san-francisco-public-utilities-commission/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("authority-first list")));

        mockMvc.perform(get("/utilities/colorado/denver-water/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("May to September")));

        mockMvc.perform(get("/utilities/colorado/fort-collins-utilities/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pressure vacuum breakers")));

        mockMvc.perform(get("/utilities/colorado/arvada-water/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("July 31")));

        mockMvc.perform(get("/utilities/florida/jea-backflow-program/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("double checks")));

        mockMvc.perform(get("/utilities/florida/sarasota-county-public-utilities/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fire protection contractors")));

        mockMvc.perform(get("/utilities/florida/manatee-county-utilities/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("30 days")));

        mockMvc.perform(get("/utilities/colorado/greeley-water/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Spry Backflow")));

        mockMvc.perform(get("/utilities/colorado/westminster-water/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fire line services are publicly listed")));

        mockMvc.perform(get("/utilities/florida/broward-county-water-and-wastewater-services/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fire-service trained and qualified technician")));

        mockMvc.perform(get("/utilities/florida/tampa-water-department/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("seven calendar days")));

        mockMvc.perform(get("/utilities/florida/fort-lauderdale-water/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("$250 fine")));

        mockMvc.perform(get("/utilities/florida/west-palm-beach-water/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("approved for fire line work")));

        mockMvc.perform(get("/utilities/florida/palm-beach-county-water-utilities/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("county compliance workflow")));

        mockMvc.perform(get("/utilities/arizona/tempe-backflow-prevention/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("45 days before the due date")));

        mockMvc.perform(get("/utilities/arizona/glendale-water-services/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hydrant meters must have an RP assembly")));

        mockMvc.perform(get("/utilities/arizona/avondale-water-services/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("double check valve assembly")));

        mockMvc.perform(get("/utilities/california/santa-clara-water-sewer-utilities/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("residential fire sprinkler systems")));

        mockMvc.perform(get("/utilities/california/fresno-water-division/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("9,700 devices")));

        mockMvc.perform(get("/utilities/colorado/longmont-water-utilities/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("two-year replacement timeline")));

        mockMvc.perform(get("/utilities/colorado/thornton-water-services/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backflow Solutions")));

        mockMvc.perform(get("/utilities/colorado/grand-junction-water-services/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("12 inches above")));

        mockMvc.perform(get("/utilities/florida/tallahassee-utilities/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("one-time fee")));

        mockMvc.perform(get("/utilities/florida/orange-county-utilities/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("reclaimed-water")));

        mockMvc.perform(get("/utilities/florida/orlando-utilities-commission/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("25 feet of the point of service")));

        mockMvc.perform(get("/utilities/colorado/aspen-cross-connection-control-program/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("double check backflow preventer")));

        mockMvc.perform(get("/utilities/colorado/durango-backflow-prevention/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("fertilizer injection")));

        mockMvc.perform(get("/utilities/florida/seminole-county-cross-connection-control-program/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("residential irrigation meter")));

        mockMvc.perform(get("/utilities/florida/hillsborough-county-backflow-testing/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("registered Hillsborough County certified tester")));

        mockMvc.perform(get("/utilities/arizona/prescott-backflow-prevention/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fire-protection assemblies")));

        mockMvc.perform(get("/utilities/arizona/prescott-valley-backflow-prevention/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("alternate-water setup")));

        mockMvc.perform(get("/utilities/california/pasadena-water-and-power/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fire services")));

        mockMvc.perform(get("/utilities/california/santa-rosa-backflow-prevention/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("30 days of the due date")));

        mockMvc.perform(get("/utilities/colorado/parker-water-and-sanitation-district/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("10 days")));

        mockMvc.perform(get("/utilities/colorado/lafayette-backflow-compliance/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("May 31")));

        mockMvc.perform(get("/utilities/florida/lee-county-cross-connection-control/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("county portal")));

        mockMvc.perform(get("/utilities/florida/jupiter-backflow-prevention-details/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("30 days of the due date")));
    }

    @Test
    void remainingPilotFocusPagesLoadWithStructuredContent() throws Exception {
        mockMvc.perform(get("/utilities/texas/arlington-water-utilities/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("approved fire line contractor")));

        mockMvc.perform(get("/utilities/texas/sugar-land-water-utilities/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("same date every month")));

        mockMvc.perform(get("/utilities/texas/san-antonio-water-system/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("annual irrigation checkup")));

        mockMvc.perform(get("/utilities/texas/mckinney-water-utilities/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CSS")));

        mockMvc.perform(get("/utilities/texas/leander-water-utilities/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("grandfathered")));

        mockMvc.perform(get("/utilities/texas/garland-water-utilities/irrigation"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("rain sensor")));

        mockMvc.perform(get("/utilities/texas/mesquite-water-utilities/fire-line"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("stainless-steel RP assembly")));

        mockMvc.perform(get("/utilities/texas/talty-special-utility-district/annual-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("May 1 or November 1")));
    }

    @Test
    void approvedTesterPageRequiresOfficialList() throws Exception {
        mockMvc.perform(get("/utilities/texas/grand-prairie-water-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Authority list")));

        mockMvc.perform(get("/utilities/texas/round-rock-water-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Smart Earth Backflow Testing")))
                .andExpect(content().string(containsString("Official list entry")));

        mockMvc.perform(get("/utilities/texas/college-station-water-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aqua Backflow Group LLC")));

        mockMvc.perform(get("/utilities/texas/garland-water-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Polk Mechanical")));

        mockMvc.perform(get("/utilities/texas/mesquite-water-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("All Test Service Solutions")));

        mockMvc.perform(get("/utilities/texas/talty-special-utility-district/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Action Sprinkler Repair")));

        mockMvc.perform(get("/utilities/arizona/phoenix-water-services/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Western Backflow Testing LLC")));

        mockMvc.perform(get("/utilities/arizona/tucson-water/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tucson Backflow Testing")));

        mockMvc.perform(get("/utilities/arizona/mesa-water-resources/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Next Protection")));

        mockMvc.perform(get("/utilities/arizona/chandler-water-quality/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("4 Peaks Fire Protection")));

        mockMvc.perform(get("/utilities/arizona/tempe-backflow-prevention/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Servworx Plumbing")));

        mockMvc.perform(get("/utilities/arizona/glendale-water-services/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backflow Prevention Device Inc")));

        mockMvc.perform(get("/utilities/arizona/avondale-water-services/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Affordable Fire")));

        mockMvc.perform(get("/utilities/arizona/prescott-backflow-prevention/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Arizona Backflow Care LLC")));

        mockMvc.perform(get("/utilities/arizona/scottsdale-water/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("JAZ Backflow Prevention")))
                .andExpect(content().string(containsString("Western Backflow Testing LLC")));

        mockMvc.perform(get("/utilities/california/san-diego-public-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bernard Clarke")));

        mockMvc.perform(get("/utilities/california/irvine-ranch-water-district/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("American Backflow Services")))
                .andExpect(content().string(containsString("BAVCO")));

        mockMvc.perform(get("/utilities/california/riverside-public-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hovey Rooter Service")));

        mockMvc.perform(get("/utilities/california/sacramento-water-quality/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Perkins Backflow Testing")));

        mockMvc.perform(get("/utilities/california/san-francisco-public-utilities-commission/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("415 Backflow Testing")));

        mockMvc.perform(get("/utilities/california/anaheim-cross-connection-control/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Accurate Backflow Testing &amp; Valve Repair")));

        mockMvc.perform(get("/utilities/california/patterson-annual-test-program/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Same Day Backflow")));

        mockMvc.perform(get("/utilities/california/santa-rosa-backflow-prevention/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ABP Backflow Inc.")));

        mockMvc.perform(get("/utilities/colorado/fort-collins-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fort Collins Backflow Service")));

        mockMvc.perform(get("/utilities/colorado/greeley-water/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("AJ's Backflow Testing")));

        mockMvc.perform(get("/utilities/colorado/castle-rock-water/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Baker Backflow Testing")));

        mockMvc.perform(get("/utilities/colorado/arvada-water/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("J AND M BACKFLOW TESTING")));

        mockMvc.perform(get("/utilities/colorado/aspen-cross-connection-control-program/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Atlas Backflow")));

        mockMvc.perform(get("/utilities/colorado/durango-backflow-prevention/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No local official entries are cached yet")));

        mockMvc.perform(get("/utilities/florida/west-palm-beach-water/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("A1 Teddy Feldman Plumbing Co.")));

        mockMvc.perform(get("/utilities/florida/tallahassee-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No local official entries are cached yet")));

        mockMvc.perform(get("/utilities/florida/orange-county-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No local official entries are cached yet")));

        mockMvc.perform(get("/utilities/florida/jea-backflow-program/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bob's Backflow")));

        mockMvc.perform(get("/utilities/florida/sarasota-county-public-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ADVANCED PLUMBING SOLUTIONS")));

        mockMvc.perform(get("/utilities/florida/manatee-county-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GREEN COAST BACKFLOWS, INC")));

        mockMvc.perform(get("/utilities/florida/hillsborough-county-backflow-testing/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No local official entries are cached yet")));

        mockMvc.perform(get("/utilities/florida/seminole-county-cross-connection-control-program/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Brad's Backflow Service")));

        mockMvc.perform(get("/utilities/texas/arlington-water-utilities/approved-testers"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/utilities/texas/mckinney-water-utilities/approved-testers"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/utilities/texas/austin-water-utilities/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("WATERCREST BACKFLOW")));

        mockMvc.perform(get("/utilities/california/modesto-cross-connection-control/approved-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aldrich Backflow Services")));
    }

    @Test
    void directoryOnlyTesterPagesLoadWhenInventoryExists() throws Exception {
        mockMvc.perform(get("/utilities/arizona/prescott-valley-backflow-prevention/find-a-tester"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Service 1st Fire Protection")))
                .andExpect(content().string(containsString("Non-official directory")));

        mockMvc.perform(get("/utilities/california/pasadena-water-and-power/find-a-tester"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BAVCO")))
                .andExpect(content().string(containsString("County-certified tester directory entry")));
    }

    @Test
    void findATesterPageStaysHiddenWithoutPublicProviderInventory() throws Exception {
        mockMvc.perform(get("/utilities/texas/arlington-water-utilities/find-a-tester"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cityAliasPagesRenderIndexableRoutesExceptNoindexBridges() throws Exception {
        mockMvc.perform(get("/cities/texas/grand-prairie/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Grand Prairie backflow testing routes through")))
                .andExpect(content().string(containsString("Before scheduling in Grand Prairie")))
                .andExpect(content().string(containsString("Notice or device clue")))
                .andExpect(content().string(containsString("Acceptance rule")))
                .andExpect(content().string(containsString("Owner vs tester")))
                .andExpect(content().string(containsString("index,follow")))
                .andExpect(content().string(not(containsString("noindex,follow"))));

        mockMvc.perform(get("/cities/texas/arlington/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/html")))
                .andExpect(content().string(containsString("noindex,follow")));

        mockMvc.perform(get("/cities/california/sacramento/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sacramento backflow testing routes through")))
                .andExpect(content().string(containsString("approved backflow testers")));

        mockMvc.perform(get("/cities/colorado/longmont/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Longmont backflow testing routes through")));

        mockMvc.perform(get("/cities/florida/orlando/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Orlando backflow testing routes through")));

        mockMvc.perform(get("/cities/california/san-francisco/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("San Francisco backflow testing routes through")));

        mockMvc.perform(get("/cities/colorado/castle-rock/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Castle Rock backflow testing routes through")));

        mockMvc.perform(get("/cities/florida/jacksonville/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jacksonville backflow testing routes through")));

        mockMvc.perform(get("/cities/california/anaheim/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Anaheim backflow testing routes through")));

        mockMvc.perform(get("/cities/colorado/aspen/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aspen backflow testing routes through")));

        mockMvc.perform(get("/cities/arizona/prescott/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Prescott backflow testing routes through")));

        mockMvc.perform(get("/cities/california/pasadena/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pasadena backflow testing routes through")));

        mockMvc.perform(get("/cities/colorado/parker/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Parker backflow testing routes through")))
                .andExpect(content().string(containsString("reporting portal")));

        mockMvc.perform(get("/cities/texas/irving/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Irving backflow testing requirements")))
                .andExpect(content().string(containsString("within 10 days of the test date")))
                .andExpect(content().string(containsString("tester credentials, test kit calibration forms")));

        mockMvc.perform(get("/cities/florida/fort-myers/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("noindex,follow")));

        mockMvc.perform(get("/cities/florida/jupiter/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jupiter backflow testing routes through")));

        mockMvc.perform(get("/cities/texas/austin/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("City intent map")))
                .andExpect(content().string(containsString("href=\"/cities/texas/austin/backflow-reporting-portal\"")))
                .andExpect(content().string(containsString("href=\"/cities/texas/austin/submit-backflow-report\"")))
                .andExpect(content().string(containsString("href=\"/cities/texas/austin/approved-backflow-testers\"")));
    }

    @Test
    void cityIntentPagesRenderOnlyWhenSupportedByUtilityEvidence() throws Exception {
        mockMvc.perform(get("/cities/texas/dallas/annual-backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas annual backflow testing")))
                .andExpect(content().string(containsString("Open annual testing workflow")))
                .andExpect(content().string(containsString("SwiftComply")))
                .andExpect(content().string(containsString("Notice-to-closeout map")))
                .andExpect(content().string(containsString("Source-backed procedure before the record is treated as closed")))
                .andExpect(content().string(containsString("Proof to keep")))
                .andExpect(content().string(containsString("HowTo")));

        mockMvc.perform(get("/cities/texas/dallas/backflow-reporting-portal"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas SwiftComply backflow reporting portal")))
                .andExpect(content().string(containsString("SwiftComply")))
                .andExpect(content().string(containsString("Notice or device clue")))
                .andExpect(content().string(containsString("Acceptance rule")))
                .andExpect(content().string(containsString("Submission route")))
                .andExpect(content().string(containsString("Failure branch")))
                .andExpect(content().string(containsString("HowTo")))
                .andExpect(content().string(containsString("Use the governing utility workflow")))
                .andExpect(content().string(containsString("City FAQ")))
                .andExpect(content().string(containsString("Which backflow reporting portal should Dallas use")))
                .andExpect(content().string(containsString("FAQPage")));

        mockMvc.perform(get("/cities/texas/dallas/submit-backflow-report"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Submit Dallas SwiftComply backflow test reports")))
                .andExpect(content().string(containsString("Submission packet")))
                .andExpect(content().string(containsString("What the report needs before it can count")))
                .andExpect(content().string(containsString("Keep acceptance proof")))
                .andExpect(content().string(containsString("HowTo")))
                .andExpect(content().string(containsString("\"@type\":\"WebPage\"")))
                .andExpect(content().string(containsString("\"@type\":\"Service\"")))
                .andExpect(content().string(containsString("\"@type\":\"DefinedTermSet\"")))
                .andExpect(content().string(containsString("\"citation\"")))
                .andExpect(content().string(containsString("\"name\":\"Match the utility notice to the service address, device or assembly\"")))
                .andExpect(content().string(containsString("\"name\":\"File the result through the stored submission path: Dallas Water\"")))
                .andExpect(content().string(containsString("How do I submit a backflow test report for Dallas")))
                .andExpect(content().string(containsString("proof of submission")))
                .andExpect(content().string(containsString("FAQPage")));

        mockMvc.perform(get("/cities/texas/austin/submit-backflow-report"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Submit Austin WEIRS backflow test reports")))
                .andExpect(content().string(not(containsString("How to submit a Austin"))))
                .andExpect(content().string(containsString("How to submit a backflow test report in Austin")))
                .andExpect(content().string(containsString("WEIRS")))
                .andExpect(content().string(containsString("WEIRS database")))
                .andExpect(content().string(containsString("Report due within 5 days after testing")))
                .andExpect(content().string(containsString("TCEQ BPAT license")));

        mockMvc.perform(get("/cities/texas/dallas/failed-backflow-test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas failed backflow test")))
                .andExpect(content().string(containsString("repair, retest")))
                .andExpect(content().string(containsString("Notice-to-closeout map")))
                .andExpect(content().string(containsString("HowTo")));

        mockMvc.perform(get("/cities/texas/dallas/irrigation-backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas irrigation backflow testing")));

        mockMvc.perform(get("/cities/texas/dallas/fire-line-backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas fire-line backflow testing")));

        mockMvc.perform(get("/cities/arizona/queen-creek/approved-backflow-testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Queen Creek approved backflow testers")))
                .andExpect(content().string(containsString("Open Queen Creek contractor information")));

        mockMvc.perform(get("/cities/texas/fort-worth/backflow-reporting-portal"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fort Worth VEPO/Envirotrax backflow reporting portal")))
                .andExpect(content().string(containsString("VEPO")))
                .andExpect(content().string(containsString("Envirotrax")));

        mockMvc.perform(get("/cities/texas/euless/backflow-reporting-portal"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Euless Aqua/TrackMyBackflow backflow reporting portal")))
                .andExpect(content().string(containsString("TrackMyBackflow")));

        mockMvc.perform(get("/cities/california/oxnard/backflow-reporting-portal"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Oxnard Tokay WebTest backflow reporting portal")))
                .andExpect(content().string(containsString("Tokay")));

        mockMvc.perform(get("/cities/colorado/aurora/backflow-reporting-portal"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aurora SpryBackflow backflow reporting portal")))
                .andExpect(content().string(containsString("SpryBackflow")));

        mockMvc.perform(get("/cities/texas/dallas/approved-backflow-testers"))
                .andExpect(status().isNotFound());
    }

    @Test
    void queenCreekPortalRedirectsToTheConsolidatedReportGuide() throws Exception {
        String legacy = "/cities/arizona/queen-creek/backflow-reporting-portal";
        String destination = "/cities/arizona/queen-creek/submit-backflow-report";

        mockMvc.perform(get(legacy))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl(destination));

        mockMvc.perform(get(legacy + "/?utm_source=partner"))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl(destination + "?utm_source=partner"));

        mockMvc.perform(get(destination))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<link rel=\"canonical\" href=\"https://backflowpath.com" + destination + "\">")))
                .andExpect(content().string(containsString("href=\"https://app.bsionlinetracking.com/app/login/\"")))
                .andExpect(content().string(containsString("Customer Confirmation Number (CCN)")))
                .andExpect(content().string(containsString("$14.95")))
                .andExpect(content().string(containsString("previously unknown assembly")));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Queen Creek BSI reporting portal"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"" + destination + "\" aria-label=\"Open top route for Queen Creek backflow notice route\"")))
                .andExpect(content().string(not(containsString(legacy))));

        mockMvc.perform(get("/cities/arizona/queen-creek/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"" + destination + "\">Portal and submission steps")))
                .andExpect(content().string(not(containsString(legacy))));

        mockMvc.perform(get("/backflow-reporting-portals/bsi"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(destination)))
                .andExpect(content().string(not(containsString(legacy))));

        mockMvc.perform(get("/cities/california/anaheim/backflow-reporting-portal"))
                .andExpect(status().isOk());
    }

    @Test
    void queenCreekSitemapsListTheConsolidatedReportGuideOnly() throws Exception {
        String legacy = "/cities/arizona/queen-creek/backflow-reporting-portal";
        String destination = "/cities/arizona/queen-creek/submit-backflow-report";
        for (String sitemap : List.of("/sitemap.xml", "/sitemaps/city-intents.xml", "/sitemap-priority.xml")) {
            mockMvc.perform(get(sitemap))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(destination)))
                    .andExpect(content().string(not(containsString(legacy))));
        }
    }

    @Test
    void sitemapAndRobotsExposeCoreRoutes() throws Exception {
        mockMvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/xml")))
                .andExpect(content().string(containsString("/about")))
                .andExpect(content().string(containsString("/methodology")))
                .andExpect(content().string(containsString("/editorial-standards")))
                .andExpect(content().string(containsString("/corrections")))
                .andExpect(content().string(containsString("/contact")))
                .andExpect(content().string(containsString("/claim-listing")))
                .andExpect(content().string(containsString("/notice-finder")))
                .andExpect(content().string(containsString("/submit-backflow-report")))
                .andExpect(content().string(containsString("/official-backflow-tester-lists")))
                .andExpect(content().string(containsString("/states/texas/approved-backflow-testers")))
                .andExpect(content().string(containsString("/backflow-reporting-portals")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/bsi")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/weirs")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/swiftcomply")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/vepo")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/aqua")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/tokay")))
                .andExpect(content().string(containsString("/backflow-reporting-portals/sprybackflow")))
                .andExpect(content().string(containsString("/cities/colorado/aurora/backflow-testing")))
                .andExpect(content().string(containsString("/cities/colorado/aurora/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/colorado/parker/backflow-testing")))
                .andExpect(content().string(containsString("/cities/california/irvine/backflow-testing")))
                .andExpect(content().string(containsString("/cities/texas/dallas/annual-backflow-testing")))
                .andExpect(content().string(containsString("/cities/texas/dallas/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/texas/dallas/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/texas/dallas/failed-backflow-test")))
                .andExpect(content().string(containsString("/cities/texas/dallas/irrigation-backflow-testing")))
                .andExpect(content().string(containsString("/cities/texas/dallas/fire-line-backflow-testing")))
                .andExpect(content().string(containsString("/cities/texas/fort-worth/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/texas/fort-worth/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/texas/euless/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/texas/euless/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/california/oxnard/backflow-reporting-portal")))
                .andExpect(content().string(containsString("/cities/california/oxnard/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/arizona/queen-creek/approved-backflow-testers")))
                .andExpect(content().string(not(containsString("/cities/texas/arlington/backflow-testing"))))
                .andExpect(content().string(not(containsString("/cities/texas/arlington/annual-backflow-testing"))))
                .andExpect(content().string(containsString("/states/texas/backflow-testing")))
                .andExpect(content().string(containsString("/states/arizona/backflow-testing")))
                .andExpect(content().string(containsString("/states/california/backflow-testing")))
                .andExpect(content().string(containsString("/states/colorado/backflow-testing")))
                .andExpect(content().string(containsString("/states/florida/backflow-testing")))
                .andExpect(content().string(containsString("/guides/backflow-test-cost")))
                .andExpect(content().string(containsString("/guides/backflow-test-notice-next-steps")))
                .andExpect(content().string(containsString("/guides/backflow-reporting-portals")))
                .andExpect(content().string(containsString("/guides/anniversary-date-vs-calendar-deadline")))
                .andExpect(content().string(containsString("/guides/county-certified-vs-utility-approved-testers")))
                .andExpect(content().string(containsString("/guides/residential-vs-commercial-backflow-rules")))
                .andExpect(content().string(containsString("/utilities/texas/dallas-water-utilities/annual-testing")))
                .andExpect(content().string(containsString("/utilities/arizona/phoenix-water-services/approved-testers")))
                .andExpect(content().string(containsString("/utilities/california/riverside-public-utilities/approved-testers")))
                .andExpect(content().string(containsString("/utilities/california/sacramento-water-quality/approved-testers")))
                .andExpect(content().string(containsString("/utilities/california/san-francisco-public-utilities-commission/approved-testers")))
                .andExpect(content().string(containsString("/utilities/california/modesto-cross-connection-control/annual-testing")))
                .andExpect(content().string(containsString("/utilities/california/santa-clara-water-sewer-utilities/fire-line")))
                .andExpect(content().string(containsString("/utilities/california/san-diego-public-utilities/fire-line")))
                .andExpect(content().string(containsString("/utilities/colorado/fort-collins-utilities/approved-testers")))
                .andExpect(content().string(containsString("/utilities/colorado/castle-rock-water/approved-testers")))
                .andExpect(content().string(containsString("/utilities/colorado/arvada-water/annual-testing")))
                .andExpect(content().string(containsString("/utilities/colorado/longmont-water-utilities/irrigation")))
                .andExpect(content().string(containsString("/utilities/colorado/denver-water/irrigation")))
                .andExpect(content().string(containsString("/utilities/colorado/grand-junction-water-services/irrigation")))
                .andExpect(content().string(containsString("/utilities/florida/fort-lauderdale-water/annual-testing")))
                .andExpect(content().string(containsString("/utilities/florida/jea-backflow-program/approved-testers")))
                .andExpect(content().string(containsString("/utilities/florida/manatee-county-utilities/annual-testing")))
                .andExpect(content().string(containsString("/utilities/florida/sarasota-county-public-utilities/fire-line")))
                .andExpect(content().string(containsString("/utilities/florida/tallahassee-utilities/annual-testing")))
                .andExpect(content().string(containsString("/utilities/florida/orange-county-utilities/approved-testers")))
                .andExpect(content().string(containsString("/utilities/florida/orlando-utilities-commission/fire-line")))
                .andExpect(content().string(containsString("/utilities/florida/west-palm-beach-water/fire-line")))
                .andExpect(content().string(containsString("/utilities/florida/tampa-water-department/annual-testing")))
                .andExpect(content().string(containsString("/utilities/california/anaheim-cross-connection-control/approved-testers")))
                .andExpect(content().string(containsString("/utilities/california/patterson-annual-test-program/approved-testers")))
                .andExpect(content().string(containsString("/utilities/colorado/aspen-cross-connection-control-program/fire-line")))
                .andExpect(content().string(containsString("/utilities/colorado/durango-backflow-prevention/irrigation")))
                .andExpect(content().string(containsString("/utilities/florida/hillsborough-county-backflow-testing/annual-testing")))
                .andExpect(content().string(containsString("/utilities/florida/seminole-county-cross-connection-control-program/approved-testers")))
                .andExpect(content().string(containsString("/utilities/arizona/prescott-backflow-prevention/approved-testers")))
                .andExpect(content().string(containsString("/utilities/arizona/prescott-valley-backflow-prevention/find-a-tester")))
                .andExpect(content().string(containsString("/utilities/california/pasadena-water-and-power/find-a-tester")))
                .andExpect(content().string(containsString("/utilities/california/santa-rosa-backflow-prevention/approved-testers")))
                .andExpect(content().string(containsString("/utilities/colorado/parker-water-and-sanitation-district/fire-line")))
                .andExpect(content().string(containsString("/utilities/colorado/lafayette-backflow-compliance/irrigation")))
                .andExpect(content().string(containsString("/utilities/florida/lee-county-cross-connection-control/annual-testing")))
                .andExpect(content().string(containsString("/utilities/florida/jupiter-backflow-prevention-details/annual-testing")))
                .andExpect(content().string(containsString("/metros/arizona/phoenix-metro/backflow-testing")))
                .andExpect(content().string(containsString("/metros/arizona/northern-arizona-water-belt/backflow-testing")))
                .andExpect(content().string(containsString("/metros/florida/greater-orlando/backflow-testing")))
                .andExpect(content().string(containsString("/metros/florida/southwest-florida-water-utilities/backflow-testing")))
                .andExpect(content().string(containsString("/providers/phoenix-western-backflow/")))
                .andExpect(content().string(containsString("/providers/seminole-brads-backflow/")))
                .andExpect(content().string(containsString("/providers/prescott-arizona-backflow-care/")))
                .andExpect(content().string(containsString("/providers/santa-rosa-abp-backflow/")))
                .andExpect(content().string(containsString("/utilities/arizona/tempe-backflow-prevention/approved-testers")))
                .andExpect(content().string(containsString("/utilities/arizona/glendale-water-services/fire-line")))
                .andExpect(content().string(containsString("/utilities/texas/lewisville-water-utilities/irrigation")))
                .andExpect(content().string(containsString("/utilities/texas/college-station-water-utilities/fire-line")))
                .andExpect(content().string(containsString("/utilities/texas/san-antonio-water-system/failed-test")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/utilities/texas/arlington-water-utilities/find-a-tester"))));

        mockMvc.perform(get("/sitemap-priority.xml"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/xml")))
                .andExpect(content().string(containsString("https://backflowpath.com/notice-finder")))
                .andExpect(content().string(containsString("https://backflowpath.com/submit-backflow-report")))
                .andExpect(content().string(containsString("https://backflowpath.com/guides/backflow-reporting-portals")))
                .andExpect(content().string(containsString("https://backflowpath.com/guides/backflow-test-cost")))
                .andExpect(content().string(containsString("https://backflowpath.com/backflow-reporting-portals/weirs")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/austin/backflow-reporting-portal")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/austin/submit-backflow-report")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/colorado/aurora/submit-backflow-report")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/fort-worth/annual-backflow-testing")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/fort-worth/submit-backflow-report")))
                .andExpect(content().string(containsString("https://backflowpath.com/backflow-reporting-portals/aqua")))
                .andExpect(content().string(containsString("https://backflowpath.com/backflow-reporting-portals/tokay")))
                .andExpect(content().string(containsString("https://backflowpath.com/backflow-reporting-portals/sprybackflow")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/colorado/aurora/backflow-reporting-portal")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/euless/backflow-reporting-portal")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/sugar-land/backflow-reporting-portal")))
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/leander/backflow-reporting-portal")))
                .andExpect(content().string(not(containsString("/cities/texas/arlington/backflow-testing"))));

        mockMvc.perform(get("/sitemap-index.xml"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/xml")))
                .andExpect(content().string(containsString("<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/sitemap.xml</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/sitemap-priority.xml</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/sitemaps/utilities.xml</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/sitemaps/city-intents.xml</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/sitemaps/portals.xml</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/sitemaps/providers.xml</loc>")))
                .andExpect(content().string(containsString("<lastmod>2026-08-02</lastmod>")));

        mockMvc.perform(get("/sitemaps/core.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "<loc>https://backflowpath.com/partners/notice-kit</loc><lastmod>2026-08-02</lastmod>"
                )));

        mockMvc.perform(get("/sitemaps/city-intents.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://backflowpath.com/cities/texas/austin/submit-backflow-report")))
                .andExpect(content().string(not(containsString("/cities/texas/arlington/backflow-testing"))));

        mockMvc.perform(get("/sitemaps/portals.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://backflowpath.com/backflow-reporting-portals/weirs")));

        mockMvc.perform(get("/sitemaps/providers.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "<loc>https://backflowpath.com/providers/phoenix-western-backflow/</loc><lastmod>2026-08-02</lastmod>"
                )));

        mockMvc.perform(get("/robots.txt"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sitemap: https://backflowpath.com/sitemap-index.xml")))
                .andExpect(content().string(containsString("Sitemap: https://backflowpath.com/sitemap.xml")))
                .andExpect(content().string(containsString("Sitemap: https://backflowpath.com/sitemap-priority.xml")));
    }

    @Test
    void freshnessAuditBuildsSummary() {
        var report = freshnessAuditService.buildReport();

        org.junit.jupiter.api.Assertions.assertTrue(report.summary().utilityCount() >= 80);
        org.junit.jupiter.api.Assertions.assertEquals(0, report.summary().staleUtilityCount());
        org.junit.jupiter.api.Assertions.assertTrue(report.summary().guideCount() >= 10);
        org.junit.jupiter.api.Assertions.assertTrue(report.summary().stateGuideCount() >= 5);
    }

    @Test
    void structuredFactCoverageSupportsPriorityRoutes() {
        long reportWorkflowCount = registryService.listPublishedUtilities().stream()
                .filter(UtilityRecord::hasReportWorkflow)
                .count();
        long testerGateCount = registryService.listPublishedUtilities().stream()
                .filter(UtilityRecord::hasTesterGate)
                .count();
        long deadlinePolicyCount = registryService.listPublishedUtilities().stream()
                .filter(UtilityRecord::hasDeadlinePolicy)
                .count();

        org.junit.jupiter.api.Assertions.assertTrue(reportWorkflowCount >= 17);
        org.junit.jupiter.api.Assertions.assertTrue(testerGateCount >= 17);
        org.junit.jupiter.api.Assertions.assertTrue(deadlinePolicyCount >= 17);
    }

    @Test
    void metroAndProviderPagesLoad() throws Exception {
        mockMvc.perform(get("/metros/texas/dallas-fort-worth-metroplex/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dallas-Fort Worth backflow testing")))
                .andExpect(content().string(containsString("/cities/texas/dallas/backflow-testing")))
                .andExpect(content().string(containsString("/cities/texas/frisco/backflow-testing")))
                .andExpect(content().string(containsString("High-intent paths")))
                .andExpect(content().string(containsString("Metro priority routes")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Next Day Backflow Testing"))));

        mockMvc.perform(get("/metros/arizona/phoenix-metro/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Phoenix metro backflow testing")))
                .andExpect(content().string(containsString("/cities/arizona/phoenix/backflow-testing")))
                .andExpect(content().string(containsString("/cities/arizona/mesa/backflow-testing")))
                .andExpect(content().string(containsString("Public providers already mapped to this metro")))
                .andExpect(content().string(containsString("Covers 3 utility pages in this metro")))
                .andExpect(content().string(containsString("Review mapped utilities")));

        mockMvc.perform(get("/metros/florida/greater-orlando/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Greater Orlando backflow testing")))
                .andExpect(content().string(containsString("Seminole County")));

        mockMvc.perform(get("/metros/arizona/northern-arizona-water-belt/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Northern Arizona backflow testing")))
                .andExpect(content().string(containsString("Prescott Valley")));

        mockMvc.perform(get("/metros/florida/southwest-florida-water-utilities/backflow-testing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Southwest Florida backflow testing")))
                .andExpect(content().string(containsString("Lee County")));

        mockMvc.perform(get("/providers/phoenix-western-backflow/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Western Backflow Testing LLC")))
                .andExpect(content().string(containsString("City of Phoenix Backflow Prevention Program")))
                .andExpect(content().string(containsString("Phoenix metro backflow testing")))
                .andExpect(content().string(containsString("LocalBusiness")))
                .andExpect(content().string(containsString("Area served across mapped utility pages")))
                .andExpect(content().string(containsString("Backflow testing")))
                .andExpect(content().string(containsString("mapped utilities with an official tester route")))
                .andExpect(content().string(containsString("structured submission steps")))
                .andExpect(content().string(containsString("Before booking this provider")))
                .andExpect(content().string(containsString("Report proof")))
                .andExpect(content().string(containsString("Open utility workflow")));

        mockMvc.perform(get("/providers/seminole-brads-backflow/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Brad's Backflow Service")))
                .andExpect(content().string(containsString("Seminole County Cross Connection Control Program")))
                .andExpect(content().string(containsString("Greater Orlando backflow testing")));

        mockMvc.perform(get("/providers/prescott-arizona-backflow-care/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Arizona Backflow Care LLC")))
                .andExpect(content().string(containsString("City of Prescott Backflow Prevention Program")))
                .andExpect(content().string(containsString("Northern Arizona backflow testing")));

        mockMvc.perform(get("/providers/pasadena-bavco/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BAVCO")))
                .andExpect(content().string(containsString("3 mapped utility pages")))
                .andExpect(content().string(containsString("Guides that match this provider's utility mix")))
                .andExpect(content().string(containsString("Open primary utility page")));

        mockMvc.perform(get("/providers/santa-rosa-abp-backflow/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ABP Backflow Inc.")))
                .andExpect(content().string(containsString("Santa Rosa Backflow Prevention Program")))
                .andExpect(content().string(containsString("Northern California backflow testing")));

        mockMvc.perform(get("/providers/next-day-backflow-texas/"))
                .andExpect(status().isNotFound());
    }

    @Test
    void healthEndpointsReturnBackendStatus() throws Exception {
        mockMvc.perform(get("/healthz"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/json")))
                .andExpect(content().string(containsString("\"status\":\"ok\"")))
                .andExpect(content().string(containsString("\"publishedUtilityCount\"")));

        mockMvc.perform(get("/readyz"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"ready\"")));
    }

    @Test
    void opsEndpointsRequireLocalAddressOrToken() throws Exception {
        mockMvc.perform(post("/ops/verification/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewerInitials\":\"TL\",\"note\":\"blocked\"}")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        }))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/ops/verification/run")
                        .header("X-Ops-Token", "test-ops-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewerInitials\":\"TL\",\"note\":\"allowed\"}")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"ok\"")))
                .andExpect(content().string(not(containsString("\"code\":\"broken_source_links\""))));
    }

    @Test
    void representativeSeoSnippetsStayConcise() throws Exception {
        List<String> paths = List.of(
                "/utilities/texas/dallas-water-utilities/",
                "/utilities/texas/dallas-water-utilities/annual-testing",
                "/cities/texas/dallas/backflow-testing",
                "/cities/texas/austin/submit-backflow-report",
                "/cities/california/oxnard/backflow-reporting-portal",
                "/cities/florida/fort-lauderdale/failed-backflow-test",
                "/cities/arizona/phoenix/approved-backflow-testers",
                "/cities/texas/dallas/fire-line-backflow-testing"
        );

        for (String path : paths) {
            String html = mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            String title = htmlValue(html, "<title>", "</title>");
            String description = htmlValue(html, "<meta name=\"description\" content=\"", "\">");
            assertTrue(title.length() <= 70, () -> path + " title is too long: " + title.length() + " - " + title);
            assertTrue(description.length() <= 160, () -> path + " description is too long: " + description.length() + " - " + description);
        }
    }

    private void assertNoticeFinderTopRoute(String query, String expectedPath) throws Exception {
        MvcResult result = mockMvc.perform(get("/notice-finder").queryParam("q", query))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        String expectedTopRoute = "href=\"" + expectedPath + "\" aria-label=\"Open top route";
        assertTrue(
                body.contains(expectedTopRoute),
                () -> "Expected top route for query [" + query + "] to be [" + expectedPath + "]."
                        + " Could not find [" + expectedTopRoute + "] in notice finder response."
        );
    }

    @Test
    void noticeFinderProvidesShareableResultAndReferralContext() throws Exception {
        mockMvc.perform(get("/notice-finder")
                        .queryParam("q", "Dallas SwiftComply annual notice")
                        .queryParam("ref", "Dallas-Testers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Share this notice route")))
                .andExpect(content().string(containsString("Copy message")))
                .andExpect(content().string(containsString("Send to tester")))
                .andExpect(content().string(containsString("Send to manager")))
                .andExpect(content().string(containsString("Send to owner")))
                .andExpect(content().string(containsString("/notice-finder?q=Dallas%20SwiftComply%20annual%20notice&amp;ref=dallas-testers")))
                .andExpect(content().string(containsString("notice_share_native")))
                .andExpect(content().string(containsString("/analytics.js?v=20261012")))
                .andExpect(content().string(containsString("<meta name=\"robots\" content=\"noindex,follow\">")))
                .andExpect(content().string(containsString("<link rel=\"canonical\" href=\"https://backflowpath.com/notice-finder\">")))
                .andExpect(header().string("X-Robots-Tag", "noindex,follow"));
    }

    @Test
    void noticeFinderOnlyIndexesTheCleanLandingPage() throws Exception {
        mockMvc.perform(get("/notice-finder"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<meta name=\"robots\" content=\"index,follow,max-image-preview:large\">")))
                .andExpect(header().doesNotExist("X-Robots-Tag"));

        mockMvc.perform(get("/notice-finder").queryParam("q", "Dallas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<meta name=\"robots\" content=\"noindex,follow\">")))
                .andExpect(header().string("X-Robots-Tag", "noindex,follow"));

        mockMvc.perform(get("/notice-finder").queryParam("ref", "partner"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<meta name=\"robots\" content=\"noindex,follow\">")))
                .andExpect(header().string("X-Robots-Tag", "noindex,follow"));

        mockMvc.perform(get("/notice-finder").queryParam("utm_source", "partner-newsletter"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<meta name=\"robots\" content=\"noindex,follow\">")))
                .andExpect(header().string("X-Robots-Tag", "noindex,follow"));
    }

    @Test
    void partnerNoticeKitProvidesSafeReferralLinkBuilder() throws Exception {
        mockMvc.perform(get("/partners/notice-kit"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Free partner kit")))
                .andExpect(content().string(containsString("Create your reusable referral link")))
                .andExpect(content().string(containsString("no customer information is stored")))
                .andExpect(content().string(containsString("data-copy-target=\"partner-link\"")))
                .andExpect(content().string(containsString("id=\"partner-message-open\"")))
                .andExpect(content().string(containsString("id=\"notice-clue\"")));
    }

    @Test
    void partnerCustomerGuideSampleIsDirectShareOnly() throws Exception {
        mockMvc.perform(get("/partners/sample/customer-guide"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("North Texas Backflow Co.")))
                .andExpect(content().string(containsString("Your Dallas backflow test is complete.")))
                .andExpect(content().string(containsString("Open Dallas submission route")))
                .andExpect(content().string(containsString("Dallas Water Utilities")))
                .andExpect(content().string(containsString("noindex,follow")))
                .andExpect(content().string(containsString("/cities/texas/dallas/submit-backflow-report")))
                .andExpect(content().string(containsString("/cities/texas/dallas/failed-backflow-test")))
                .andExpect(content().string(not(containsString("ref=sample-dallas-partner"))));
    }

    @Test
    void noticeFinderShowsNoMatchForUnrelatedSearchTerms() throws Exception {
        mockMvc.perform(get("/notice-finder").queryParam("q", "qzxv-9182"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No direct match")))
                .andExpect(content().string(containsString("Try the city, utility, portal name")))
                .andExpect(content().string(containsString("Request help")));
    }

    private String htmlValue(String html, String prefix, String suffix) {
        int start = html.indexOf(prefix);
        assertTrue(start >= 0, () -> "Missing HTML prefix: " + prefix);
        int valueStart = start + prefix.length();
        int end = html.indexOf(suffix, valueStart);
        assertTrue(end >= valueStart, () -> "Missing HTML suffix after prefix: " + suffix);
        return html.substring(valueStart, end);
    }
}
