package owner.backflow.web;

import java.time.LocalDate;
import java.util.List;

public record OregonReportGuide(
        String slug,
        String city,
        String supplier,
        String deadline,
        String email,
        String emailInstructions,
        List<String> mailingAddress,
        String preparation,
        String sourceUrl
) {
    static final LocalDate LAST_REVIEWED = LocalDate.of(2026, 12, 10);

    static final List<OregonReportGuide> ALL = List.of(
            new OregonReportGuide(
                    "portland",
                    "Portland",
                    "Portland Water Bureau",
                    "Within 10 business days after the test",
                    "backflow@portlandoregon.gov",
                    "Attach the completed test report as a PDF.",
                    List.of("Attn: Backflow Assembly Records", "664 N Tillamook Street - B320", "Portland, OR 97227"),
                    "Use the property name and service address in the bureau's records, plus the assembly type, serial number, and location. Copy or attach the reminder sticker if available.",
                    "https://www.portland.gov/water/backflow-prevention/testing-requirements-and-reports#submitting-test-reports"
            ),
            new OregonReportGuide(
                    "lake-oswego",
                    "Lake Oswego",
                    "City of Lake Oswego",
                    "Complete the annual test and submit the report by July 15",
                    "backflow@lakeoswego.city",
                    "Email the completed test report to the city.",
                    List.of("Attn: Backflow", "17601 Pilkington Rd", "Lake Oswego, OR 97035"),
                    "The city requires test cock plugs for below-ground devices. If an assembly fails, arrange repair and a retest.",
                    "https://www.ci.oswego.or.us/publicworks/backflow-and-cross-connection-control-program"
            )
    );

    static OregonReportGuide find(String slug) {
        return ALL.stream()
                .filter(guide -> guide.slug().equals(slug))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Report guide not found."));
    }

    public String samplePath() {
        return "/submit-backflow-report/samples/" + slug + ".pdf";
    }

    public String path() {
        return "/cities/oregon/" + slug + "/submit-backflow-report";
    }

    public String heading() {
        return "Submit a " + city + " backflow test report";
    }
}
