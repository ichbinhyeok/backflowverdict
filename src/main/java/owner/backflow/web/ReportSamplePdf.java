package owner.backflow.web;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.regex.Pattern;
import org.springframework.web.util.HtmlUtils;

final class ReportSamplePdf {
    private static final Pattern READING = Pattern.compile("[0-9]{1,2}(?:[.][0-9])?");

    private ReportSamplePdf() {
    }

    static boolean isReading(String value) {
        return READING.matcher(value).matches();
    }

    static byte[] render(OregonReportGuide guide, String check1, String check2) {
        var output = new ByteArrayOutputStream();
        var renderer = new PdfRendererBuilder();
        renderer.withHtmlContent("""
                <html lang="en">
                <head>
                  <title>BackflowPath training report</title>
                  <style>
                    @page { size: letter; margin: 0.7in; }
                    body { color: #172b26; font: 12pt Helvetica, sans-serif; }
                    .brand { font-size: 12pt; font-weight: bold; }
                    .notice { background: #fff2d7; color: #593800; font-weight: bold; padding: 12pt; }
                    h1 { font-size: 26pt; margin: 24pt 0 8pt; }
                    h2 { font-size: 14pt; margin-top: 24pt; }
                    .supplier { font-size: 16pt; color: #315a50; }
                    .caption { color: #41534e; font-size: 10pt; }
                    table { border-collapse: collapse; width: 100%%; }
                    th, td { border-bottom: 1pt solid #d0dbd5; padding: 10pt; text-align: left; }
                    th { background: #e9f2ec; }
                    .footer { border-top: 1pt solid #d0dbd5; margin-top: 36pt; padding-top: 12pt; }
                  </style>
                </head>
                <body>
                  <p class="brand">BackflowPath</p>
                  <p class="notice">TRAINING SAMPLE | DO NOT FILE</p>
                  <h1>Backflow test report preview</h1>
                  <p class="supplier">%s</p>
                  <p class="caption">Fictional assembly and practice readings</p>
                  <h2>Assembly</h2>
                  <table>
                    <tbody>
                      <tr><th>Site</th><td>Alder Plaza (example)</td></tr>
                      <tr><th>Assembly type</th><td>Double check valve assembly (DCVA)</td></tr>
                      <tr><th>Example serial</th><td>DEMO-101</td></tr>
                    </tbody>
                  </table>
                  <h2>Recorded readings</h2>
                  <table>
                    <thead><tr><th>Check valve</th><th>Pressure</th></tr></thead>
                    <tbody>
                      <tr><td>Check 1</td><td>%s psi</td></tr>
                      <tr><td>Check 2</td><td>%s psi</td></tr>
                    </tbody>
                  </table>
                  <p class="caption footer">This practice record does not certify an inspection.</p>
                </body>
                </html>
                """.formatted(HtmlUtils.htmlEscape(guide.supplier()), check1, check2), null);
        renderer.toStream(output);
        try {
            renderer.run();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not render the report sample.", exception);
        }
        return output.toByteArray();
    }
}
