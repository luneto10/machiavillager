package io.github.luneto10.machiavillager.domain.debt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class LastRequestTest {
    private static final UUID DEBTOR = UUID.fromString("0c1d2e3f-4a5b-4c6d-8e7f-9a0b1c2d3e4f");

    @Test
    void aFailedRequestKeepsWhatWasStillOwed() {
        Debt debt = new Debt(3, DEBTOR, "Luciano", DebtItem.BREAD, 10, 4, 0L);

        assertEquals(new LastRequest(RequestOutcome.FAILED, DebtItem.BREAD, 6), LastRequest.failed(debt));
    }

    @Test
    void aDeliveredRequestKeepsTheWholeAmount() {
        Debt paid = new Debt(3, DEBTOR, "Luciano", DebtItem.WHEAT, 16, 16, 0L);

        assertEquals(new LastRequest(RequestOutcome.DELIVERED, DebtItem.WHEAT, 16), LastRequest.delivered(paid));
    }

    @Test
    void theNewsCarriesOnlyTheItemAndTheOutcome() {
        LastRequest mark = new LastRequest(RequestOutcome.FAILED, DebtItem.COAL, 3);

        assertEquals(new RequestNews(DebtItem.COAL, RequestOutcome.FAILED), mark.news());
    }

    @Test
    void aNegativeAmountIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> new LastRequest(RequestOutcome.FAILED, DebtItem.BREAD, -1));
    }
}
