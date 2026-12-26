package lk.acpt.Claim_Ease_Backend.util;

import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClaimStateMachineTest {

    @Test
    void allowsValidLifecycleTransitions() {
        assertTrue(ClaimStateMachine.canTransition(ClaimStatus.REPORTED, ClaimStatus.ASSESSOR_ASSIGNED));
        assertTrue(ClaimStateMachine.canTransition(ClaimStatus.ASSESSOR_ASSIGNED, ClaimStatus.ASSESSMENT_SUBMITTED));
        assertTrue(ClaimStateMachine.canTransition(ClaimStatus.ESTIMATES_SUBMITTED, ClaimStatus.PENDING_APPROVAL));
        assertTrue(ClaimStateMachine.canTransition(ClaimStatus.PENDING_APPROVAL, ClaimStatus.APPROVED));
        assertTrue(ClaimStateMachine.canTransition(ClaimStatus.APPROVED, ClaimStatus.FINAL_BILL_SUBMITTED));
        assertTrue(ClaimStateMachine.canTransition(ClaimStatus.FINAL_BILL_SUBMITTED, ClaimStatus.PAID));
    }

    @Test
    void blocksIllegalTerminalTransitions() {
        assertThrows(BusinessRuleException.class,
                () -> ClaimStateMachine.assertTransitionAllowed(ClaimStatus.PAID, ClaimStatus.REPORTED));
        assertThrows(BusinessRuleException.class,
                () -> ClaimStateMachine.assertTransitionAllowed(ClaimStatus.REJECTED, ClaimStatus.APPROVED));
        assertThrows(BusinessRuleException.class,
                () -> ClaimStateMachine.assertTransitionAllowed(ClaimStatus.REPORTED, ClaimStatus.PAID));
    }

    @Test
    void sequentialNumberGeneratorIncrementsCleanlyFromOne() {
        assertEquals("POL-1", ClaimNumberGenerator.nextCode("POL-", List.of()));
        assertEquals("POL-4", ClaimNumberGenerator.nextCode("POL-", List.of("POL-1", "POL-3", "POL-2026-100001")));
        assertEquals("CLM-2", ClaimNumberGenerator.nextCode("CLM-", List.of("CLM-1")));
    }
}
