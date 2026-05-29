package com.xiuxian.game.common.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger("security-audit");

    public void record(String eventType, String subject, String detail) {
        log.info(
                "security_audit event={} subject={} detail={}",
                sanitize(eventType),
                sanitize(subject),
                sanitize(detail)
        );
    }

    private String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "-";
        }
        return value.replaceAll("[\\r\\n\\t]", "_");
    }
}
