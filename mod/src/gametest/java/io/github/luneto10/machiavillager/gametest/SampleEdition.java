package io.github.luneto10.machiavillager.gametest;

import io.github.luneto10.machiavillager.domain.bridge.GazetteSection;
import io.github.luneto10.machiavillager.minecraft.gazette.GazetteData;
import java.util.List;

final class SampleEdition {

    private SampleEdition() {}

    static GazetteData.Edition number(int number) {
        return new GazetteData.Edition(
                12,
                number,
                List.of(
                        new GazetteSection(
                                GazetteSection.Kind.FRONT,
                                "Bread output is up. So is loyalty. The Empire thanks its bakers."),
                        new GazetteSection(
                                GazetteSection.Kind.PALACE,
                                "His Excellency watched a new wall go up and found it nearly straight."),
                        new GazetteSection(GazetteSection.Kind.WANTED, "Joca owes the Empire 12 emeralds.")));
    }
}
