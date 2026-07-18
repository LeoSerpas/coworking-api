package com.coworking.api.repository;

import com.coworking.api.domain.Space;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SpaceRepository extends JpaRepository<Space, Long> {

    boolean existsByNameAndLocation(String name, String location);

    boolean existsByNameAndLocationAndIdNot(String name, String location, Long id);

    /**
     * Trae el espacio y BLOQUEA esa fila hasta que termine la transaccion
     * actual (SELECT ... FOR UPDATE a nivel de PostgreSQL). Cualquier otra
     * transaccion que intente leer este mismo espacio con este mismo
     * metodo tiene que ESPERAR a que la primera termine. Es la pieza
     * central que evita que dos reservas solapadas se cuelen por una
     * condicion de carrera (ver ReservationServiceImpl.create()).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Space s WHERE s.id = :id")
    Optional<Space> findByIdForUpdate(@Param("id") Long id);
}