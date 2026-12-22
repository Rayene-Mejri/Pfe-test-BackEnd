package com.helpdesk.controllers;

import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.agent.AgentDetails;
import com.helpdesk.dto.equipment.EquipmentAssignRequest;
import com.helpdesk.dto.equipment.EquipmentFilter;
import com.helpdesk.dto.equipment.EquipmentRequest;
import com.helpdesk.dto.equipment.EquipmentResponse;
import com.helpdesk.dto.equipment.EquipmentSummary;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.AgentService;
import com.helpdesk.services.EquipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Inventory")
@RestController
@RequestMapping("/api/equipment")
@PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIEN')")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentService equipmentService;
    private final AgentService agentService;

    @GetMapping
    public PageResponse<EquipmentResponse> search(@ParameterObject EquipmentFilter filter,
                                                  @ParameterObject @PageableDefault(size = 20, sort = "brand") Pageable pageable) {
        return equipmentService.search(filter, pageable);
    }

    @Operation(summary = "Equipment assigned to the signed-in user")
    @GetMapping("/mine")
    @PreAuthorize("isAuthenticated()")
    public List<EquipmentSummary> mine(@AuthenticationPrincipal AuthenticatedUser user) {
        return equipmentService.assignedTo(user);
    }

    @GetMapping("/{id}")
    public EquipmentResponse get(@PathVariable Long id) {
        return equipmentService.get(id);
    }

    @GetMapping("/{id}/history")
    public List<HistoryResponse> history(@PathVariable Long id) {
        return equipmentService.history(id);
    }

    @Operation(summary = "Hardware and software collected by the Windows agent")
    @GetMapping("/{id}/details")
    public AgentDetails details(@PathVariable Long id) {
        return agentService.details(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentResponse create(@Valid @RequestBody EquipmentRequest request,
                                    @AuthenticationPrincipal AuthenticatedUser actor) {
        return equipmentService.create(request, actor);
    }

    @PutMapping("/{id}")
    public EquipmentResponse update(@PathVariable Long id, @Valid @RequestBody EquipmentRequest request,
                                    @AuthenticationPrincipal AuthenticatedUser actor) {
        return equipmentService.update(id, request, actor);
    }

    @PatchMapping("/{id}/assignment")
    public EquipmentResponse assign(@PathVariable Long id, @RequestBody EquipmentAssignRequest request,
                                    @AuthenticationPrincipal AuthenticatedUser actor) {
        return equipmentService.assign(id, request.userId(), actor);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        equipmentService.delete(id);
    }
}
