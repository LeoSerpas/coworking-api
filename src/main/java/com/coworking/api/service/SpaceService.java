package com.coworking.api.service;

import com.coworking.api.domain.Space;
import com.coworking.api.dto.request.SpaceRequest;

import java.util.List;

public interface SpaceService {

    Space create(SpaceRequest request);

    List<Space> findAll();

    Space findById(Long id);

    Space update(Long id, SpaceRequest request);

    Space setActive(Long id, boolean active);

    void delete(Long id);

}