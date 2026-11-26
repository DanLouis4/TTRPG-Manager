package com.danlouis.ttrpgmanager.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Represents a tabletop roleplaying game Character stored in RPGM Workbench.
 *
 * <p>Every Character has an owning User and is created under a Game System.
 * The Game System supplies its configurable options and statistic definitions.
 * Character profile details, selected options, statistics, and campaign
 * memberships are persisted in separate related tables.</p>
 *
 * <p>Owner, moderation, and lifecycle fields are controlled by the application,
 * not by direct form submission.</p>
 *
 * @author Daniel Louis
 */
@Entity
@Table(name = "characters")
public class Character {

    /** Describes the Character's role in a tabletop game. */
    public enum CharacterType {
        /** A Character operated by a player. */
        Player_Character,
        /** A non-player Character. */
        NPC,
        /** A monster or creature Character. */
        Monster
    }

    /** Controls how a Character may be displayed to other users. */
    public enum Visibility {
        /** Available in public Character browsing, subject to moderation. */
        Public,
        /** Visible only to authorized users. */
        Private,
        /** Intended for authorized campaign participants. */
        Campaign_Only
    }

    // -------------------- Fields -------------------- //

    /** Database-generated Character identifier. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "character_id", nullable = false, updatable = false)
    private Long characterId;

    /** User who owns and may manage this Character record. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User owner;

    /** Game System to which this Character belongs. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_system_id")
    private GameSystem gameSystem;

    /** Character name shown in lists and profile pages. */
    @Column(name = "character_name", nullable = false, length = 150)
    private String characterName;

    /** General Character category; defaults to player character. */
    @Enumerated(EnumType.STRING)
    @Column(name = "character_type", nullable = false)
    private CharacterType characterType = CharacterType.Player_Character;

    /** Character visibility; defaults to public. */
    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false)
    private Visibility visibility = Visibility.Public;

    /** Optional URL of an image representing the Character. */
    @Column(name = "image_url", length = 2048)
    private String imageUrl;

    /** True when the Character has been flagged for moderation. */
    @Column(name = "is_flagged", nullable = false)
    private boolean flagged = false;

    /** Timestamp of initial persistence; populated by Hibernate. */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Timestamp of latest update; populated by Hibernate. */
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** True when the Character is in the Trash Bin. */
    @Column(name = "is_deleted", nullable = false)
    private boolean deleted = false;

    /** Timestamp of soft deletion, or null for an active Character. */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    // -------------------- Constructors -------------------- //

    /**
     * Constructs an empty Character instance for JPA and application use.
     */
    public Character() {
    }

    // -------------------- Getters and Setters -------------------- //

    /**
     * Returns unique database identifier of the Character.
     *
     * @return the Character ID
     */
    public Long getCharacterId() {
        return characterId;
    }

    /**
     * Sets unique database identifier of the Character.
     *
     * @param characterId unique database identifier of the Character
     */
    public void setCharacterId(Long characterId) {
        this.characterId = characterId;
    }

    /**
     * Returns user who owns this Character record.
     *
     * @return the owning User
     */
    public User getOwner() {
        return owner;
    }

    /**
     * Sets user who owns this Character record.
     *
     * @param owner user who owns this Character record
     */
    public void setOwner(User owner) {
        this.owner = owner;
    }

    /**
     * Returns Game System defining the Character options and statistics.
     *
     * @return the selected Game System
     */
    public GameSystem getGameSystem() {
        return gameSystem;
    }

    /**
     * Sets Game System defining the Character options and statistics.
     *
     * @param gameSystem Game System defining the Character options and statistics
     */
    public void setGameSystem(GameSystem gameSystem) {
        this.gameSystem = gameSystem;
    }

    /**
     * Returns display name of the Character.
     *
     * @return the Character name
     */
    public String getCharacterName() {
        return characterName;
    }

    /**
     * Sets display name of the Character.
     *
     * @param characterName display name of the Character
     */
    public void setCharacterName(String characterName) {
        this.characterName = characterName;
    }

    /**
     * Returns classification of the Character.
     *
     * @return the Character type
     */
    public CharacterType getCharacterType() {
        return characterType;
    }

    /**
     * Sets classification of the Character.
     *
     * @param characterType classification of the Character
     */
    public void setCharacterType(CharacterType characterType) {
        this.characterType = characterType;
    }

    /**
     * Returns access level assigned to the Character.
     *
     * @return the visibility setting
     */
    public Visibility getVisibility() {
        return visibility;
    }

    /**
     * Sets access level assigned to the Character.
     *
     * @param visibility access level assigned to the Character
     */
    public void setVisibility(Visibility visibility) {
        this.visibility = visibility;
    }

    /**
     * Returns optional URL of the Character portrait.
     *
     * @return the image URL
     */
    public String getImageUrl() {
        return imageUrl;
    }

    /**
     * Sets optional URL of the Character portrait.
     *
     * @param imageUrl optional URL of the Character portrait
     */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /**
     * Returns whether the Character is flagged for moderation.
     *
     * @return whether the Character is flagged
     */
    public boolean isFlagged() {
        return flagged;
    }

    /**
     * Sets whether the Character is flagged for moderation.
     *
     * @param flagged whether the Character is flagged for moderation
     */
    public void setFlagged(boolean flagged) {
        this.flagged = flagged;
    }

    /**
     * Returns date and time the Character was created.
     *
     * @return the creation timestamp
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets date and time the Character was created.
     *
     * @param createdAt date and time the Character was created
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Returns date and time the Character was last updated.
     *
     * @return the last update timestamp
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Sets date and time the Character was last updated.
     *
     * @param updatedAt date and time the Character was last updated
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Returns whether the Character has been soft-deleted.
     *
     * @return whether the Character is soft-deleted
     */
    public boolean isDeleted() {
        return deleted;
    }

    /**
     * Sets whether the Character has been soft-deleted.
     *
     * @param deleted whether the Character has been soft-deleted
     */
    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    /**
     * Returns date and time the Character was soft-deleted.
     *
     * @return the deletion timestamp
     */
    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    /**
     * Sets date and time the Character was soft-deleted.
     *
     * @param deletedAt date and time the Character was soft-deleted
     */
    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
