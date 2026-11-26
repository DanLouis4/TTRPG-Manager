package com.danlouis.ttrpgmanager.repository;

import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * Provides persistence operations for Character entities.
 *
 * <p>In the initial Character CRUD phase, this interface inherits standard
 * create, read, update, and delete methods from {@link JpaRepository}.
 * Owner-based, visibility-based, and Trash Bin queries will be introduced
 * when the corresponding workflows are implemented.</p>
 *
 * @author Daniel Louis
 */
public interface CharacterRepository extends JpaRepository<Character, Long> {
    /**
     * Retrieves non-deleted, unflagged characters of a particular visibility.
     *
     * @param visibility requested visibility value
     * @return matching records in descending update order
     */
    List<Character> findByDeletedFalseAndVisibilityAndFlaggedFalseOrderByUpdatedAtDesc(
            Character.Visibility visibility);

    /**
     * Retrieves an owner's non-deleted characters.
     *
     * @param username owner account username
     * @return matching records in descending update order
     */
    List<Character> findByDeletedFalseAndOwnerUsernameOrderByUpdatedAtDesc(String username);

    /**
     * Retrieves soft-deleted Characters for the given owner.
     *
     * @param owner authenticated User owning the deleted records
     * @return soft-deleted Characters, most recently deleted first
     */
    List<Character> findByOwnerAndDeletedTrueOrderByDeletedAtDesc(User owner);
}
