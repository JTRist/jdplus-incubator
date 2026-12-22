package jdplus.x12plus.base.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import jdplus.toolkit.base.api.data.DoubleSeq;
import jdplus.toolkit.base.api.timeseries.TsData;
import jdplus.toolkit.base.api.timeseries.TsPeriod;
import jdplus.x12plus.base.core.extractors.X11plusExtractor;
import jdplus.x12plus.base.api.CrossValidationSeasonalFilterOptions;
import jdplus.x12plus.base.api.CrossValidationTable;
import jdplus.x12plus.base.api.DefaultSeasonalFilterSpec;
import jdplus.x12plus.base.api.SeasonalFilterOption;
import jdplus.x12plus.base.api.X11plusSpec;
import org.junit.jupiter.api.Test;
import tck.demetra.data.Data;
import static org.junit.jupiter.api.Assertions.*;

class CrossValidationTest {

    private static X11plusSpec spec(CrossValidationTable table) {
        return X11plusSpec.createDefault(false, 12, SeasonalFilterOption.CrossValidation).toBuilder()
                .forecastHorizon(0)
                .crossValidationSelectionTable(table)
                .build();
    }

    private static Function<DoubleSeq, DoubleSeq> constant(double value) {
        return input -> {
            double[] output = new double[input.length()];
            Arrays.fill(output, value);
            return DoubleSeq.of(output);
        };
    }

    @Test
    void includesUnscoredZerosAndPreservesMainBlockBounds() {
        X11Context context = X11Context.builder().period(2)
                .backcastHorizon(2).forecastHorizon(1)
                .crossValidationSeasonalFilterOptions(CrossValidationSeasonalFilterOptions.Short).build();
        DoubleSeq data = DoubleSeq.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);
        List<double[]> inputs = new ArrayList<>();
        CrossValidation.Result result = CrossValidation.process(data, context, option -> input -> {
            if (option == SeasonalFilterOption.S3X3) {
                inputs.add(input.toArray());
            }
            return constant(option == SeasonalFilterOption.S3X5 ? 4 : 0).apply(input);
        });
        assertEquals(9, result.getScoredArrayLength());
        assertEquals(4, inputs.size());
        assertEquals(4.5, inputs.get(0)[2], 1e-12);
        assertEquals(5.5, inputs.get(0)[3], 1e-12);
        assertEquals(0, inputs.get(0)[0]);
        assertEquals(9, inputs.get(3)[9]);
        assertEquals(Math.sqrt(203.0 / 9), result.getScores().get(SeasonalFilterOption.S3X3), 1e-12);
        assertEquals(Math.sqrt(35.0 / 9), result.getScores().get(SeasonalFilterOption.S3X5), 1e-12);
        assertEquals(SeasonalFilterOption.S3X5, result.getSelectedFilter());
    }

    @Test
    void preservesEnumOrderForTies() {
        X11Context context = X11Context.builder().period(2)
                .crossValidationSeasonalFilterOptions(CrossValidationSeasonalFilterOptions.All).build();
        CrossValidation.Result result = CrossValidation.process(DoubleSeq.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9), context,
                option -> constant(0));
        assertEquals(SeasonalFilterOption.S3X1, result.getSelectedFilter());
    }

    @Test
    void preservesMainReplacementFallbackForShortSeries() {
        DefaultExtremeValuesCorrector corrector = new DefaultExtremeValuesCorrector();
        corrector.setSweights(DoubleSeq.of(1, 1, 1, 1));
        DoubleSeq replacements = corrector.computeCVCorrections(DoubleSeq.of(2, 3, 4, 5), 2);
        assertTrue(replacements.allMatch(Double::isNaN));
    }

    @Test
    void selectsAtEachTableAndReusesFilterThroughTheKernel() {
        DoubleSeq data = DoubleSeq.of(Data.PROD);
        for (CrossValidationTable table : CrossValidationTable.values()) {
            X11plusSpec cvSpec = spec(table);
            RawX11Results results = new RawX11Kernel(cvSpec).process(data, 12);
            assertEquals(1, results.getCrossValidationResults().size(), table.name());
            CrossValidation.Result result = results.getCrossValidationResults().get(table);
            assertNotNull(result, table.name());
            assertEquals(result.getScores().values().stream().min(Double::compare).orElseThrow(),
                    result.getScores().get(result.getSelectedFilter()));
            assertTrue(result.getScores().values().stream().allMatch(Double::isFinite));
        }
        RawX11Results cv = new RawX11Kernel(spec(CrossValidationTable.B3)).process(data, 12);
        SeasonalFilterOption selected = cv.getCrossValidationResults().get(CrossValidationTable.B3).getSelectedFilter();
        X11plusSpec fixed = spec(CrossValidationTable.B3).toBuilder()
                .initialSeasonalFilter(new DefaultSeasonalFilterSpec(selected))
                .finalSeasonalFilter(new DefaultSeasonalFilterSpec(selected)).build();
        RawX11Results expected = new RawX11Kernel(fixed).process(data, 12);
        assertArrayEquals(expected.getD11().toArray(), cv.getD11().toArray(), 1e-12);
        assertTrue(expected.getCrossValidationResults().isEmpty());
        X11plusResults wrapped = X11Toolkit.process(TsData.of(TsPeriod.monthly(2000, 1), data), spec(CrossValidationTable.B3));
        assertEquals(cv.getCrossValidationResults(), wrapped.getCrossValidationResults());
        assertEquals(wrapped.getCrossValidationResults().get(CrossValidationTable.B3),
                new X11plusExtractor().getData(wrapped, "cv.B3", CrossValidation.Result.class));
    }

    @Test
    void validatesUnsupportedConfigurationWithoutChangingFixedFilters() {
        assertThrows(X11Exception.class, () -> X11Context.of(spec(CrossValidationTable.B3), 365.25));
        assertThrows(X11Exception.class, () -> X11Context.of(spec(CrossValidationTable.B3).toBuilder()
                .crossValidationSelectionTable(null).build(), 12));
        assertThrows(X11Exception.class, () -> X11Context.of(spec(CrossValidationTable.B3).toBuilder()
                .finalSeasonalFilter(new DefaultSeasonalFilterSpec(SeasonalFilterOption.S3X5)).build(), 12));
        assertDoesNotThrow(() -> X11Context.of(X11plusSpec.createDefault(false, 365.25, SeasonalFilterOption.S3X5), 365.25));
    }

    @Test
    void supportsQuarterlyMultiplicativeSeriesAndFreshSelectionOnReuse() {
        double[] values = new double[160];
        for (int i = 0; i < values.length; ++i) {
            values[i] = (100 + i) * (1 + 0.1 * Math.sin(i * Math.PI / 2));
        }
        X11plusSpec spec = X11plusSpec.createDefault(true, 4, SeasonalFilterOption.CrossValidation).toBuilder()
                .forecastHorizon(0).build();
        RawX11Kernel kernel = new RawX11Kernel(spec);
        RawX11Results first = kernel.process(DoubleSeq.of(values), 4);
        RawX11Results second = kernel.process(DoubleSeq.of(values), 4);
        assertArrayEquals(first.getD11().toArray(), second.getD11().toArray(), 1e-12);
        assertTrue(first.getD11().allMatch(Double::isFinite));
        assertEquals(first.getCrossValidationResults(), second.getCrossValidationResults());
    }
}
