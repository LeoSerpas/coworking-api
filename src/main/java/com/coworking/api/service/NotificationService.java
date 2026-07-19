package com.coworking.api.service;

import com.coworking.api.domain.Reservation;

public interface NotificationService {

    void sendReservationConfirmedEmail(Reservation reservation);
}