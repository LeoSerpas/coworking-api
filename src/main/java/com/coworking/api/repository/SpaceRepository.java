package com.coworking.api.repository;

import com.coworking.api.domain.Space;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpaceRepository extends JpaRepository<Space, Long> {

    boolean existsByNameAndLocation(String name, String location);

    boolean existsByNameAndLocationAndIdNot(String name, String location, Long id);
}