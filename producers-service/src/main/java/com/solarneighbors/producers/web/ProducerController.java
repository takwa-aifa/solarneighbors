package com.solarneighbors.producers.web;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.solarneighbors.grid.contract.CheckConnectionResponse;
import com.solarneighbors.producers.domain.Offer;
import com.solarneighbors.producers.domain.OfferRepository;
import com.solarneighbors.producers.domain.OfferStatus;
import com.solarneighbors.producers.domain.Producer;
import com.solarneighbors.producers.domain.ProducerRepository;
import com.solarneighbors.producers.grid.GridOperatorClient;
import com.solarneighbors.producers.web.Dtos.CreateOfferRequest;
import com.solarneighbors.producers.web.Dtos.CreateProducerRequest;
import com.solarneighbors.producers.web.Dtos.OfferView;
import com.solarneighbors.producers.web.Dtos.UpdateProducerRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/producers")
@Tag(name = "Producers", description = "Producer households and their installations")
public class ProducerController {

    private final ProducerRepository producers;
    private final OfferRepository offers;
    private final GridOperatorClient gridOperator;

    public ProducerController(ProducerRepository producers, OfferRepository offers, GridOperatorClient gridOperator) {
        this.producers = producers;
        this.offers = offers;
        this.gridOperator = gridOperator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a producer household (connection verified with the Grid Operator via SOAP)")
    public Producer create(@Valid @RequestBody CreateProducerRequest request) {
        if (producers.existsByGridConnectionId(request.gridConnectionId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A producer already exists for " + request.gridConnectionId());
        }
        CheckConnectionResponse grid = gridOperator.checkConnection(request.gridConnectionId());
        if (!grid.isConnected()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Household not connected to the grid (status " + grid.getStatus() + ")");
        }
        Producer p = new Producer();
        p.name = request.name();
        p.address = request.address();
        p.gridConnectionId = request.gridConnectionId();
        p.meterId = request.meterId();
        p.panelCapacityKw = request.panelCapacityKw();
        p.gridVerified = true;
        p.gridZone = grid.getZone();
        p.createdAt = Instant.now();
        return producers.save(p);
    }

    @GetMapping
    @Operation(summary = "List producers")
    public List<Producer> list() {
        return producers.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a producer")
    public Producer get(@PathVariable Long id) {
        return find(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a producer's installation")
    public Producer update(@PathVariable Long id, @Valid @RequestBody UpdateProducerRequest request) {
        Producer p = find(id);
        p.name = request.name();
        p.address = request.address();
        p.panelCapacityKw = request.panelCapacityKw();
        return producers.save(p);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    @Operation(summary = "Delete a producer and cancel its open offers")
    public void delete(@PathVariable Long id) {
        Producer p = find(id);
        for (Offer o : offers.findByProducerId(p.id)) {
            o.status = OfferStatus.CANCELLED;
        }
        producers.delete(p);
    }

    @PostMapping("/{id}/offers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Publish a surplus offer (kWh + time slot)")
    public OfferView createOffer(@PathVariable Long id, @Valid @RequestBody CreateOfferRequest request) {
        Producer p = find(id);
        if (!request.slotEnd().isAfter(request.slotStart())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "slotEnd must be after slotStart");
        }
        Offer o = new Offer();
        o.producerId = p.id;
        o.quantityKwh = request.quantityKwh();
        o.remainingKwh = request.quantityKwh();
        o.slotStart = request.slotStart();
        o.slotEnd = request.slotEnd();
        o.status = OfferStatus.AVAILABLE;
        o.createdAt = Instant.now();
        return OfferView.of(offers.save(o), p);
    }

    @GetMapping("/{id}/offers")
    @Operation(summary = "List the offers of a producer")
    public List<OfferView> producerOffers(@PathVariable Long id) {
        Producer p = find(id);
        return offers.findByProducerId(id).stream().map(o -> OfferView.of(o, p)).toList();
    }

    private Producer find(Long id) {
        return producers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producer " + id + " not found"));
    }
}
