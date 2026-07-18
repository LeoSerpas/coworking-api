package com.coworking.api.mapper;

import com.coworking.api.domain.Reservation;
import com.coworking.api.dto.response.ReservationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    @Mapping(source = "space.id", target = "spaceId")
    @Mapping(source = "space.name", target = "spaceName")
    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.username", target = "username")
    ReservationResponse toResponse(Reservation reservation);
}