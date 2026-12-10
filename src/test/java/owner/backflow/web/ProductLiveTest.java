package owner.backflow.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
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
                    .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#demo\"")))
                    .andExpect(content().string(containsString("href=\"https://backflowpath.com/workspace/#signup\"")));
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
    void sitemapIncludesPublicProductPagesAndKeepsWorkspaceOut() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://backflowpath.com/workspace/#signup")));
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
