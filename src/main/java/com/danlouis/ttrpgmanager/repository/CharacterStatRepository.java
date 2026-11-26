package com.danlouis.ttrpgmanager.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.danlouis.ttrpgmanager.entity.CharacterStat;

/**
 * Provides persistence operations for CharacterStat entities.
 *
 * <p>Each record associates a Character with a Game System Stat Definition
 * and its entered value. The service layer validates the relationship.</p>
 *
 * @author Daniel Louis
 */
public interface CharacterStatRepository extends JpaRepository<CharacterStat, Long> {

    // ---------------------------- Retrieval Methods ----------------------------- //

    /**
     * Returns all statistic values associated with a Character.
     *
     * @param characterId identifier of the parent Character
     * @return Character Statistic records ordered by identifier
     */
    List<CharacterStat> findByCharacter_CharacterIdOrderByCharacterStatIdAsc(Long characterId);

    /**
     * Returns a Character Statistic for the specified Stat Definition.
     *
     * @param characterId identifier of the parent Character
     * @param statDefinitionId identifier of the Stat Definition
     * @return matching Character Statistic, if one exists
     */
    Optional<CharacterStat> findByCharacter_CharacterIdAndStatDefinition_StatDefinitionId(
            Long characterId, Long statDefinitionId);
}
