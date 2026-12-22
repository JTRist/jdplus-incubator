# Incubator extensions for JDemetra+ v3

[![Download](https://img.shields.io/github/release/jdemetra/jdplus-incubator.svg)](https://github.com/jdemetra/jdplus-incubator/releases/latest)
[![Changes](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fjdemetra%2Fjdplus-incubator%2Fbadges%2Funreleased-changes.json)](https://github.com/jdemetra/jdplus-incubator/blob/develop/CHANGELOG.md)

Incubator extensions provide the highfreq, stl and sts plugins to [JDemetra+ v3](https://github.com/jdemetra/jdplus-main).

## X11+ seasonal filter cross validation

Set the initial and final X11 seasonal filters to `CrossValidation` to select a
classical seasonal filter using RMSE. In the X12+ desktop specification, select
the X11 seasonal type and `CrossValidation` as the final seasonal filter; the
initial filter is updated automatically. The additional properties select the
intermediate table (B3 by default) and the candidate group:

- `Default`: S3X3, S3X5, S3X9, S3X15.
- `All`: additionally S3X1.
- `Short`: S3X3, S3X5, S3X9.

Supported selection tables are B3, B4, B8, C4, C9, D4, D8 and D9. The selected
filter is reused for subsequent seasonal filtering. Before selection, CV filter
specifications use S3X9, as in Main. Existing fixed-filter defaults are unchanged.
Cross validation is restricted to integer seasonal periods of at least two;
generic filters, trend-filter selection and multi-period configuration are not
part of this feature.

The CV calculation follows Main's block replacement algorithm, including its
forecast/backcast indexing and unscored zero entries in the RMSE array. It is
not a past-only forecast validation scheme. Numerical equality with Main's
full decomposition is not expected because the filter implementations differ.
CV filtering also follows Main's short-series handling: fewer than five full
cycles use stable seasonal means; S3X15 requires at least twenty rounded-up
cycles. These rules apply to CV candidates and CV bootstrap filtering only;
existing fixed-filter behavior is unchanged. X12+ desktop processing failures
are recorded in the application log rather than discarded.

`RawX11Results` and `X11plusResults` expose `crossValidationResults`, keyed by
the selection table, with the selected filter, candidate scores, RMSE criterion
and score-array length (including unscored zeros). X11+ information extraction
also exposes these records under `cv.B3`, etc. No new workspace serialization
format is introduced; the existing X12+ file repository is unchanged.
In the X12+ desktop result tree, open **Decomposition (X11) > Final filters**
to see the CV selection table, selected seasonal filter and candidate RMSEs,
formatted to four decimal places as in Main. Only evaluated candidates are
listed; fixed-filter runs have no CV information.
