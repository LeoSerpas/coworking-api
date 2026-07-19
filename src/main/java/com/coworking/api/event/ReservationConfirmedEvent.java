package com.coworking.api.event;

import com.coworking.api.domain.Reservation;

public record ReservationConfirmedEvent(Reservation reservation) {
}