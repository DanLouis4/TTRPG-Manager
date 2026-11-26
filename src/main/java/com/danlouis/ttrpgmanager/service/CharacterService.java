package com.danlouis.ttrpgmanager.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.entity.CharacterProfile;
import com.danlouis.ttrpgmanager.repository.CharacterProfileRepository;
import com.danlouis.ttrpgmanager.entity.GameSystem;
import com.danlouis.ttrpgmanager.entity.User;
import com.danlouis.ttrpgmanager.form.CharacterForm;
import com.danlouis.ttrpgmanager.repository.CharacterRepository;
import com.danlouis.ttrpgmanager.repository.GameSystemRepository;
import com.danlouis.ttrpgmanager.repository.UserRepository;

/**
 * Implements business rules for Character creation, browsing, and updating.
 *
 * <p>Enforces authenticated ownership, usable Game System selection,
 * and visibility constraints before writing to the database. Character
 * options, statistics, and campaign membership are handled separately
 * in subsequent development phases.</p>
 *
 * @author Daniel Louis
 */
@Service
public class CharacterService {

    private final CharacterRepository characterRepository;
    private final GameSystemRepository gameSystemRepository;
    private final UserRepository userRepository;
    private final CharacterProfileRepository characterProfileRepository;

    /**
     * Creates a service with the repositories required for Character creation.
     *
     * @param characterRepository repository for Character records
     * @param gameSystemRepository repository for Game System records
     * @param userRepository repository for user accounts
     */
    public CharacterService(CharacterRepository characterRepository,
            GameSystemRepository gameSystemRepository, UserRepository userRepository,
            CharacterProfileRepository characterProfileRepository) {
        this.characterRepository = characterRepository;
        this.gameSystemRepository = gameSystemRepository;
        this.userRepository = userRepository;
        this.characterProfileRepository = characterProfileRepository;
    }

    /**
     * Lists available Game Systems for the current user to create Characters.
     *
     * <p>All authenticated users may select active, unflagged public systems.
     * A Game Designer or Administrator may additionally select private systems
     * they own. Deleted, flagged, or inactive systems are excluded.</p>
     *
     * @param username username of the authenticated user
     * @return eligible Game Systems, without duplicate records
     * @throws SecurityException if authentication is missing
     */
    @Transactional(readOnly = true)
    public List<GameSystem> getGameSystemsForCreation(String username) {
        User user = requireUser(username);
        Map<Long, GameSystem> systems = new LinkedHashMap<>();
        for (GameSystem system : gameSystemRepository.findByIsPublicTrueOrderByNameAsc()) {
            if (isUsable(system)) {
                systems.put(system.getGameSystemId(), system);
            }
        }
        if (mayUseOwnedPrivateSystems(user)) {
            for (GameSystem system : gameSystemRepository.findByOwnerOrderByUpdatedAtDesc(user)) {
                if (isUsable(system)) {
                    systems.put(system.getGameSystemId(), system);
                }
            }
        }
        return new ArrayList<>(systems.values());
    }

    /**
     * Retrieves characters available for browsing.
     *
     * <p>Guests see unflagged, public characters with public, active Game Systems.
     * Authenticated users additionally see their own non-deleted characters.</p>
     *
     * @param username current username, or null for anonymous visitors
     * @return distinct characters sorted by most recent update
     */
    @Transactional(readOnly = true)
    public List<Character> getBrowsableCharacters(String username) {
        Map<Long, Character> result = new LinkedHashMap<>();
        for (Character character : characterRepository
                .findByDeletedFalseAndVisibilityAndFlaggedFalseOrderByUpdatedAtDesc(
                        Character.Visibility.Public)) {
            if (character.getGameSystem() != null
                    && character.getGameSystem().isPublic()
                    && isUsable(character.getGameSystem())) {
                result.put(character.getCharacterId(), character);
            }
        }
        if (username != null && !username.isBlank()) {
            for (Character character : characterRepository
                    .findByDeletedFalseAndOwnerUsernameOrderByUpdatedAtDesc(username)) {
                result.put(character.getCharacterId(), character);
            }
        }
        return result.values().stream()
                .sorted((a, b) -> b.getUpdatedAt().compareTo(a.getUpdatedAt()))
                .toList();
    }

