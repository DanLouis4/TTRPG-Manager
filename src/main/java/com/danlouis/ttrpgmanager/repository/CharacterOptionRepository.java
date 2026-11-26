package com.danlouis.ttrpgmanager.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.danlouis.ttrpgmanager.entity.CharacterOption;

/**
 * Provides persistence operations for CharacterOption entities.
 *
 * <p>Each record associates a Character with an Option Value configured
 * under its Game System. The service layer validates the relationship.</p>
 *
 * @author Daniel Louis
 */
public interface CharacterOptionRepository extends JpaRepository<CharacterOption, Long> {

    // ---------------------------- Retrieval Methods ----------------------------- //

    /**
     * Returns all selected Option Values associated with a Character.
     *
     * @param characterId identifier of the parent Character
     * @return Character Option records ordered by identifier
     */
    List<CharacterOption> findByCharacter_CharacterIdOrderByCharacterOptionIdAsc(Long characterId);

    // ---------------------------- Existence Checks ----------------------------- //

    /**
     * Determines whether a Character already has the supplied Option Value.
     *
     * @param characterId identifier of the parent Character
     * @param optionValueId identifier of the selected Option Value
     * @return true when the Character already has this Option Value
     */
    boolean existsByCharacter_CharacterIdAndOptionValue_OptionValueId(
            Long characterId, Long optionValueId);
}
