package com.rentalsaas.organization.service;

import com.rentalsaas.common.exception.ConflictException;
import com.rentalsaas.config.AppConfig;
import com.rentalsaas.organization.entity.Organization;
import com.rentalsaas.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final AppConfig appConfig;

    @Transactional
    public Organization createOrganization(String name) {
        String slug = generateSlug(name);
        
        if (organizationRepository.existsBySlug(slug)) {
            throw new ConflictException("Organization with this name already exists");
        }

        LocalDateTime trialEndsAt = LocalDateTime.now()
                .plusDays(appConfig.getOrganization().getTrialDays());

        Organization organization = Organization.builder()
                .name(name)
                .slug(slug)
                .isActive(true)
                .trialEndsAt(trialEndsAt)
                .build();

        organization = organizationRepository.save(organization);
        log.info("Created organization: {} with slug: {}, trial ends at: {}", 
                name, slug, trialEndsAt);
        
        return organization;
    }

    private String generateSlug(String name) {
        // Convert to lowercase, replace spaces and special chars with hyphens
        String slug = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", ""); // Remove leading/trailing hyphens
        
        // If slug exists, append a number
        String originalSlug = slug;
        int counter = 1;
        while (organizationRepository.existsBySlug(slug)) {
            slug = originalSlug + "-" + counter;
            counter++;
        }
        
        return slug;
    }
}