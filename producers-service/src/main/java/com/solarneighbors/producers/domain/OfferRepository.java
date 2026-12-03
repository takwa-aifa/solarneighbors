package com.solarneighbors.producers.domain;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    List<Offer> findByProducerId(Long producerId);

    List<Offer> findByStatusIn(Collection<OfferStatus> statuses);
}
