/*
 * Adapted from jdplus.x13.base.core.x11.extremevaluecorrector.CrossValidation
 * (Christiane Hofer), retaining Main's numerical algorithm.
 * Licensed under the EUPL, Version 1.2 or subsequent versions approved by the European Commission.
 * https://joinup.ec.europa.eu/software/page/eupl
 * Provided WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND.
 */
package jdplus.x12plus.base.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import jdplus.toolkit.base.api.data.DoubleSeq;
import jdplus.toolkit.base.core.stats.DescriptiveStatistics;
import jdplus.x12plus.base.api.SeasonalFilterOption;

public final class CrossValidation {

    @lombok.Value
    public static class Result {
        SeasonalFilterOption selectedFilter;
        Map<SeasonalFilterOption, Double> scores;
        int scoredArrayLength;

        public String getCriterion() {
            return "RMSE";
        }
    }

    public static Result process(DoubleSeq s, X11Context context) {
        return process(s, context, option -> X11SeasonalFiltersFactory.crossValidationFilter(context.getPeriod().intValue(), option)::process);
    }

    static Result process(DoubleSeq s, X11Context context, Function<SeasonalFilterOption, Function<DoubleSeq, DoubleSeq>> factory) {
        DefaultExtremeValuesCorrector corrector = new DefaultExtremeValuesCorrector();
        double[] one = new double[s.length()];
        int period = context.getPeriod().intValue();
        Arrays.fill(one, 1.0);
        corrector.setSweights(DoubleSeq.of(one));
        DoubleSeq replacements = corrector.computeCVCorrections(s, period);
        Map<SeasonalFilterOption, Double> rmse = new EnumMap<>(SeasonalFilterOption.class);
        int nfc = context.getBackcastHorizon();
        int nbc = context.getForecastHorizon();
        int ny = s.length();
        for (SeasonalFilterOption option : context.getCrossValidationSeasonalFilterOptions().getValue()) {
            Function<DoubleSeq, DoubleSeq> filter = factory.apply(option);
            // Preserve Main's absolute indices, loop bounds and unscored zero entries.
            int iter = nfc;
            double[] distance = new double[ny - nfc - nbc];
            double[] series = new double[ny];
            while (iter < ny - nfc - nbc) {
                s.copyTo(series, 0);
                for (int i = iter; i < iter + period; i++) {
                    if (i < ny - nfc - nbc) {
                        series[i] = replacements.get(i);
                    }
                }
                DoubleSeq filtered = filter.apply(DoubleSeq.of(series));
                for (int i = iter; i < iter + period; i++) {
                    if (i < ny - nfc - nbc) {
                        distance[i] = s.get(i) - filtered.get(i);
                    }
                }
                iter += period;
            }
            rmse.put(option, DescriptiveStatistics.of(DoubleSeq.of(distance)).getRmse());
        }
        SeasonalFilterOption selected = Collections.min(rmse.entrySet(), Map.Entry.comparingByValue()).getKey();
        return new Result(selected, Collections.unmodifiableMap(rmse), ny - nfc - nbc);
    }
}