    /**
     * Retrieves only active Characters owned by the authenticated user.
     *
     * <p>Unlike {@link #getBrowsableCharacters(String)}, this method does not
     * include public Characters created by other users. It is intended for
     * the authenticated user's personal dashboard.</p>
     *
     * @param username username of the authenticated Character owner
     * @return non-deleted Characters owned by the user, newest updates first
     * @throws SecurityException if the authenticated user does not exist
     */
    @Transactional(readOnly = true)
    public List<Character> getOwnedCharacters(String username) {
        User owner = requireUser(username);
        return characterRepository
                .findByDeletedFalseAndOwnerUsernameOrderByUpdatedAtDesc(owner.getUsername());
    }

    /**
     * Retrieves soft-deleted Characters owned by the authenticated user.
     *
     * <p>The result is owner-scoped and never exposes deleted records
     * belonging to other users. Restoration and permanent deletion are
     * intentionally handled during the subsequent Character DELETE phase.</p>
     *
     * @param username authenticated Character owner's username
     * @return deleted Characters ordered by deletion date, newest first
     * @throws SecurityException if the user is unauthenticated or unknown
     */
    @Transactional(readOnly = true)
    public List<Character> getDeletedCharacters(String username) {
        User owner = requireUser(username);
        return characterRepository.findByOwnerAndDeletedTrueOrderByDeletedAtDesc(owner);
    }

    /**
     * Retrieves a Character for its detail page after checking record visibility.
     *
     * <p>Owners may view their own non-deleted Characters. Other visitors
     * may view only unflagged public Characters whose Game Systems are
     * public, active, and not flagged or deleted. Campaign-only access for
     * approved participants will be added with campaign membership.</p>
     *
     * @param characterId the requested Character identifier
     * @param username authenticated username, or null for a guest
     * @return an accessible, non-deleted Character
     * @throws IllegalArgumentException if the record is missing or unavailable
     */
    @Transactional(readOnly = true)
    public Character getViewableCharacterById(Long characterId, String username) {
        if (characterId == null) {
            throw new IllegalArgumentException("Character unavailable.");
        }
        Character character = characterRepository.findById(characterId)
                .orElseThrow(() -> new IllegalArgumentException("Character unavailable."));
        if (character.isDeleted()) {
            throw new IllegalArgumentException("Character unavailable.");
        }
        boolean owner = username != null && character.getOwner() != null
                && username.equals(character.getOwner().getUsername());
        if (owner) {
            return character;
        }
        GameSystem system = character.getGameSystem();
        if (character.getVisibility() != Character.Visibility.Public
                || character.isFlagged()
                || system == null || !system.isPublic() || !isUsable(system)) {
            throw new IllegalArgumentException("Character unavailable.");
        }
        return character;
    }

    /**
     * Determines whether a user owns a Character record.
     *
     * @param character the record to examine
     * @param username current username, or null for a guest
     * @return true only when the authenticated username matches the owner
     */
    @Transactional(readOnly = true)
    public boolean isOwner(Character character, String username) {
        return character != null && character.getOwner() != null && username != null
                && username.equals(character.getOwner().getUsername());
    }

    /**
     * Persists a new Character under an eligible Game System.
     *
     * <p>The owner is always derived from the authenticated username;
     * it is never accepted from form input. Public Characters cannot
     * reference private Game Systems.</p>
     *
     * @param username username of the authenticated creator
     * @param form validated Character form values
     * @return the saved Character with its generated identifier
     * @throws SecurityException when the user is unauthenticated
     * @throws IllegalArgumentException when the selected system or form is invalid
     */
    @Transactional
    public Character createCharacter(String username, CharacterForm form) {
        User owner = requireUser(username);
        if (form == null || form.getGameSystemId() == null) {
            throw new IllegalArgumentException("A Game System is required.");
        }
        String name = form.getCharacterName() == null ? "" : form.getCharacterName().trim();
        if (name.isEmpty() || name.length() > 150) {
            throw new IllegalArgumentException("Character name must contain 1 to 150 characters.");
        }
        if (form.getCharacterType() == null || form.getVisibility() == null) {
            throw new IllegalArgumentException("Character type and visibility are required.");
        }
        String imageUrl = form.getImageUrl() == null ? null : form.getImageUrl().trim();
        if (imageUrl != null && imageUrl.length() > 2048) {
            throw new IllegalArgumentException("Image URL cannot exceed 2048 characters.");
        }
        if (imageUrl != null && imageUrl.isEmpty()) {
            imageUrl = null;
        }

        GameSystem system = gameSystemRepository.findByGameSystemId(form.getGameSystemId())
                .orElseThrow(() -> new IllegalArgumentException("Game System unavailable."));
        boolean ownedPrivate = mayUseOwnedPrivateSystems(owner)
                && system.getOwner().getUserId().equals(owner.getUserId());
        if (!isUsable(system) || (!system.isPublic() && !ownedPrivate)) {
            throw new IllegalArgumentException("Game System unavailable.");
        }
        if (!system.isPublic() && form.getVisibility() == Character.Visibility.Public) {
            throw new IllegalArgumentException("A Character under a private Game System cannot be public.");
        }
        Character character = new Character();
        character.setOwner(owner);
        character.setGameSystem(system);
        character.setCharacterName(name);
        character.setCharacterType(form.getCharacterType());
        character.setVisibility(form.getVisibility());
        character.setImageUrl(imageUrl);
        Character saved = characterRepository.save(character);
        saveCharacterProfile(saved, form);
        return saved;
    }


