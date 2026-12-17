package owner.backflow.web;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.interactive.form.PDCheckBox;

final class ReportSamplePdf {
    static final String TEMPLATE_PATH = "/forms/pnws-awwa-backflow-test-report-fillable.pdf";
    private static final Pattern READING = Pattern.compile("[0-9]{1,2}(?:[.][0-9])?");
    private static final byte[] TEMPLATE = loadTemplate();
    private static final PDType1Font BANNER_FONT = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private ReportSamplePdf() {
    }

    static boolean isReading(String value) {
        return READING.matcher(value).matches();
    }

    static byte[] render(OregonReportGuide guide, String check1, String check2, boolean signed) {
        try (var document = Loader.loadPDF(TEMPLATE);
             var output = new ByteArrayOutputStream()) {
            var form = document.getDocumentCatalog().getAcroForm();
            form.setNeedAppearances(false);
            form.getField("Property_Name").setValue("Alder Plaza (training example)");
            form.getField("PREVENTER_ADDRESS").setValue("100 Example Way (fictional)");
            form.getField("WATER_SUPPLIER").setValue(guide.supplier());
            form.getField("SERIAL_NUMBER").setValue("DEMO-101");
            form.getField("LOCATION ").setValue("Pump room");
            form.getField("INTITIAL_TEST_DATE").setValue("12/15/26");
            ((PDCheckBox) form.getField("Check Box 9")).check(); // DC assembly type
            form.getField("CHECK1_PSID").setValue(check1);
            form.getField("CHECK2_PSID").setValue(check2);
            // The template reuses field names in the gauge and tester sections.
            form.getField("RELIEF_OPENED 8").setValue("DEMO-GAUGE");
            form.getField("RELIEF_OPENED 9").setValue("Example gauge");
            form.getField("RELIEF_OPENED 10").setValue("12/01/26");
            form.getField("MAKE 1").setValue("Avery Reed (sample)");
            form.getField("RELIEF_OPENED 12").setValue("DEMO CERT");
            form.getField("NOTES_REPAIR_PARTS").setValue("Training sample. Fictional data. Do not submit.");
            form.flatten();

            document.getDocumentInformation().setTitle("BackflowPath - PNWS-AWWA training sample");
            addTrainingMarks(document, signed);
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not render the PNWS-AWWA report sample.", exception);
        }
    }

    private static void addTrainingMarks(PDDocument document, boolean signed) throws IOException {
        var page = document.getPage(0);
        var bounds = page.getCropBox();
        float sideMargin = 18;
        float left = bounds.getLowerLeftX() + sideMargin;
        float bottom = bounds.getUpperRightY() - 44;
        try (var stream = new PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
            stream.setNonStrokingColor(new Color(255, 242, 215));
            stream.addRect(left, bottom, bounds.getWidth() - 2 * sideMargin, 24);
            stream.fill();
            stream.setNonStrokingColor(new Color(89, 56, 0));
            stream.beginText();
            stream.setFont(BANNER_FONT, 11);
            stream.newLineAtOffset(left + 8, bottom + 8);
            stream.showText("TRAINING SAMPLE - DO NOT FILE");
            stream.endText();
            if (signed) {
                stream.beginText();
                stream.setFont(BANNER_FONT, 7);
                stream.newLineAtOffset(22, 105);
                stream.showText("/s/ Avery Reed (sample)");
                stream.endText();
            }
        }
    }

    private static byte[] loadTemplate() {
        try (var source = Objects.requireNonNull(ReportSamplePdf.class.getResourceAsStream(TEMPLATE_PATH))) {
            return source.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load the PNWS-AWWA form.", exception);
        }
    }
}
