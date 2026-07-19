package com.coworking.api.service.impl;

import com.coworking.api.domain.Space;
import com.coworking.api.dto.request.SpaceRequest;
import com.coworking.api.exception.DuplicateResourceException;
import com.coworking.api.exception.ResourceInUseException;
import com.coworking.api.exception.ResourceNotFoundException;
import com.coworking.api.repository.SpaceRepository;
import com.coworking.api.service.ReservationService;
import com.coworking.api.service.SpaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SpaceServiceImpl implements SpaceService {

    private final SpaceRepository spaceRepository;
    private final ReservationService reservationService;

    @Override
    @Transactional
    @SuppressWarnings("null")
    public Space create(SpaceRequest request) {
        if (spaceRepository.existsByNameAndLocation(request.name(), request.location())) {
            throw new DuplicateResourceException(
                    "Ya existe un espacio '" + request.name() + "' en la ubicacion '" + request.location() + "'");
        }

        Space space = Space.builder()
                .name(request.name())
                .type(request.type())
                .capacity(request.capacity())
                .location(request.location())
                .hourlyRate(request.hourlyRate())
                .active(true)
                .build();
        return spaceRepository.save(space);
    }

    @Override
    public List<Space> findAll() {
        return spaceRepository.findAll();
    }

    @Override
    @SuppressWarnings("null")
    public Space findById(Long id) {
        return spaceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Espacio no encontrado con id " + id));
    }

    @Override
    @Transactional
    public Space update(Long id, SpaceRequest request) {
        Space space = findById(id);

        if (spaceRepository.existsByNameAndLocationAndIdNot(request.name(), request.location(), id)) {
            throw new DuplicateResourceException(
                    "Ya existe un espacio '" + request.name() + "' en la ubicacion '" + request.location() + "'");
        }

        space.setName(request.name());
        space.setType(request.type());
        space.setCapacity(request.capacity());
        space.setLocation(request.location());
        space.setHourlyRate(request.hourlyRate());
        return spaceRepository.save(space);
    }

    @Override
    @Transactional
    public Space setActive(Long id, boolean active) {
        Space space = findById(id);
        space.setActive(active);
        return spaceRepository.save(space);
    }

    @Override
    @Transactional
    @SuppressWarnings("null")
    public void delete(Long id) {
        Space space = findById(id);

        if (reservationService.existsForSpace(id)) {
            throw new ResourceInUseException(
                    "No se puede eliminar el espacio '" + space.getName() + "' porque tiene reservas asociadas. "
                            + "Considera desactivarlo en su lugar (PATCH /spaces/" + id + "/deactivate).");
        }

        spaceRepository.delete(space);
    }
}