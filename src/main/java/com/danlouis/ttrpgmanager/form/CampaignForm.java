
package com.danlouis.ttrpgmanager.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Represents user-submitted form data used to create or update a
 * Campaign.
 *
 * The form contains only values that may be modified through the
 * browser interface. Ownership, administrative flags, cloning
 * information, and audit data are managed by the application.
 *
 * @author Daniel Louis
 */
public class CampaignForm {

    @NotBlank(message = "Campaign name is required.")
    @Size(max = 150,
          message = "Campaign name cannot exceed 150 characters.")
    private String name;

    @NotNull(message = "A Game System is required.")
    private Long gameSystemId;

    private String description;

    private boolean isPublic = true;

    private boolean isActive = true;

    private boolean isCloneable = false;

    // Cloudinary metadata used by the shared Campaign image uploader.
    private String imageAssetId;
    private String imagePublicId;
    private String imageUrl;
    private boolean imageRemoved;


    /**
     * Constructs an empty CampaignForm for Spring form binding.
     */
    public CampaignForm() {
    }


    // -------------------- Getters and Setters -------------------- //

    /**
     * Returns the Campaign name.
     *
     * @return the Campaign name
     */
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the selected Game System identifier.
     *
     * @return the Game System ID
     */
    public Long getGameSystemId() {
        return gameSystemId;
    }

    public void setGameSystemId(Long gameSystemId) {
        this.gameSystemId = gameSystemId;
    }

    /**
     * Returns the Campaign description.
     *
     * @return the Campaign description
     */
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Indicates whether the Campaign should be publicly viewable.
     *
     * @return true when public; otherwise false
     */
    public boolean getIsPublic() {
        return isPublic;
    }

    public void setIsPublic(boolean isPublic) {
        this.isPublic = isPublic;
    }

    /**
     * Indicates whether the Campaign is active.
     *
     * @return true when active; otherwise false
     */
    public boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(boolean isActive) {
        this.isActive = isActive;
    }

    /**
     * Indicates whether the Campaign can be cloned.
     *
     * @return true when cloneable; otherwise false
     */
    public boolean getIsCloneable() {
        return isCloneable;
    }

    public void setIsCloneable(boolean isCloneable) {
        this.isCloneable = isCloneable;
    }

    /** Cloudinary asset identifier submitted by the image uploader. */
    public String getImageAssetId() { return imageAssetId; }
    public void setImageAssetId(String imageAssetId) { this.imageAssetId = imageAssetId; }

    /** Cloudinary public identifier submitted by the image uploader. */
    public String getImagePublicId() { return imagePublicId; }
    public void setImagePublicId(String imagePublicId) { this.imagePublicId = imagePublicId; }

    /** Original Cloudinary delivery URL. */
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    /** True when the user explicitly removes the current image. */
    public boolean isImageRemoved() { return imageRemoved; }
    public void setImageRemoved(boolean imageRemoved) { this.imageRemoved = imageRemoved; }
}
