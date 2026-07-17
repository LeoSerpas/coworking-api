package com.coworking.api.mapper;

import com.coworking.api.domain.User;
import com.coworking.api.dto.response.UserResponse;
import org.mapstruct.Mapper;

/**
 * MapStruct genera la implementacion de esta interfaz en tiempo de
 * compilacion (revisa target/generated-sources despues de compilar para
 * verlo). Como los nombres de los campos de User y UserResponse
 * coinciden exactamente (id, name, username, email, role, enabled,
 * createdAt), no hace falta ninguna anotacion @Mapping adicional.
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}