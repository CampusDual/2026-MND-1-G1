package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.ClientGroomingNotificationEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Consultas de avisos de peluquería B2B aisladas por guardería cliente.
 */
public interface ClientGroomingNotificationRepository
        extends JpaRepository<ClientGroomingNotificationEntity, Long> {

    @EntityGraph(attributePaths = {"request", "request.dog", "request.services"})
    @Query("""
            SELECT notification FROM ClientGroomingNotificationEntity notification
            WHERE notification.request.customerCenter.id = :centerId
            ORDER BY notification.createdAt DESC, notification.id DESC
            """)
    List<ClientGroomingNotificationEntity> findAllForClientCenter(@Param("centerId") Long centerId);

    @Query("""
            SELECT COUNT(notification) FROM ClientGroomingNotificationEntity notification
            WHERE notification.request.customerCenter.id = :centerId
              AND notification.readAt IS NULL
            """)
    long countUnreadForClientCenter(@Param("centerId") Long centerId);

    @EntityGraph(attributePaths = {"request", "request.dog", "request.services"})
    @Query("""
            SELECT notification FROM ClientGroomingNotificationEntity notification
            WHERE notification.id = :notificationId
              AND notification.request.customerCenter.id = :centerId
            """)
    Optional<ClientGroomingNotificationEntity> findVisibleNotification(
            @Param("notificationId") Long notificationId,
            @Param("centerId") Long centerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"request", "request.dog", "request.services"})
    @Query("""
            SELECT notification FROM ClientGroomingNotificationEntity notification
            WHERE notification.id = :notificationId
              AND notification.request.customerCenter.id = :centerId
            """)
    Optional<ClientGroomingNotificationEntity> findVisibleNotificationForUpdate(
            @Param("notificationId") Long notificationId,
            @Param("centerId") Long centerId
    );
}
