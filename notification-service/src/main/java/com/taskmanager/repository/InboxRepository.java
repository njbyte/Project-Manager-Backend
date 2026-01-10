package com.taskmanager.repository;


import com.taskmanager.model.InboxEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface InboxRepository extends JpaRepository<InboxEntry, Long> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    @Modifying
    @Query("update InboxEntry i set i.status = :status, i.lastError = :err where i.idempotencyKey = :key")
    void markStatus(@Param("key") String idempotencyKey,
                    @Param("status") String status,
                    @Param("err") String lastError);
}
