package com.danlouis.ttrpgmanager.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Represents a tabletop roleplaying game campaign managed within the RPGM
 * Workbench application.
 *
 * <p>
 * A campaign is an ongoing story or series of adventures set within a specific
 * game system. It is owned by one user with Campaign Management permissions and
 * may contain multiple participating characters.</p>
 *
 * @author Dan Louis
 */
@Entity
@Table(name = "campaigns")
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "campaign_id", nullable = false, updatable = false)
    private Long campaignId;


    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "game_system_id", nullable = true)
    private GameSystem gameSystem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User owner;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Lob
    @Column(name = "description", columnDefinition = "LONGTEXT")
    private String description;

    @Column(name = "is_public", nullable = false)
    private boolean isPublic = true;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "is_cloneable", nullable = false)
    private boolean isCloneable = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cloned_from_campaign_id")
    private Campaign clonedFromCampaign;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_added_by_user_id")
    private User originalAddedBy;
    @Column(name = "is_flagged", nullable = false)
    private boolean isFlagged = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted = false;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    // -------------------- Constructors -------------------- //
    /**
     * Constructs an empty Campaign instance for JPA.
     */
    public Campaign() {
    }

    /**
     * Constructs a campaign with its required relationships, descriptive
     * information, and visibility settings.
     *
     * @param gameSystem the game system associated with the campaign
     * @param owner the user who owns the campaign
     * @param name the campaign's display name
     * @param description descriptive information about the campaign
     * @param isPublic whether the campaign is publicly viewable
     */

    public Campaign(
            User owner, GameSystem gameSystem, String name, String description, boolean isPublic, boolean isActive, boolean isCloneable) {
        this.gameSystem = gameSystem;
        this.owner = owner;
        this.name = name;
        this.description = description;
        this.isPublic = isPublic;
        this.isActive = isActive;
        this.isCloneable = isCloneable;    }

    // -------------------- Getters and Setters -------------------- //
    /**
     * Returns the campaign's unique identifier.
     *
     * @return the campaign ID
     */
    public Long getCampaignId() {
        return campaignId;
    }

    public void setCampaignId(Long campaignId) {
        this.campaignId = campaignId;
    }

    /**
     * Returns the game system used by the campaign.
     *
     * @return the associated game system
     */
    public GameSystem getGameSystem() {
        return gameSystem;
    }

    public void setGameSystem(GameSystem gameSystem) {
        this.gameSystem = gameSystem;
    }

    /**
     * Returns the user who owns the campaign.
     *
     * @return the campaign owner
     */
    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    /**
     * Returns the campaign name.
     *
     * @return the campaign name
     */
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the campaign description.
     *
     * @return the campaign description
     */
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Indicates whether the campaign is publicly viewable.
     *
     * @return true when public; otherwise false
     */
    public boolean isPublic() {
        return isPublic;
    }

    public void setPublic(boolean isPublic) {
        this.isPublic = isPublic;
    }

    /**
     * Indicates whether the campaign is active.
     *
     * @return true when active; otherwise false
     */
    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean isActive) {
        this.isActive = isActive;
    }

    /**
     * Indicates whether the campaign can be cloned.
     *
     * @return true when cloneable; otherwise false
     */
    public boolean isCloneable() {
        return isCloneable;
    }

    /**
     * Sets whether the campaign can be cloned.
     *
     * @param isCloneable true to allow cloning; otherwise false
     */
    public void setCloneable(boolean isCloneable) {
        this.isCloneable = isCloneable;
    }

    /**
     * Returns the campaign from which this campaign was cloned.
     *
     * @return the source campaign, or null for an original campaign
     */
    public Campaign getClonedFromCampaign() {
        return clonedFromCampaign;
    }

    public void setClonedFromCampaign(Campaign clonedFromCampaign) {
        this.clonedFromCampaign = clonedFromCampaign;
    }

    /**
     * Returns the user who originally added the Game System
     * at the beginning of this clone lineage.
     *
     * @return original adding user, or null for an original system
     */
    public User getOriginalAddedBy() {
        return originalAddedBy;
    }

    /**
     * Sets the user who originally added the Game System
     * at the beginning of this clone lineage.
     *
     * @param originalAddedBy original adding user
     */
    public void setOriginalAddedBy(User originalAddedBy) {
        this.originalAddedBy = originalAddedBy;
    }

    /**
     * Indicates whether the campaign is flagged for moderation.
     *
     * @return true when flagged; otherwise false
     */
    public boolean isFlagged() {
        return isFlagged;
    }

    public void setFlagged(boolean isFlagged) {
        this.isFlagged = isFlagged;
    }

    /**
     * Returns the date and time the campaign was created.
     *
     * @return the creation timestamp
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Returns the date and time the campaign was last updated.
     *
     * @return the last update timestamp
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Indicates whether the campaign is deleted.
     *
     * @return true when deleted; otherwise false
     */
    public boolean isDeleted() {
        return isDeleted;
    }

    public void setDeleted(boolean isDeleted) {
        this.isDeleted = isDeleted;
    }

    /**
     * Returns the date and time the campaign was deleted.
     *
     * @return the deletion timestamp
     */
    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
