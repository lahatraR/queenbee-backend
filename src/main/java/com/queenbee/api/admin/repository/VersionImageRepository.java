package com.queenbee.api.admin.repository;

import com.queenbee.api.admin.entity.VersionImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VersionImageRepository extends JpaRepository<VersionImage, UUID> {
}