    /**
     * Loads an active Character after verifying ownership. Administrators do
     * not receive an exception to the record-owner editing rule.
     *
     * @param characterId Character identifier
     * @param username authenticated user's username
     * @return the owned and non-deleted Character
     * @throws SecurityException if the current user is not the owner
     * @throws IllegalArgumentException if the Character does not exist or is deleted
     */
    @Transactional(readOnly = true)
    public Character getManageableCharacterById(Long characterId, String username) {
        User owner = requireUser(username);
        Character character = characterRepository.findById(characterId)
                .orElseThrow(() -> new IllegalArgumentException("Character unavailable."));
        if (character.isDeleted()) {
            throw new IllegalArgumentException("Character unavailable.");
        }
        if (character.getOwner() == null
                || !owner.getUserId().equals(character.getOwner().getUserId())) {
            throw new SecurityException("Only the Character owner may edit this record.");
        }
        return character;
    }

    /**
     * Updates an existing Character without replacing its owner or Game System.
     * Submitted values are checked server-side, including visibility rules.
     *
     * @param characterId ID of the existing Character
     * @param username authenticated Character owner's username
     * @param form validated edited values
     * @return the persisted Character
     * @throws SecurityException if the user does not own the Character
     * @throws IllegalArgumentException when submitted values are invalid
     */
    @Transactional
    public Character updateCharacter(Long characterId, String username, CharacterForm form) {
        Character character = getManageableCharacterById(characterId, username);
        if (form == null || form.getGameSystemId() == null
                || character.getGameSystem() == null
                || !form.getGameSystemId().equals(character.getGameSystem().getGameSystemId())) {
            throw new IllegalArgumentException("A Character's Game System cannot be changed.");
        }
        String name = form.getCharacterName() == null ? "" : form.getCharacterName().trim();
        if (name.isEmpty() || name.length() > 150) {
            throw new IllegalArgumentException("Character name must contain 1 to 150 characters.");
        }
        if (form.getCharacterType() == null || form.getVisibility() == null) {
            throw new IllegalArgumentException("Character type and visibility are required.");
        }
        String imageUrl = form.getImageUrl() == null ? null : form.getImageUrl().trim();
        if (imageUrl != null && imageUrl.length() > 2048) {
            throw new IllegalArgumentException("Image URL cannot exceed 2048 characters.");
        }
        if (imageUrl != null && imageUrl.isBlank()) {
            imageUrl = null;
        }
        if (!character.getGameSystem().isPublic()
                && form.getVisibility() == Character.Visibility.Public) {
            throw new IllegalArgumentException("A Character under a private Game System cannot be public.");
        }
        character.setCharacterName(name);
        character.setCharacterType(form.getCharacterType());
        character.setVisibility(form.getVisibility());
        character.setImageUrl(imageUrl);
        Character saved = characterRepository.save(character);
        saveCharacterProfile(saved, form);
        return saved;
    }



    /** Saves optional profile details in the same transaction as the Character. */
    private void saveCharacterProfile(Character character, CharacterForm form) {
        CharacterProfile profile = characterProfileRepository
                .findByCharacter_CharacterId(character.getCharacterId())
                .orElseGet(CharacterProfile::new);
        profile.setCharacter(character);
        profile.setDescription(form.getDescription());
        profile.setAge(form.getAge());
        profile.setGender(form.getGender());
        profile.setHeight(form.getHeight());
        profile.setWeight(form.getWeight());
        profile.setSpecialCharacteristics(form.getSpecialCharacteristics());
        characterProfileRepository.save(profile);
    }

