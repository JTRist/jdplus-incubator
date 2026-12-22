package jdplus.x12plus.desktop.plugin.x12.ui;

import jdplus.x12plus.base.api.CrossValidationTable;
import jdplus.x12plus.base.api.CrossValidationSeasonalFilterOptions;
import jdplus.x12plus.base.api.SeasonalFilterOption;
import jdplus.x12plus.base.api.X11plusSpec;
import jdplus.x12plus.base.api.X12plusSpec;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class X11plusSpecUITest {

    @Test
    void switchesBothFiltersAndExposesSettingsOnlyForCrossValidation() {
        X12plusSpecRoot root = new X12plusSpecRoot(X12plusSpec.builder()
                .x11(X11plusSpec.createDefault(false, 12, SeasonalFilterOption.S3X5)).build(), false);
        X11plusSpecUI ui = new X11plusSpecUI(root);
        int fixedProperties = ui.getProperties().size();
        ui.setX11FinalSeasonalFilter(SeasonalFilterOption.CrossValidation);
        assertEquals(SeasonalFilterOption.CrossValidation, ui.getX11InitialSeasonalFilter());
        assertEquals(fixedProperties + 2, ui.getProperties().size());
        ui.setCrossValidationSelectionTable(CrossValidationTable.D9);
        ui.setCrossValidationSeasonalFilterOptions(CrossValidationSeasonalFilterOptions.All);
        assertEquals(CrossValidationTable.D9, root.getCore().getX11().getCrossValidationSelectionTable());
        assertEquals(CrossValidationSeasonalFilterOptions.All, root.getCore().getX11().getCrossValidationSeasonalFilterOptions());
        ui.setX11FinalSeasonalFilter(SeasonalFilterOption.S3X3);
        assertEquals(SeasonalFilterOption.S3X3, ui.getX11InitialSeasonalFilter());
        assertEquals(fixedProperties, ui.getProperties().size());
    }
}
