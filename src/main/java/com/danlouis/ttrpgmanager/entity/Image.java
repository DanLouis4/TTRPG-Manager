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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Represents an image associated with a content record within RPGM Workbench.
 *
 * <p>Images are stored externally through Cloudinary while this entity stores
 * the Cloudinary asset information, delivery URL, ownership relationship,
 * and upload metadata required by the application.</p>
 *
 * <p>An image may belong to a Game System, Campaign, or Character. The
 * Campaign and Character identifiers are temporarily stored as numeric IDs
 * until their corresponding domain entities are implemented.</p>
 *
 * @author Daniel Louis
 */
@Entity
@Table(
        name = "images",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_images_game_system",
                    columnNames = {"game_system_id"}
            ),
            @UniqueConstraint(
                    name = "uk_images_campaign",
                    columnNames = {"campaign_id"}
            ),
            @UniqueConstraint(
                    name = "uk_images_character",
                    columnNames = {"character_id"}
            ),
            @UniqueConstraint(
                    name = "uk_images_cloudinary_asset",
                    columnNames = {"cloudinary_asset_id"}
            ),
            @UniqueConstraint(
                    name = "uk_images_cloudinary_public",
                    columnNames = {"cloudinary_public_id"}
            )
        }
)
public class Image {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "image_id", nullable = false, updatable = false)
    private Long imageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_system_id")
    private GameSystem gameSystem;

    @Column(name = "campaign_id")
    private Long campaignId;

    @Column(name = "character_id")
    private Long characterId;

    @Column(name = "cloudinary_asset_id", nullable = false, length = 255)
    private String cloudinaryAssetId;

    @Column(name = "cloudinary_public_id", nullable = false, length = 255)
    private String cloudinaryPublicId;

    @Column(name = "image_url", nullable = false, length = 2048)
    private String imageUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by_user_id", nullable = false)
    private User uploadedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "cleanup_pending", nullable = false)
    private boolean cleanupPending = false;

    /**
     * Constructs an empty Image instance for JPA.
     */
    public Image() {
    }

    /**
     * Constructs an image with its associated content record,
     * Cloudinary metadata, delivery URL, and uploading user.
     *
     * @param gameSystem the Game System associated with the image
     * @param campaignId the Campaign ID associated with the image
     * @param characterId the Character ID associated with the image
     * @param cloudinaryAssetId the immutable Cloudinary asset identifier
     * @param cloudinaryPublicId the Cloudinary public identifier
     * @param imageUrl the Cloudinary delivery URL
     * @param uploadedBy the user who uploaded the image
     */
    public Image(
            GameSystem gameSystem,
            Long campaignId,
            Long characterId,
            String cloudinaryAssetId,
            String cloudinaryPublicId,
            String imageUrl,
            User uploadedBy) {

        this.gameSystem = gameSystem;
        this.campaignId = campaignId;
        this.characterId = characterId;
        this.cloudinaryAssetId = cloudinaryAssetId;
        this.cloudinaryPublicId = cloudinaryPublicId;
        this.imageUrl = imageUrl;
        this.uploadedBy = uploadedBy;
    }

    /**
     * Returns the unique identifier for the image.
     *
     * @return the image ID
     */
    public Long getImageId() {
        return imageId;
    }

    /**
     * Sets the unique identifier for the image.
     *
     * @param imageId the image ID
     */
    public void setImageId(Long imageId) {
        this.imageId = imageId;
    }

    /**
     * Returns the Game System associated with the image.
     *
     * @return the associated Game System
     */
    public GameSystem getGameSystem() {
        return gameSystem;
    }

    /**
     * Sets the Game System associated with the image.
     *
     * @param gameSystem the associated Game System
     */
    public void setGameSystem(GameSystem gameSystem) {
        this.gameSystem = gameSystem;
    }

    /**
     * Returns the identifier of the Campaign associated with the image.
     *
     * @return the Campaign ID
     */
    public Long getCampaignId() {
        return campaignId;
    }

    /**
     * Sets the identifier of the Campaign associated with the image.
     *
     * @param campaignId the Campaign ID
     */
    public void setCampaignId(Long campaignId) {
        this.campaignId = campaignId;
    }

    /**
     * Returns the identifier of the Character associated with the image.
     *
     * @return the Character ID
     */
    public Long getCharacterId() {
        return characterId;
    }

    /**
     * Sets the identifier of the Character associated with the image.
     *
     * @param characterId the Character ID
     */
    public void setCharacterId(Long characterId) {
        this.characterId = characterId;
    }

    /**
     * Returns the immutable Cloudinary asset identifier.
     *
     * @return the Cloudinary asset ID
     */
    public String getCloudinaryAssetId() {
        return cloudinaryAssetId;
    }

    /**
     * Sets the immutable Cloudinary asset identifier.
     *
     * @param cloudinaryAssetId the Cloudinary asset ID
     */
    public void setCloudinaryAssetId(String cloudinaryAssetId) {
        this.cloudinaryAssetId = cloudinaryAssetId;
    }

    /**
     * Returns the Cloudinary public identifier used to manage the image.
     *
     * @return the Cloudinary public ID
     */
    public String getCloudinaryPublicId() {
        return cloudinaryPublicId;
    }

    /**
     * Sets the Cloudinary public identifier used to manage the image.
     *
     * @param cloudinaryPublicId the Cloudinary public ID
     */
    public void setCloudinaryPublicId(String cloudinaryPublicId) {
        this.cloudinaryPublicId = cloudinaryPublicId;
    }

    /**
     * Returns the Cloudinary delivery URL for the image.
     *
     * @return the image URL
     */
    public String getImageUrl() {
        return imageUrl;
    }

    /**
     * Sets the Cloudinary delivery URL for the image.
     *
     * @param imageUrl the image URL
     */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /**
     * Returns the user who uploaded the image.
     *
     * @return the uploading user
     */
    public User getUploadedBy() {
        return uploadedBy;
    }

    /**
     * Sets the user who uploaded the image.
     *
     * @param uploadedBy the uploading user
     */
    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    /**
     * Returns the date and time the image record was created.
     *
     * @return the creation timestamp
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets the image record creation timestamp.
     *
     * @param createdAt the creation timestamp
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Returns the date and time the image record was last updated.
     *
     * @return the last update timestamp
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Sets the image record update timestamp.
     *
     * @param updatedAt the update timestamp
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Returns whether the image is pending cleanup.
     *
     * @return true if cleanup is pending, false otherwise
     */
    public boolean isCleanupPending() {
        return cleanupPending;
    }

    /**
     * Sets the cleanup pending status for the image.
     *
     * @param cleanupPending true if cleanup is pending, false otherwise
     */
    public void setCleanupPending(boolean cleanupPending) {
        this.cleanupPending = cleanupPending;
    }
}