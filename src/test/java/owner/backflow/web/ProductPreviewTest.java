package owner.backflow.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.product.mode=preview",
        "app.product.workspace-url=https://beta.example.com",
        "app.ops.write-freshness-report-on-startup=false"
})
@AutoConfigureMockMvc
class ProductPreviewTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void productHomeDemoAndFreeSignupAreConnected() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backflow testing software for small contractors")))
                .andExpect(content().string(containsString("href=\"/demo\"")))
                .andExpect(content().string(not(containsString("href=\"/resources/\""))))
                .andExpect(content().string(containsString("https://beta.example.com/#dashboard")))
                .andExpect(content().string(containsString("aria-label=\"Company\"")))
                .andExpect(content().string(containsString("https://beta.example.com/#signup")))
                .andExpect(content().string(containsString("noindex,follow")));
        mvc.perform(get("/demo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://beta.example.com/#demo")))
                .andExpect(content().string(containsString("noindex,follow")));
        mvc.perform(get("/pricing"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Free during beta")))
                .andExpect(content().string(containsString("No card required for signup")))
                .andExpect(content().string(containsString("https://beta.example.com/#signup")));
    }

    @Test
    void searchEntryPagesStillServeTheirContentAndPreviewStaysOutOfTheSitemap() throws Exception {
        mvc.perform(get("/resources/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("What happened with your water-control device?")))
                .andExpect(content().string(containsString("https://backflowpath.com/resources/")))
                .andExpect(content().string(containsString("noindex,follow")))
                .andExpect(content().string(containsString("href=\"/submit-backflow-report\"")))
                .andExpect(content().string(not(containsString(">Tester software</a>"))));
        mvc.perform(get("/backflow-preventer-diagram/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://backflowpath.com/backflow-preventer-diagram/")));
        mvc.perform(get("/backflow-preventer-installation/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://backflowpath.com/backflow-preventer-installation/")));
        mvc.perform(get("/submit-backflow-report"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Find where your backflow test report must be submitted")))
                .andExpect(content().string(containsString("href=\"https://beta.example.com/#signup/start-test\"")))
                .andExpect(content().string(containsString("Start a free inspection")));
        mvc.perform(get("/sitemaps/core.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<loc>https://backflowpath.com/</loc>"))))
                .andExpect(content().string(not(containsString("<loc>https://backflowpath.com/demo</loc>"))))
                .andExpect(content().string(not(containsString("<loc>https://backflowpath.com/pricing</loc>"))))
                .andExpect(content().string(not(containsString("<loc>https://backflowpath.com/resources/</loc>"))))
                .andExpect(content().string(not(containsString("<loc>https://backflowpath.com" + ProductController.GUIDES_PATH))));
        for (String path : new String[]{ProductController.GUIDES_PATH, ProductController.PORTLAND_GUIDE_PATH,
                ProductController.SOLO_GUIDE_PATH, ProductController.RETEST_GUIDE_PATH}) {
            mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("noindex,follow")));
        }
    }
}
