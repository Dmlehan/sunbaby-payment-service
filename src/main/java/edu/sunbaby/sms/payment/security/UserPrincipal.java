package edu.sunbaby.sms.payment.security;

import java.util.List;

public record UserPrincipal(
        String userId,
        String email,
        List<String> roles,
        List<String> linkedStudentIds
) {}
