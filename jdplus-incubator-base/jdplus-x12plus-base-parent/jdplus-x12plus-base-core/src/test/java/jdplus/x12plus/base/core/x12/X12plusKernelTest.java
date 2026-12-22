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
package jdplus.x12plus.base.core.x12;

import jdplus.sa.base.api.benchmarking.SaBenchmarkingSpec;
import jdplus.toolkit.base.api.modelling.regular.ModellingSpec;
import jdplus.advancedsa.base.api.movingtd.TimeVaryingSpec;
import jdplus.x12plus.base.api.SeasonalFilterOption;
import jdplus.x12plus.base.api.X11plusSpec;
import tck.demetra.data.Data;
import jdplus.x12plus.base.api.X12plusSpec;
import org.junit.jupiter.api.Test;
import jdplus.toolkit.base.api.processing.ProcessingLog;
import java.util.concurrent.atomic.AtomicReference;
import jdplus.toolkit.base.api.timeseries.TsData;
import jdplus.sa.base.api.SaDictionaries;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 *
 * @author palatej
 */
public class X12plusKernelTest {

    public X12plusKernelTest() {
    }

    @Test
    public void testPreprocessing() {

        X12plusSpec spec = X12plusSpec.builder()
                .preprocessing(ModellingSpec.FULL)
                .x11(null)
                .benchmarking(SaBenchmarkingSpec.DEFAULT_DISABLED)
                .build();
        X12plusKernel kernel = X12plusKernel.of(spec, null);
        AtomicReference<Exception> error = new AtomicReference<>();
        X12plusResults rslt = kernel.process(Data.TS_ABS_RETAIL, new ProcessingLog() {
            @Override
            public void error(Exception ex) {
                error.set(ex);
                ex.printStackTrace();
            }
        });
        assertNotNull(rslt, () -> String.valueOf(error.get()));
    }

    @Test
    public void testTimeVaryingTD() {

       X11plusSpec x11 = X11plusSpec.createDefault(true, 12, SeasonalFilterOption.S3X5)
                .toBuilder()
                .backcastHorizon(-1)
                .forecastHorizon(-1)
                .build();
        X12plusSpec spec = X12plusSpec.builder()
                .preprocessing(ModellingSpec.FULL)
                .movingTradingDays(TimeVaryingSpec.DEF_SPEC)
                .x11(x11)
                .benchmarking(SaBenchmarkingSpec.DEFAULT_DISABLED)
                .build();
        X12plusKernel kernel = X12plusKernel.of(spec, null);
        X12plusResults rslt = kernel.process(Data.TS_ABS_RETAIL, null);
//        System.out.println(rslt.getMtdCorrection().getTdCoefficients());
    }

    @Test
    public void testNoPreprocessing() {
        X12plusSpec spec = X12plusSpec.builder()
                .preprocessing(ModellingSpec.DISABLED)
                .x11(X11plusSpec.createDefault(true, 12, SeasonalFilterOption.S3X5))
                .benchmarking(SaBenchmarkingSpec.DEFAULT_DISABLED)
                .build();

        X12plusKernel kernel = X12plusKernel.of(spec, null);
        X12plusResults rslt = kernel.process(Data.TS_ABS_RETAIL, null);
     }

    @Test
    public void testShortSeriesResults() {
        TsData data = TsData.ofInternal(Data.TS_ABS_RETAIL.getStart(),
                Data.TS_ABS_RETAIL.getValues().extract(0, 93).toArray());
        for (ModellingSpec preprocessing : new ModellingSpec[]{ModellingSpec.FULL, ModellingSpec.DISABLED}) {
            for (SeasonalFilterOption option : new SeasonalFilterOption[]{SeasonalFilterOption.S3X5, SeasonalFilterOption.CrossValidation}) {
                X12plusSpec spec = X12plusSpec.builder()
                        .preprocessing(preprocessing)
                        .x11(X11plusSpec.createDefault(true, 12, option))
                        .build();
                X12plusResults result = X12plusKernel.of(spec, null).process(data, new ProcessingLog() {
                    @Override
                    public void error(Exception error) {
                        throw new AssertionError(error);
                    }
                });
                assertNotNull(result, option.name());
                TsData adjusted = result.getData(SaDictionaries.SA, TsData.class);
                assertNotNull(adjusted, option.name());
                assertEquals(data.getDomain(), adjusted.getDomain());
                assertNotNull(result.getData(SaDictionaries.T, TsData.class));
            }
        }
    }

    public static void main(String[] args) {
        X12plusSpec spec = X12plusSpec.builder()
                .preprocessing(ModellingSpec.FULL)
                .x11(X11plusSpec.createDefault(true, 12, SeasonalFilterOption.S3X5))
                .benchmarking(SaBenchmarkingSpec.DEFAULT_DISABLED)
                .build();

        long t0 = System.currentTimeMillis();
        for (int i = 0; i < 1000; ++i) {
            X12plusKernel kernel = X12plusKernel.of(spec, null);
            X12plusResults rslt = kernel.process(Data.TS_PROD, null);
        }
        long t1 = System.currentTimeMillis();
        System.out.println(t1 - t0);
    }

}
