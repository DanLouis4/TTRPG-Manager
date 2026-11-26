package com.danlouis.ttrpgmanager.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.danlouis.ttrpgmanager.entity.CharacterProfile;

/**
 * Provides persistence operations for CharacterProfile entities.
 *
 * <p>Each Character may have one associated profile containing its
 * descriptive and physical details.</p>
 *
 * @author Daniel Louis
 */
public interface CharacterProfileRepository extends JpaRepository<CharacterProfile, Long> {

    // ---------------------------- Retrieval Methods ----------------------------- //

    /**
     * Returns the profile associated with the specified Character.
     *
     * @param characterId identifier of the parent Character
     * @return associated Character Profile, if one exists
     */
    Optional<CharacterProfile> findByCharacter_CharacterId(Long characterId);
}
