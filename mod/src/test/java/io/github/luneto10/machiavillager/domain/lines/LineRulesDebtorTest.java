package io.github.luneto10.machiavillager.domain.lines;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LineRulesDebtorTest {

    @Test
    void debtorMutter_mustNameThePlayerAndNoOtherBrace() {
        assertTrue(LineRules.isValidLineFor(LineKind.MUTTER, LineSituation.DEBTOR_NEAR, "{player}, the coin is owed."));
        assertFalse(LineRules.isValidLineFor(LineKind.MUTTER, LineSituation.DEBTOR_NEAR, "The coin is owed."));
        assertFalse(LineRules.isValidLineFor(LineKind.MUTTER, LineSituation.DEBTOR_NEAR, "{player} owes {x}."));
    }

    @Test
    void otherMutterPools_stayBraceless() {
        assertFalse(LineRules.isValidLineFor(LineKind.MUTTER, LineSituation.NIGHT, "{player} is out late."));
        assertTrue(LineRules.isValidLineFor(LineKind.MUTTER, LineSituation.NIGHT, "The night is long."));
    }
}
