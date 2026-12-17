package owner.backflow.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.Color;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class PracticeSignature {
    private static final int AXIS_MAX = 1000;
    private static final int MAX_POINTS = 800;
    private static final int MAX_STROKES = 24;
    private static final int MAX_ENCODED_LENGTH = 12_000;
    private static final float PAD_RATIO = 3;
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS, DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    static final String EXAMPLE_JSON = loadExample();
    static final PracticeSignature EXAMPLE = parse(EXAMPLE_JSON);

    private final int[][][] strokes;
    private int minX = AXIS_MAX;
    private int minY = AXIS_MAX;
    private int maxX;
    private int maxY;

    private PracticeSignature(int[][][] strokes) {
        if (strokes == null || strokes.length == 0 || strokes.length > MAX_STROKES) {
            throw invalid();
        }
        this.strokes = strokes;
        int pointCount = 0;
        for (int[][] stroke : strokes) {
            if (stroke == null || stroke.length < 2) {
                throw invalid();
            }
            pointCount += stroke.length;
            if (pointCount > MAX_POINTS) {
                throw invalid();
            }
            for (int[] point : stroke) {
                if (point == null || point.length != 2 || !validCoordinate(point[0]) || !validCoordinate(point[1])) {
                    throw invalid();
                }
                minX = Math.min(minX, point[0]);
                minY = Math.min(minY, point[1]);
                maxX = Math.max(maxX, point[0]);
                maxY = Math.max(maxY, point[1]);
            }
        }
        if (maxX == minX && maxY == minY) {
            throw invalid();
        }
    }

    static PracticeSignature parse(String encoded) {
        if (encoded.length() > MAX_ENCODED_LENGTH) {
            throw invalid();
        }
        try {
            return new PracticeSignature(MAPPER.readValue(encoded, int[][][].class));
        } catch (JsonProcessingException ex) {
            throw invalid();
        }
    }

    void draw(PDPageContentStream stream, float left, float bottom, float width, float height) throws IOException {
        float inkWidth = (maxX - minX) * PAD_RATIO;
        float inkHeight = maxY - minY;
        float scale = Math.min(width / Math.max(inkWidth, 1), height / Math.max(inkHeight, 1));
        float top = bottom + (height + inkHeight * scale) / 2;

        stream.setStrokingColor(new Color(38, 33, 43));
        stream.setLineWidth(.75f);
        stream.setLineCapStyle(1);
        stream.setLineJoinStyle(1);
        float xScale = PAD_RATIO * scale;
        float xOffset = left - minX * xScale;
        float yOffset = top + minY * scale;
        for (int[][] stroke : strokes) {
            float startX = xOffset + stroke[0][0] * xScale;
            float startY = yOffset - stroke[0][1] * scale;
            stream.moveTo(startX, startY);
            for (int i = 1; i < stroke.length - 1; i++) {
                float controlX = xOffset + stroke[i][0] * xScale;
                float controlY = yOffset - stroke[i][1] * scale;
                float endX = (controlX + xOffset + stroke[i + 1][0] * xScale) / 2;
                float endY = (controlY + yOffset - stroke[i + 1][1] * scale) / 2;
                // Convert the pad's quadratic segment to its exact PDF cubic equivalent.
                stream.curveTo(startX + (controlX - startX) * (2f / 3), startY + (controlY - startY) * (2f / 3),
                        endX + (controlX - endX) * (2f / 3), endY + (controlY - endY) * (2f / 3), endX, endY);
                startX = endX;
                startY = endY;
            }
            int[] end = stroke[stroke.length - 1];
            stream.lineTo(xOffset + end[0] * xScale, yOffset - end[1] * scale);
        }
        stream.stroke();
    }

    private static boolean validCoordinate(int coordinate) {
        return coordinate >= 0 && coordinate <= AXIS_MAX;
    }

    private static String loadExample() {
        try (var source = Objects.requireNonNull(PracticeSignature.class.getResourceAsStream("/forms/example-tester-signature.json"))) {
            return new String(source.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load the practice signature.", exception);
        }
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Draw a practice signature and try again.");
    }
}
