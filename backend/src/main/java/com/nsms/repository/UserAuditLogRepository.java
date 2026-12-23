package com.nsms.repository;

import com.nsms.domain.UserAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAuditLogRepository extends JpaRepository<UserAuditLog, Long> {
    Optional<UserAuditLog> findFirstByUsernameOrderByCreatedAtDesc(String username);
}
