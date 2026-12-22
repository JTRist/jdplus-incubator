package jdplus.x12plus.desktop.plugin.x12.ui;

import java.io.StringWriter;
import java.util.Map;
import jdplus.toolkit.desktop.plugin.html.HtmlElement;
import jdplus.toolkit.desktop.plugin.html.HtmlStream;
import jdplus.x12plus.base.api.CrossValidationTable;
import jdplus.x12plus.base.api.SeasonalFilterOption;
import jdplus.x12plus.base.api.X12plusSpec;
import jdplus.x12plus.base.core.CrossValidation;
import jdplus.x12plus.base.core.X11plusResults;
import jdplus.x12plus.base.core.x12.X12plusDocument;
import jdplus.x12plus.base.core.x12.X12plusResults;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class X12plusViewFactoryTest {

    @Test
    void rendersSelectionTablesAndCandidateScoresLikeMain() throws Exception {
        X11plusResults decomposition = X11plusResults.builder().crossValidationResults(Map.of(
                CrossValidationTable.D9, new CrossValidation.Result(SeasonalFilterOption.S3X1,
                        Map.of(SeasonalFilterOption.S3X1, 2.0), 93),
                CrossValidationTable.B3, new CrossValidation.Result(SeasonalFilterOption.S3X5,
                        Map.of(SeasonalFilterOption.S3X3, 1.23456, SeasonalFilterOption.S3X5, 0.12345), 93)))
                .build();
        var factory = new X12plusViewFactory.X11FiltersFactory();
        assertEquals(X12plusViewFactory.X11_FILTERS, factory.getItemId());
        HtmlElement html = assertInstanceOf(HtmlElement.class,
                factory.getInformationExtractor().apply(document(decomposition)));
        StringWriter writer = new StringWriter();
        html.write(new HtmlStream(writer));
        String output = writer.toString();
        assertTrue(output.contains("Final filters"));
        assertTrue(output.contains("Selected Filter: S3X5"));
        assertTrue(output.contains("Selected Filter: S3X1"));
        assertTrue(output.contains("RMSE"));
        assertTrue(output.matches("(?s).*1[.,]2346.*"));
        assertTrue(output.matches("(?s).*0[.,]1235.*"));
        assertTrue(output.indexOf("selection: B3") < output.indexOf("selection: D9"));
        assertFalse(output.contains("S3X9"));
        assertFalse(output.contains("S3X15"));
    }

    @Test
    void doesNotInventCrossValidationResultsForFixedFiltersOrMissingResults() {
        var factory = new X12plusViewFactory.X11FiltersFactory();
        assertNull(factory.getInformationExtractor().apply(document(X11plusResults.builder().build())));
        assertNull(factory.getInformationExtractor().apply(document(null)));
        assertNull(factory.getInformationExtractor().apply(new X12plusDocument()));
    }

    private static X12plusDocument document(X11plusResults decomposition) {
        X12plusDocument document = new X12plusDocument();
        document.setAll(X12plusSpec.DEFAULT, null, X12plusResults.builder().decomposition(decomposition).build());
        return document;
    }
}
