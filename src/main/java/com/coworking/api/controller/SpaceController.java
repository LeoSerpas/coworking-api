package com.coworking.api.controller;

import com.coworking.api.domain.Space;
import com.coworking.api.dto.request.SpaceRequest;
import com.coworking.api.dto.response.SpaceResponse;
import com.coworking.api.mapper.SpaceMapper;
import com.coworking.api.service.SpaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/spaces")
@RequiredArgsConstructor
@Tag(name = "Espacios", description = "Gestion de espacios de coworking")
public class SpaceController {

    private final SpaceService spaceService;
    private final SpaceMapper spaceMapper;

    @Operation(summary = "Listar todos los espacios")
    @GetMapping
    public ResponseEntity<List<SpaceResponse>> findAll() {
        List<SpaceResponse> response = spaceService.findAll().stream()
                .map(spaceMapper::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Ver un espacio por id")
    @GetMapping("/{id}")
    public ResponseEntity<SpaceResponse> findById(@PathVariable Long id) {
        Space space = spaceService.findById(id);
        return ResponseEntity.ok(spaceMapper.toResponse(space));
    }

    @Operation(summary = "Crear un espacio (solo ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<SpaceResponse> create(@Valid @RequestBody SpaceRequest request) {
        Space space = spaceService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(spaceMapper.toResponse(space));
    }

    @Operation(summary = "Actualizar un espacio (solo ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<SpaceResponse> update(@PathVariable Long id,
                                                 @Valid @RequestBody SpaceRequest request) {
        Space space = spaceService.update(id, request);
        return ResponseEntity.ok(spaceMapper.toResponse(space));
    }

    @Operation(summary = "Desactivar un espacio (solo ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<SpaceResponse> deactivate(@PathVariable Long id) {
        Space space = spaceService.setActive(id, false);
        return ResponseEntity.ok(spaceMapper.toResponse(space));
    }

    @Operation(summary = "Activar un espacio (solo ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/activate")
    public ResponseEntity<SpaceResponse> activate(@PathVariable Long id) {
        Space space = spaceService.setActive(id, true);
        return ResponseEntity.ok(spaceMapper.toResponse(space));
    }

    @Operation(summary = "Eliminar un espacio (solo ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        spaceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}