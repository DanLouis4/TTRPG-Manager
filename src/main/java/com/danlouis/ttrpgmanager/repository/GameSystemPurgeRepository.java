
package com.danlouis.ttrpgmanager.repository;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Performs ruleset dependency cleanup before a Game System
 * is permanently purged.
 *
 * <p>
 * These operations remove Game System-specific Character
 * data and restrictive Option Value relationships.
 * Characters, Character Profiles, Campaigns, and Campaign
 * Sections are preserved.
 * </p>
 *
 * <p>
 * All operations participate in the calling Service's
 * database transaction.
 * </p>
 *
 * @author Daniel Louis
 */
@Repository
public class GameSystemPurgeRepository {

    @PersistenceContext
    private EntityManager entityManager;

    // -------------------- Character Options -------------------- //

    /**
     * Removes Character Option selections associated with
     * the specified Game System's Option Values.
     *
     * @param gameSystemId Game System identifier
     * @return number of deleted Character Option records
     */
    public int deleteCharacterOptions(Long gameSystemId) {

        return entityManager.createNativeQuery("""
                DELETE co
                FROM character_options co
                JOIN option_values ov
                    ON co.option_value_id = ov.option_value_id
                JOIN option_groups og
                    ON ov.option_group_id = og.option_group_id
                JOIN system_terms st
                    ON og.system_term_id = st.system_term_id
                WHERE st.game_system_id = :gameSystemId
                """)
                .setParameter("gameSystemId", gameSystemId)
                .executeUpdate();
    }

    // -------------------- Character Stats -------------------- //

    /**
     * Removes Character Stats associated with the specified
     * Game System's Stat Definitions.
     *
     * @param gameSystemId Game System identifier
     * @return number of deleted Character Stat records
     */
    public int deleteCharacterStats(Long gameSystemId) {

        return entityManager.createNativeQuery("""
                DELETE cs
                FROM character_stats cs
                JOIN stat_definitions sd
                    ON cs.stat_definition_id = sd.stat_definition_id
                JOIN system_terms st
                    ON sd.system_term_id = st.system_term_id
                WHERE st.game_system_id = :gameSystemId
                """)
                .setParameter("gameSystemId", gameSystemId)
                .executeUpdate();
    }

    // -------------------- Option Value Relationships -------------------- //

    /**
     * Clears parent references on Option Values belonging
     * to the Game System being purged.
     *
     * <p>
     * This prevents the self-referencing foreign key from
     * restricting deletion of parent Option Values.
     * The Option Values themselves are removed through the
     * existing Game System deletion cascade.
     * </p>
     *
     * @param gameSystemId Game System identifier
     * @return number of updated Option Value records
     */
    public int clearOptionValueParents(Long gameSystemId) {

        return entityManager.createNativeQuery("""
                UPDATE option_values ov
                JOIN option_groups og
                    ON ov.option_group_id = og.option_group_id
                JOIN system_terms st
                    ON og.system_term_id = st.system_term_id
                SET ov.parent_option_value_id = NULL
                WHERE st.game_system_id = :gameSystemId
                """)
                .setParameter("gameSystemId", gameSystemId)
                .executeUpdate();
    }
}
