package com.infosys.vms.repository;

import com.infosys.vms.entity.Permission;
import com.infosys.vms.enums.PermissionAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {
    List<Permission> findByModule(String module);

    Optional<Permission> findByModuleAndAction(String module, PermissionAction action);
}
