package owner.backflow.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.geom.Rectangle2D;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.product.mode=live",
        "app.product.workspace-url=https://backflowpath.com/workspace",
        "app.ops.write-freshness-report-on-startup=false"
})
@AutoConfigureMockMvc
class ProductLiveTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void keepsSearchLandingPagesOnTheirOriginalCanonicalUrls() throws Exception {
        for (String path : List.of("/", "/resources/", "/demo", "/pricing",
                ProductController.GUIDES_PATH, ProductController.PORTLAND_GUIDE_PATH,
                "/backflow-preventer-diagram/", "/backflow-preventer-installation/",
                "/states/texas/approved-backflow-testers", "/official-backflow-tester-lists",
                "/submit-backflow-report", "/backflow-reporting-portals/tokay")) {
            mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(header().doesNotExist("X-Robots-Tag"))
                    .andExpect(content().string(containsString("rel=\"canonical\" href=\"https://backflowpath.com" + path + "\"")))
                    .andExpect(content().string(not(containsString("name=\"robots\" content=\"noindex"))));
        }
    }

    @Test
    void productGuidesUseProductNavigationAndLinkTheFirstJob() throws Exception {
        mvc.perform(get(ProductController.GUIDES_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"" + ProductController.PORTLAND_GUIDE_PATH + "\"")));
        mvc.perform(get(ProductController.PORTLAND_GUIDE_PATH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"bp-page bp-dark-header\"")))
                .andExpect(content().string(containsString("Signed report example")))
                .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#signup/start-test\"")))
                .andExpect(content().string(not(containsString("/verdict.css"))));
        mvc.perform(get("/cities/oregon/portland/submit-backflow-report"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/verdict.css")))
                .andExpect(content().string(not(containsString("/product.css"))));
        mvc.perform(get("/sitemaps/core.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<loc>https://backflowpath.com" + ProductController.GUIDES_PATH + "</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com" + ProductController.PORTLAND_GUIDE_PATH + "</loc>")));
    }

    @Test
    void crossLinksToTheProductAreSpecificToFilingHelp() throws Exception {
        for (String path : List.of("/", "/demo", "/pricing")) {
            mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#signup\"")))
                    .andExpect(content().string(not(containsString("href=\"/resources/\""))))
                    .andExpect(content().string(not(containsString("href=\"/submit-backflow-report\""))))
                    .andExpect(content().string(not(containsString("href=\"/official-backflow-tester-lists\""))));
        }
        for (String path : List.of("/resources/", "/backflow-preventer-diagram/", "/backflow-preventer-installation/")) {
            mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString(">Tester software</a>"))));
        }
    }

    @Test
    void oregonGuidesConnectOfficialFilingInstructionsAndTesterActions() throws Exception {
        for (OregonReportGuide guide : OregonReportGuide.ALL) {
            mvc.perform(get(guide.path()))
                    .andExpect(status().isOk())
                    .andExpect(header().doesNotExist("X-Robots-Tag"))
                    .andExpect(content().string(containsString("rel=\"canonical\" href=\"https://backflowpath.com" + guide.path() + "\"")))
                    .andExpect(content().string(containsString("href=\"mailto:" + guide.email() + "\"")))
                    .andExpect(content().string(containsString(guide.mailingAddress().get(1))))
                    .andExpect(content().string(containsString(guide.deadline())))
                    .andExpect(content().string(containsString("href=\"" + guide.sourceUrl() + "\"")))
                    .andExpect(content().string(containsString(guide.slug().equals("portland")
                            ? "action=\"" + guide.samplePath() + "\""
                            : "href=\"https://backflowpath.com/workspace/#demo\"")))
                    .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#signup\"")));
            if (guide.slug().equals("portland")) {
                mvc.perform(get(guide.path()))
                        .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#signup/start-test\" data-funnel-event=\"workspace_signup_click\" data-supplier=\"portland\">Start a real inspection")))
                        .andExpect(content().string(containsString("href=\"#sample-inspection\"")));
            }
            mvc.perform(get("/submit-backflow-report"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("href=\"" + guide.path() + "\"")));
            for (String sitemap : List.of("/sitemap.xml", "/sitemaps/portals.xml", "/sitemap-priority.xml")) {
                mvc.perform(get(sitemap))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("<loc>https://backflowpath.com" + guide.path() + "</loc>")));
            }
        }
    }

    @Test
    void submissionHubCreatesProviderSpecificSamplePdfs() throws Exception {
        for (OregonReportGuide guide : OregonReportGuide.ALL) {
            mvc.perform(get("/submit-backflow-report"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("action=\"" + guide.samplePath() + "\"")))
                    .andExpect(content().string(containsString("data-report-sample-form=\"" + guide.slug() + "\"")))
                    .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#signup/start-test\"")))
                    .andExpect(content().string(containsString("data-funnel-event=\"workspace_signup_click\" data-supplier=\"" + guide.slug() + "\">Start a free inspection")));
            byte[] pdf = mvc.perform(get(guide.samplePath()).param("check1", "8.1").param("check2", "5.7"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType("application/pdf"))
                    .andExpect(header().string("X-Robots-Tag", "noindex"))
                    .andExpect(header().string("Cache-Control", "no-store"))
                    .andReturn().getResponse().getContentAsByteArray();
            try (var file = ReportSamplePdf.class.getResourceAsStream(ReportSamplePdf.TEMPLATE_PATH);
                 var original = Loader.loadPDF(file.readAllBytes());
                 var document = Loader.loadPDF(pdf)) {
                String text = new PDFTextStripper().getText(document);
                assertEquals(1, document.getNumberOfPages());
                assertTrue(text.contains("PREVENTER REPORT"));
                assertTrue(text.contains("TRAINING SAMPLE - DO NOT FILE"));
                assertFalse(OregonReportGuide.ALL.stream()
                        .anyMatch(other -> !other.equals(guide) && text.contains(other.supplier())));

                var fields = new PDFTextStripperByArea();
                var form = original.getDocumentCatalog().getAcroForm();
                var bounds = original.getPage(0).getCropBox();
                for (String name : List.of("WATER_SUPPLIER", "CHECK1_PSID", "CHECK2_PSID")) {
                    var rect = form.getField(name).getWidgets().getFirst().getRectangle();
                    fields.addRegion(name, new Rectangle2D.Float(
                            rect.getLowerLeftX() - bounds.getLowerLeftX(),
                            bounds.getUpperRightY() - rect.getUpperRightY(),
                            rect.getWidth(), rect.getHeight()));
                }
                fields.extractRegions(document.getPage(0));
                assertEquals(guide.supplier(), fields.getTextForRegion("WATER_SUPPLIER").replace("_", "").strip());
                assertEquals("8.1", fields.getTextForRegion("CHECK1_PSID").strip());
                assertEquals("5.7", fields.getTextForRegion("CHECK2_PSID").strip());
            }
        }
        mvc.perform(get("/submit-backflow-report/samples/portland.pdf")
                        .param("check1", "-1").param("check2", "2.0"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/submit-backflow-report/samples/queen-creek.pdf")
                        .param("check1", "2.5").param("check2", "2.0"))
                .andExpect(status().isNotFound());
    }

    @Test
    void portlandPracticeProducesASignedTrainingPdf() throws Exception {
        byte[] pdf = mvc.perform(get(OregonReportGuide.find("portland").samplePath())
                        .param("check1", "2.1").param("check2", "2.3").param("signed", "true"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsByteArray();
        try (var document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("TRAINING SAMPLE - DO NOT FILE"));
            assertTrue(text.contains("/s/ Avery Reed (sample)"));
        }
    }

    @Test
    void sitemapIncludesPublicProductPagesAndKeepsWorkspaceOut() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#signup\">Start a real inspection")))
                .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#demo\" aria-describedby=\"bp-sample-note\">Try a sample inspection")))
                .andExpect(content().string(containsString("built in the field.")));
        mvc.perform(get("/demo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://backflowpath.com/workspace/#demo")));
        mvc.perform(get("/resources"))
                .andExpect(status().isMovedPermanently())
                .andExpect(header().string("Location", "/resources/"));
        mvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/demo</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/pricing</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/resources/</loc>")))
                .andExpect(content().string(containsString("<loc>https://backflowpath.com/backflow-preventer-diagram/</loc>")))
                .andExpect(content().string(not(containsString("https://backflowpath.com/workspace"))));
    }
}
