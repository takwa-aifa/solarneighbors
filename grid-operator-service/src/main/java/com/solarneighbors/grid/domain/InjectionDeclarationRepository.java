package com.solarneighbors.grid.domain;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InjectionDeclarationRepository extends JpaRepository<InjectionDeclaration, Long> {
    Optional<InjectionDeclaration> findByExchangeReference(String exchangeReference);
}
