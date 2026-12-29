package com.belajar.bnirevive.controller;

import com.belajar.bnirevive.dto.simulation.QrisCodeResponse;
import com.belajar.bnirevive.dto.simulation.SimulateTransactionRequest;
import com.belajar.bnirevive.dto.simulation.SimulatedTransactionResponse;
import com.belajar.bnirevive.service.impl.SimulationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/simulations")
@RequiredArgsConstructor
public class SimulationController {
    private final SimulationService simulationService;

    @GetMapping("/merchants/{id}/qris-code")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','MERCHANT')")
    public QrisCodeResponse qrisCode(@PathVariable Long id) {
        return simulationService.qrisCode(id);
    }

    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','MERCHANT')")
    public SimulatedTransactionResponse simulate(@RequestBody @Valid SimulateTransactionRequest request) {
        return simulationService.simulate(request);
    }
}
