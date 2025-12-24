package com.taskmanager.repository;



import com.taskmanager.model.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;


public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {}
