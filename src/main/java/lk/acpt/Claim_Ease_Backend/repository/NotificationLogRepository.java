package lk.acpt.Claim_Ease_Backend.repository;

import lk.acpt.Claim_Ease_Backend.entity.NotificationLog;
import lk.acpt.Claim_Ease_Backend.entity.enums.NotificationChannel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    List<NotificationLog> findTop200ByOrderByCreatedAtDesc();
    List<NotificationLog> findTop200ByChannelOrderByCreatedAtDesc(NotificationChannel channel);
    Page<NotificationLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<NotificationLog> findByChannelOrderByCreatedAtDesc(NotificationChannel channel, Pageable pageable);
}
