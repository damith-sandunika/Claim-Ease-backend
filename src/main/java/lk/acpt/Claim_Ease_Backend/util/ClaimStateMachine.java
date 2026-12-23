package lk.acpt.Claim_Ease_Backend.util;

import lk.acpt.Claim_Ease_Backend.entity.enums.ClaimStatus;
import lk.acpt.Claim_Ease_Backend.exception.BusinessRuleException;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Strict Action-Based State Machine for ClaimStatus transitions.
 * Prevents illegal status jumps (e.g. PAID -> REPORTED or REJECTED -> APPROVED).
 */
public final class ClaimStateMachine {

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED = new EnumMap<>(ClaimStatus.class);

    static {
        ALLOWED.put(ClaimStatus.REPORTED, EnumSet.of(
                ClaimStatus.ASSESSOR_ASSIGNED, ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.ASSESSOR_ASSIGNED, EnumSet.of(
                ClaimStatus.ASSESSMENT_SUBMITTED, ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.ASSESSMENT_SUBMITTED, EnumSet.of(
                ClaimStatus.UNDER_REVIEW, ClaimStatus.ESTIMATES_REQUESTED, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.UNDER_REVIEW, EnumSet.of(
                ClaimStatus.ASSESSOR_ASSIGNED, ClaimStatus.ESTIMATES_REQUESTED, ClaimStatus.PENDING_APPROVAL, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.ESTIMATES_REQUESTED, EnumSet.of(
                ClaimStatus.ESTIMATES_SUBMITTED, ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.ESTIMATES_SUBMITTED, EnumSet.of(
                ClaimStatus.ESTIMATES_REQUESTED, ClaimStatus.PENDING_APPROVAL, ClaimStatus.APPROVED, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.PENDING_APPROVAL, EnumSet.of(
                ClaimStatus.APPROVED, ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.APPROVED, EnumSet.of(
                ClaimStatus.FINAL_BILL_SUBMITTED, ClaimStatus.PAID, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.FINAL_BILL_SUBMITTED, EnumSet.of(
                ClaimStatus.PAID, ClaimStatus.REJECTED));
        ALLOWED.put(ClaimStatus.PAID, EnumSet.noneOf(ClaimStatus.class));
        ALLOWED.put(ClaimStatus.REJECTED, EnumSet.noneOf(ClaimStatus.class));
    }

    private ClaimStateMachine() {}

    public static boolean canTransition(ClaimStatus from, ClaimStatus to) {
        if (from == null || to == null) return false;
        if (from == to) return true;
        return ALLOWED.getOrDefault(from, EnumSet.noneOf(ClaimStatus.class)).contains(to);
    }

    public static void assertTransitionAllowed(ClaimStatus from, ClaimStatus to) {
        if (!canTransition(from, to)) {
            throw new BusinessRuleException(
                    "Invalid claim status transition: cannot move from " + from + " to " + to
            );
        }
    }
}
