package com.archivalia.fine.repository;

import com.archivalia.fine.model.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    List<NotificationLog> findByUserIdOrderBySentAtDesc(String userId);
    List<NotificationLog> findAllByOrderBySentAtDesc();
}
