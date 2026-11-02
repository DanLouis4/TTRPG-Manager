package com.danlouis.ttrpgmanager.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.danlouis.ttrpgmanager.entity.GameSystem;
import com.danlouis.ttrpgmanager.entity.Image;

/**
 * Provides persistence operations for Image entities.
 *
 * The repository supports standard CRUD operations along with queries
 * used to retrieve images associated with application content records.
 */
public interface ImageRepository
        extends JpaRepository<Image, Long> {

    /**
     * Returns the image associated with the specified Game System.
     *
     * @param gameSystem the Game System associated with the image
     * @return the matching image, if one exists
     */
    Optional<Image> findByGameSystem(GameSystem gameSystem);

    /**
     * Returns the image associated with the specified Campaign identifier.
     *
     * @param campaignId identifier of the Campaign
     * @return the matching image, if one exists
     */
    Optional<Image> findByCampaignId(Long campaignId);

    /**
     * Returns the image associated with the specified Character identifier.
     *
     * @param characterId identifier of the Character
     * @return the matching image, if one exists
     */
    Optional<Image> findByCharacterId(Long characterId);
}