package ru.study.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.study.notification.entity.NotificationEntity;

import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {
    List<NotificationEntity> findAllByEmail(String email);
}