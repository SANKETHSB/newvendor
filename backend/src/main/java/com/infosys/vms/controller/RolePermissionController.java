package com.infosys.vms.controller;

import com.infosys.vms.dto.request.RoleCreateRequestDTO;
import com.infosys.vms.dto.response.ApiResponse;
import com.infosys.vms.dto.response.PermissionResponseDTO;
import com.infosys.vms.dto.response.RoleResponseDTO;
import com.infosys.vms.service.RolePermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RolePermissionController {

    private final RolePermissionService rolePermissionService;

    @GetMapping("/api/roles")
    public ResponseEntity<ApiResponse<List<RoleResponseDTO>>> all() {
        return ResponseEntity.ok(ApiResponse.success(rolePermissionService.getAllRoles()));
    }

    @PostMapping("/api/roles")
    public ResponseEntity<ApiResponse<RoleResponseDTO>> create(@Valid @RequestBody RoleCreateRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(rolePermissionService.createRole(dto), "Role created"));
    }

    @PutMapping("/api/roles/{id}")
    public ResponseEntity<ApiResponse<RoleResponseDTO>> update(@PathVariable Long id,
                                                               @Valid @RequestBody RoleCreateRequestDTO dto) {
        return ResponseEntity.ok(ApiResponse.success(rolePermissionService.updateRole(id, dto), "Role updated"));
    }

    @DeleteMapping("/api/roles/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        rolePermissionService.deleteRole(id);
        return ResponseEntity.ok(ApiResponse.ok("Role deleted"));
    }

    @GetMapping("/api/permissions")
    public ResponseEntity<ApiResponse<List<PermissionResponseDTO>>> permissions() {
        return ResponseEntity.ok(ApiResponse.success(rolePermissionService.getAllPermissions()));
    }
}
