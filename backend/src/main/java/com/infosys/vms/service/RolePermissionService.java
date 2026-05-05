package com.infosys.vms.service;

import com.infosys.vms.dto.request.RoleCreateRequestDTO;
import com.infosys.vms.dto.response.PermissionResponseDTO;
import com.infosys.vms.dto.response.RoleResponseDTO;
import com.infosys.vms.entity.Permission;
import com.infosys.vms.entity.Role;
import com.infosys.vms.exception.BusinessRuleViolationException;
import com.infosys.vms.exception.DuplicateResourceException;
import com.infosys.vms.exception.ResourceNotFoundException;
import com.infosys.vms.repository.PermissionRepository;
import com.infosys.vms.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RolePermissionService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @Transactional
    public RoleResponseDTO createRole(RoleCreateRequestDTO dto) {
        if (roleRepository.existsByRoleName(dto.getRoleName())) {
            throw new DuplicateResourceException("Role " + dto.getRoleName() + " already exists");
        }
        Set<Permission> perms = new HashSet<>();
        if (dto.getPermissionIds() != null) {
            perms.addAll(permissionRepository.findAllById(dto.getPermissionIds()));
        }
        Role role = Role.builder()
                .roleName(dto.getRoleName())
                .isSystemDefault(false)
                .permissions(perms)
                .build();
        return toDto(roleRepository.save(role));
    }

    @Transactional
    public RoleResponseDTO updateRole(Long id, RoleCreateRequestDTO dto) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));
        if (Boolean.TRUE.equals(role.getIsSystemDefault())) {
            throw new BusinessRuleViolationException("System default roles cannot be modified");
        }
        role.setRoleName(dto.getRoleName());
        Set<Permission> perms = new HashSet<>();
        if (dto.getPermissionIds() != null) {
            perms.addAll(permissionRepository.findAllById(dto.getPermissionIds()));
        }
        role.setPermissions(perms);
        return toDto(roleRepository.save(role));
    }

    @Transactional
    public void deleteRole(Long id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));
        if (Boolean.TRUE.equals(role.getIsSystemDefault())) {
            throw new BusinessRuleViolationException("System default roles cannot be deleted");
        }
        roleRepository.delete(role);
    }

    public List<RoleResponseDTO> getAllRoles() {
        return roleRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<PermissionResponseDTO> getAllPermissions() {
        return permissionRepository.findAll().stream()
                .map(p -> PermissionResponseDTO.builder()
                        .id(p.getId())
                        .module(p.getModule())
                        .action(p.getAction())
                        .build())
                .collect(Collectors.toList());
    }

    private RoleResponseDTO toDto(Role role) {
        List<PermissionResponseDTO> perms = role.getPermissions() == null ? List.of()
                : role.getPermissions().stream()
                .map(p -> PermissionResponseDTO.builder()
                        .id(p.getId())
                        .module(p.getModule())
                        .action(p.getAction())
                        .build())
                .collect(Collectors.toList());
        return RoleResponseDTO.builder()
                .id(role.getId())
                .roleName(role.getRoleName())
                .isSystemDefault(role.getIsSystemDefault())
                .permissions(perms)
                .build();
    }
}
