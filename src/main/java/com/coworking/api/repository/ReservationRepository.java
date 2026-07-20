package com.coworking.api.repository;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * Trae las reservas de un usuario que esten en alguno de los estados
     * dados. Se usa para la cancelacion en cascada al deshabilitar un
     * usuario (ver UserServiceImpl.setEnabled): se cancelan sus reservas
     * PENDING y CONFIRMED, para liberar esos horarios de inmediato.
     */
    List<Reservation> findByUserIdAndStatusIn(Long userId, List<ReservationStatus> statuses);
    
    /**
     * Evita que un espacio o usuario sea eliminado si todavia tiene reservas
     * activas (PENDING/CONFIRMED) asociadas. 
     */
    boolean existsBySpaceId(Long spaceId);
    boolean existsByUserId(Long userId);

    /**
     * JOIN FETCH trae Space y User en la MISMA consulta SQL (un solo
     * JOIN), en vez de que Hibernate dispare una consulta adicional por
     * cada reserva al acceder a reservation.getSpace()/getUser() (el
     * clasico problema N+1: 1 consulta para las reservas + N consultas,
     * una por cada relacion accedida). Necesario porque estas relaciones
     * son LAZY por defecto y "open-in-view" esta deshabilitado, asi que
     * hay que traerlas explicitamente DENTRO de la transaccion si el DTO
     * las va a necesitar (spaceName, username).
     */
    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.space
            JOIN FETCH r.user
            WHERE r.id = :id
            """)
    Optional<Reservation> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.space
            JOIN FETCH r.user
            WHERE r.user.id = :userId
            ORDER BY r.startTime DESC
            """)
    List<Reservation> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.space
            JOIN FETCH r.user
            ORDER BY r.startTime DESC
            """)
    List<Reservation> findAllWithDetails();

    /**
     * Devuelve las reservas de un espacio que se SOLAPAN con el rango
     * [startTime, endTime) dado, ignorando las que ya estan canceladas
     * (una reserva cancelada no debe bloquear el horario).
     *
     * Condicion de solapamiento entre dos intervalos [a, b) y [c, d):
     * se solapan si (a < d) Y (b > c). No necesita JOIN FETCH: solo se
     * usa para verificar existencia, nunca se exponen sus campos de
     * Space/User en un DTO.
     */
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.space.id = :spaceId
              AND r.status <> com.coworking.api.domain.ReservationStatus.CANCELLED
              AND r.startTime < :endTime
              AND r.endTime > :startTime
            """)
    List<Reservation> findOverlapping(@Param("spaceId") Long spaceId,
                                       @Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime);

    /**
     * Trae las reservas CONFIRMED o COMPLETED que se solapan con el rango
     * dado, para TODOS los espacios de una sola vez (con JOIN FETCH del
     * espacio, para poder agrupar por nombre sin N+1). Solo estas dos
     * estados cuentan como ocupacion "real": PENDING y PENDING_PAYMENT son
     * provisionales (todavia no garantizadas), y CANCELLED obviamente no
     * ocupo el espacio de verdad.
     */
    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.space
            WHERE r.status IN (com.coworking.api.domain.ReservationStatus.CONFIRMED,
                            com.coworking.api.domain.ReservationStatus.COMPLETED)
            AND r.startTime < :rangeEnd
            AND r.endTime > :rangeStart
            """)
    List<Reservation> findConfirmedOrCompletedOverlapping(@Param("rangeStart") LocalDateTime rangeStart,
                                                                @Param("rangeEnd") LocalDateTime rangeEnd);
}