/*
 * Copyright 2026 National Bank of Belgium
 * Licensed under the EUPL, Version 1.2 or subsequent versions approved by the European Commission.
 * https://joinup.ec.europa.eu/software/page/eupl
 * Provided WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND.
 */
package jdplus.x12plus.base.core;

import java.util.EnumMap;
import java.util.Map;
import jdplus.toolkit.base.api.data.DoubleSeq;
import jdplus.toolkit.base.core.math.linearfilters.IFiltering;
import jdplus.x12plus.base.api.CrossValidationTable;

final class SeasonalFilterSelection {

    private IFiltering selected;
    private final Map<CrossValidationTable, CrossValidation.Result> results = new EnumMap<>(CrossValidationTable.class);

    IFiltering filter(X11Context context, CrossValidationTable table, DoubleSeq series, boolean initial) {
        if (context.isCrossValidation() && selected == null && table == context.getCrossValidationSelectionTable()) {
            CrossValidation.Result result = CrossValidation.process(series, context);
            results.put(table, result);
            selected = X11SeasonalFiltersFactory.crossValidationFilter(context.getPeriod().intValue(), result.getSelectedFilter());
        }
        return selected != null ? selected : initial ? context.getInitialSeasonalFiltering() : context.getFinalSeasonalFiltering();
    }

    Map<CrossValidationTable, CrossValidation.Result> getResults() {
        return Map.copyOf(results);
    }
}
