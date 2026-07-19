package com.coworking.api.service;

import com.coworking.api.domain.Reservation;
import com.coworking.api.dto.request.ReservationRequest;

import java.util.List;

public interface ReservationService {

    Reservation create(ReservationRequest request, String username);

    List<Reservation> findMine(String username);

    List<Reservation> findAll();

    Reservation findById(Long id, String username, boolean isAdmin);

    Reservation cancel(Long id, String username, boolean isAdmin);

    Reservation confirm(Long id, String username, boolean isAdmin);

    void cancelAllActiveForUser(Long userId); // Para cancelar reservas automaticamente de usuarios que se deshabilitaron.

    boolean existsForSpace(Long spaceId);
    
    boolean existsForUser(Long userId);
}