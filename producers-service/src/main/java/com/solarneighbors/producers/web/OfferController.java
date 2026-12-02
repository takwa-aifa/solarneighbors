package com.solarneighbors.producers.web;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.solarneighbors.producers.domain.Offer;
import com.solarneighbors.producers.domain.OfferRepository;
import com.solarneighbors.producers.domain.OfferStatus;
import com.solarneighbors.producers.domain.Producer;
import com.solarneighbors.producers.domain.ProducerRepository;
import com.solarneighbors.producers.web.Dtos.OfferView;
import com.solarneighbors.producers.web.Dtos.QuantityRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/offers")
@Tag(name = "Offers", description = "Surplus energy offers (marketplace)")
public class OfferController {

    private final OfferRepository offers;
    private final ProducerRepository producers;

    public OfferController(OfferRepository offers, ProducerRepository producers) {
        this.offers = offers;
        this.producers = producers;
    }

    @GetMapping
    @Operation(summary = "List offers; by default only those still open (AVAILABLE, PARTIALLY_SOLD)")
    public List<OfferView> list(@RequestParam(defaultValue = "false") boolean all) {
        List<Offer> list = all ? offers.findAll()
                : offers.findByStatusIn(EnumSet.of(OfferStatus.AVAILABLE, OfferStatus.PARTIALLY_SOLD));
        Map<Long, Producer> byId = producers.findAll().stream()
                .collect(Collectors.toMap(p -> p.id, Function.identity()));
        return list.stream().map(o -> OfferView.of(o, byId.get(o.producerId))).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an offer with its producer information")
    public OfferView get(@PathVariable Long id) {
        Offer o = find(id);
        return OfferView.of(o, producers.findById(o.producerId).orElse(null));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel an offer")
    public OfferView cancel(@PathVariable Long id) {
        Offer o = find(id);
        o.status = OfferStatus.CANCELLED;
        return OfferView.of(offers.save(o), producers.findById(o.producerId).orElse(null));
    }

    @PostMapping("/{id}/reservations")
    @Transactional
    @Operation(summary = "Reserve kWh on an offer (called by the Exchanges service)")
    public OfferView reserve(@PathVariable Long id, @Valid @RequestBody QuantityRequest request) {
        Offer o = find(id);
        if (o.status == OfferStatus.CANCELLED || o.status == OfferStatus.SOLD_OUT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer " + id + " is " + o.status);
        }
        if (request.quantityKwh() > o.remainingKwh + 1e-9) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only " + o.remainingKwh + " kWh remaining on offer " + id);
        }
        o.remainingKwh -= request.quantityKwh();
        o.refreshStatus();
        try {
            return OfferView.of(offers.saveAndFlush(o), producers.findById(o.producerId).orElse(null));
        } catch (OptimisticLockingFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Concurrent reservation, please retry");
        }
    }

    @PostMapping("/{id}/releases")
    @Transactional
    @Operation(summary = "Release previously reserved kWh (compensation when an exchange fails)")
    public OfferView release(@PathVariable Long id, @Valid @RequestBody QuantityRequest request) {
        Offer o = find(id);
        o.remainingKwh = Math.min(o.quantityKwh, o.remainingKwh + request.quantityKwh());
        o.refreshStatus();
        return OfferView.of(offers.save(o), producers.findById(o.producerId).orElse(null));
    }

    private Offer find(Long id) {
        return offers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer " + id + " not found"));
    }
}
