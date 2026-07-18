package com.coworking.api.mapper;

import com.coworking.api.domain.Space;
import com.coworking.api.dto.response.SpaceResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SpaceMapper {

    SpaceResponse toResponse(Space space);
}