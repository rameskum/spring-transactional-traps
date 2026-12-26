package com.example.traps;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditLogRepository audits;

    public AuditService(AuditLogRepository audits) {
        this.audits = audits;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveAudit(String message) {
        save(message);
    }

    @Transactional
    public void saveAuditRequiredAndFail(String message) {
        save(message);
        throw new IllegalStateException("audit failed");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveAuditAndFail(String message) {
        save(message);
        throw new IllegalStateException("audit failed");
    }

    private void save(String message) {
        AuditLog log = new AuditLog();
        log.message = message;
        audits.save(log);
    }
}
