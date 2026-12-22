/*
 * Copyright 2023 National Bank of Belgium
 * 
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved 
 * by the European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 * 
 * https://joinup.ec.europa.eu/software/page/eupl
 * 
 * Unless required by applicable law or agreed to in writing, software 
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and 
 * limitations under the Licence.
 */
package jdplus.x12plus.base.core;

import jdplus.toolkit.base.core.math.linearfilters.FiltersToolkit;
import jdplus.toolkit.base.core.data.DataBlock;
import jdplus.sa.base.api.DecompositionMode;
import jdplus.toolkit.base.api.data.DoubleSeq;
import jdplus.toolkit.base.core.math.linearfilters.LocalPolynomialFilters;
import jdplus.toolkit.base.api.math.linearfilters.LocalPolynomialFilterSpec;
import jdplus.toolkit.base.core.math.linearfilters.IQuasiSymmetricFiltering;
import jdplus.toolkit.base.core.math.linearfilters.ISymmetricFiltering;
import jdplus.x12plus.base.api.X11plusSpec;
import jdplus.x12plus.base.api.DefaultSeasonalFilterSpec;
import jdplus.x12plus.base.api.SeasonalFilterSpec;
import jdplus.x12plus.base.api.SeasonalFilterOption;
import jdplus.x12plus.base.api.CrossValidationTable;
import jdplus.x12plus.base.api.CrossValidationSeasonalFilterOptions;

/**
 *
 * @author Jean Palate <jean.palate@nbb.be>
 */
@lombok.Value
@lombok.Builder
public class X11Context {
    
    @lombok.NonNull
    DecompositionMode mode;
    @lombok.NonNull
    Number period;
    double lowerSigma, upperSigma;
    
    IQuasiSymmetricFiltering trendFiltering;
    ISymmetricFiltering initialSeasonalFiltering, finalSeasonalFiltering;

    boolean crossValidation;
    CrossValidationTable crossValidationSelectionTable;
    CrossValidationSeasonalFilterOptions crossValidationSeasonalFilterOptions;
    int backcastHorizon, forecastHorizon;
    
    public static X11Context of(X11plusSpec spec, Number period){
        boolean cv = isCrossValidation(spec.getFinalSeasonalFilter());
        if (isCrossValidation(spec.getInitialSeasonalFilter()) && !cv) {
            throw new X11Exception("Cross validation requires the final seasonal filter to use CrossValidation");
        }
        if (cv && (!Double.isFinite(period.doubleValue()) || period.doubleValue() < 2
                || period.doubleValue() != period.intValue())) {
            throw new X11Exception("Cross validation requires an integer seasonal period of at least 2");
        }
        if (cv && (spec.getCrossValidationSelectionTable() == null || spec.getCrossValidationSeasonalFilterOptions() == null)) {
            throw new X11Exception("Missing cross validation configuration");
        }
        return X11Context.builder()
                .period(period)
                .mode(spec.getMode())
                .lowerSigma(spec.getLowerSigma())
                .upperSigma(spec.getUpperSigma())
                .trendFiltering((IQuasiSymmetricFiltering) FiltersToolkit.of(spec.getTrendFilter()))
                .initialSeasonalFiltering(filtering(spec.getInitialSeasonalFilter(), period))
                .finalSeasonalFiltering(filtering(spec.getFinalSeasonalFilter(), period))
                .crossValidation(cv)
                .crossValidationSelectionTable(spec.getCrossValidationSelectionTable())
                .crossValidationSeasonalFilterOptions(spec.getCrossValidationSeasonalFilterOptions())
                .backcastHorizon(horizon(spec.getBackcastHorizon(), period))
                .forecastHorizon(horizon(spec.getForecastHorizon(), period))
                .build();
    }

    private static boolean isCrossValidation(SeasonalFilterSpec spec) {
        return spec instanceof DefaultSeasonalFilterSpec ds && ds.getOption() == SeasonalFilterOption.CrossValidation;
    }

    private static ISymmetricFiltering filtering(SeasonalFilterSpec spec, Number period) {
        if (isCrossValidation(spec)) {
            return X11SeasonalFiltersFactory.crossValidationFilter(period.intValue(), SeasonalFilterOption.S3X9);
        }
        return X11SeasonalFiltersFactory.of(spec, period);
    }

    private static int horizon(int value, Number period) {
        return value < 0 ? -value * period.intValue() : value;
    }

    public static Builder builder() {
        Builder builder = new Builder();
        builder.mode = DecompositionMode.Multiplicative;
        builder.trendFiltering=LocalPolynomialFilters.of(LocalPolynomialFilterSpec.DEF_TREND_SPEC);
        
        builder.lowerSigma = 1.5;
        builder.upperSigma = 2.5;
        return builder;
    }

    public DoubleSeq remove(DoubleSeq l, DoubleSeq r) {
        if (mode == DecompositionMode.Multiplicative || mode == DecompositionMode.PseudoAdditive) {
            return DoubleSeq.onMapping(l.length(), i -> l.get(i) / r.get(i));
        } else {
            return DoubleSeq.onMapping(l.length(), i -> l.get(i) - r.get(i));
        }
    }

    public DoubleSeq add(DoubleSeq l, DoubleSeq r) {
        if (mode == DecompositionMode.Multiplicative || mode == DecompositionMode.PseudoAdditive) {
            return DoubleSeq.onMapping(l.length(), i -> l.get(i) * r.get(i));
        } else {
            return DoubleSeq.onMapping(l.length(), i -> l.get(i) + r.get(i));
        }
    }

    public void remove(DoubleSeq l, DoubleSeq r, DataBlock q) {
        if (mode == DecompositionMode.Multiplicative || mode == DecompositionMode.PseudoAdditive) {
            q.set(l, r, (x, y) -> x / y);
        } else {
            q.set(l, r, (x, y) -> x - y);
        }
    }

    public void add(DoubleSeq l, DoubleSeq r, DataBlock q) {
        if (mode == DecompositionMode.Multiplicative || mode == DecompositionMode.PseudoAdditive) {
            q.set(l, r, (x, y) -> x * y);
        } else {
            q.set(l, r, (x, y) -> x + y);
        }
    }
}
