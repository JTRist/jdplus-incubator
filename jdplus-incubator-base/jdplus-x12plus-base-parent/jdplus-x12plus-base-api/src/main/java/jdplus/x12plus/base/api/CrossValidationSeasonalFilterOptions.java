/*
 * Copyright 2026 National Bank of Belgium
 * Licensed under the EUPL, Version 1.2 or subsequent versions approved by the European Commission.
 * https://joinup.ec.europa.eu/software/page/eupl
 * Provided WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND.
 */
package jdplus.x12plus.base.api;

public enum CrossValidationSeasonalFilterOptions {
    All(new SeasonalFilterOption[]{SeasonalFilterOption.S3X1, SeasonalFilterOption.S3X3, SeasonalFilterOption.S3X5, SeasonalFilterOption.S3X9, SeasonalFilterOption.S3X15}),
    Default(new SeasonalFilterOption[]{SeasonalFilterOption.S3X3, SeasonalFilterOption.S3X5, SeasonalFilterOption.S3X9, SeasonalFilterOption.S3X15}),
    Short(new SeasonalFilterOption[]{SeasonalFilterOption.S3X3, SeasonalFilterOption.S3X5, SeasonalFilterOption.S3X9});

    private final SeasonalFilterOption[] value;

    CrossValidationSeasonalFilterOptions(SeasonalFilterOption[] value) {
        this.value = value;
    }

    public SeasonalFilterOption[] getValue() {
        return value.clone();
    }
}
