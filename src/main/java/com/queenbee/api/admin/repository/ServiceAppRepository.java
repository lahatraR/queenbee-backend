package com.queenbee.api.admin.repository;

import com.queenbee.api.admin.entity.ServiceApp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ServiceAppRepository extends JpaRepository<ServiceApp, UUID> {
}
