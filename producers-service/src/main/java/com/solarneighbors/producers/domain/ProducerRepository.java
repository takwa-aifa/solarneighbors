package com.solarneighbors.producers.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProducerRepository extends JpaRepository<Producer, Long> {
    boolean existsByGridConnectionId(String gridConnectionId);
}