    // -------------------- Character Deletion, Restoration and Purging -------------------- //

    /**
     * Marks an owned, active Character as deleted without removing its record.
     * Its visibility becomes private and its deletion timestamp is recorded.
     * Dependent profile, options, stats, and campaign links remain intact.
     *
     * @param characterId identifier of the Character to delete
     * @param username authenticated Character owner
     * @return name of the deleted Character
     * @throws SecurityException if ownership validation fails
     * @throws IllegalArgumentException if the Character is unavailable
     */
    @Transactional
    public String deleteCharacter(Long characterId, String username) {
        Character character = getManageableCharacterById(characterId, username);
        character.setDeleted(true);
        character.setDeletedAt(LocalDateTime.now());
        character.setVisibility(Character.Visibility.Private);
        characterRepository.save(character);
        return character.getCharacterName();
    }

    /**
     * Returns a soft-deleted Character only to its authenticated record owner.
     *
     * @param characterId deleted Character identifier
     * @param username authenticated Character owner
     * @return deleted Character for read-only Trash Bin review
     * @throws SecurityException if the requester does not own the record
     * @throws IllegalArgumentException if the record is absent or not deleted
     */
    @Transactional(readOnly = true)
    public Character getDeletedCharacterById(Long characterId, String username) {
        User owner = requireUser(username);
        Character character = characterRepository.findById(characterId)
                .orElseThrow(() -> new IllegalArgumentException("Character unavailable."));
        if (character.getOwner() == null
                || !owner.getUserId().equals(character.getOwner().getUserId())) {
            throw new SecurityException("Only the Character owner may access the deleted record.");
        }
        if (!character.isDeleted()) {
            throw new IllegalArgumentException("Character is not in the Trash Bin.");
        }
        return character;
    }

    /**
     * Restores a deleted Character, retaining private visibility until the
     * owner explicitly edits and republishes the Character.
     *
     * @param characterId deleted Character identifier
     * @param username authenticated Character owner
     * @return name of the restored Character
     */
    @Transactional
    public String restoreCharacter(Long characterId, String username) {
        Character character = getDeletedCharacterById(characterId, username);
        character.setDeleted(false);
        character.setDeletedAt(null);
        character.setVisibility(Character.Visibility.Private);
        characterRepository.save(character);
        return character.getCharacterName();
    }

    /**
     * Permanently deletes a previously soft-deleted Character after confirming
     * the exact phrase {@code PERMANENTLY DELETE}. MariaDB foreign keys delete
     * dependent profile, options, stats, and campaign-link records.
     * The linked Game System and Campaigns themselves are preserved.
     *
     * @param characterId identifier of the Character to purge
     * @param username authenticated Character owner
     * @param confirmationPhrase required exact confirmation text
     * @return name of the purged Character
     * @throws SecurityException if ownership validation fails
     * @throws IllegalArgumentException if the phrase or deleted state is invalid
     */
    @Transactional
    public String purgeCharacter(Long characterId, String username, String confirmationPhrase) {
        Character character = getDeletedCharacterById(characterId, username);
        if (!"PERMANENTLY DELETE".equals(confirmationPhrase)) {
            throw new IllegalArgumentException("Permanent deletion confirmation does not match.");
        }
        String name = character.getCharacterName();
        characterRepository.delete(character);
        characterRepository.flush();
        return name;
    }

    /**
     * Resolves an authenticated application user.
     *
     * @param username username associated with the active session
     * @return registered User
     * @throws SecurityException when authentication is missing or invalid
     */
    private User requireUser(String username) {
        if (username == null || username.isBlank()) {
            throw new SecurityException("Authentication is required.");
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new SecurityException("Authentication is required."));
    }

    /**
     * Checks whether a Game System is eligible for new characters.
     *
     * @param system candidate Game System
     * @return true if active and not deleted or flagged
     */
    private boolean isUsable(GameSystem system) {
        return !system.isDeleted() && !system.isFlagged() && system.isActive();
    }

    /**
     * Checks whether the user may create records under their own private systems.
     *
     * @param user authenticated user
     * @return true for Game Designers and Administrators
     */
    private boolean mayUseOwnedPrivateSystems(User user) {
        String roleName = user.getRole().getRoleName();
        return "GAME_DESIGNER".equals(roleName) || "ADMINISTRATOR".equals(roleName);
    }
}
