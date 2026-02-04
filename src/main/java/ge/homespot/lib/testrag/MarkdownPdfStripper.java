package ge.homespot.lib.testrag;

import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.IOException;
import java.util.List;

public class MarkdownPdfStripper extends PDFTextStripper {

    private float bodyFontSize = 0;
    private final float TITLE_THRESHOLD_SCALE = 1.3f;

    public MarkdownPdfStripper() throws IOException {
    }

    @Override
    protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
        if (text.trim().isEmpty()) {
            super.writeString(text, textPositions);
            return;
        }


        float currentFontSize = textPositions.getFirst().getFontSizeInPt();
        if (bodyFontSize == 0) {
            bodyFontSize = currentFontSize;
        }

        StringBuilder builder = new StringBuilder();


        if (currentFontSize > bodyFontSize * TITLE_THRESHOLD_SCALE) {
            builder.append("\n# ");
        }


        if (text.trim().startsWith("•") || text.trim().startsWith("-")) {
            builder.append("\n");
        }

        builder.append(text);

        super.writeString(builder.toString(), textPositions);
    }
}