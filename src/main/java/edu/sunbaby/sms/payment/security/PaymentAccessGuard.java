package edu.sunbaby.sms.payment.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Enforces student/parent ownership for payment records and receipt uploads.
 */
@Component("paymentAccessGuard")
public class PaymentAccessGuard {

    public boolean canAccessStudentPayments(Authentication authentication, String studentId) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return false;
        }
        if (principal.roles().contains("ROLE_ADMIN")) {
            return true;
        }
        return principal.linkedStudentIds() != null && principal.linkedStudentIds().contains(studentId);
    }

    public boolean isAdminOrOwner(Authentication authentication, String studentId) {
        return canAccessStudentPayments(authentication, studentId);
    }
}
