package com.danlouis.ttrpgmanager.form;

import com.danlouis.ttrpgmanager.entity.Character.CharacterType;
import com.danlouis.ttrpgmanager.entity.Character.Visibility;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Holds browser-editable fields for creating or updating a Character.
 *
 * <p>Form validation checks required and length-limited fields. The service
 * layer must additionally verify that the Game System exists and that the
 * current user is authorized to create or modify the Character.</p>
 *
 * <p>Ownership, moderation flags, audit timestamps, and soft-deletion fields
 * are deliberately excluded because they are application-controlled.</p>
 *
 * @author Daniel Louis
 */
public class CharacterForm {

    // -------------------- Fields -------------------- //

    /** Identifier of the Game System selected for this Character. */
    @NotNull(message = "A Game System is required.")
    private Long gameSystemId;

    /** Required display name, limited to the database column length. */
    @NotBlank(message = "Character name is required.")
    @Size(max = 150, message = "Character name cannot exceed 150 characters.")
    private String characterName;

    /** Character category; defaults to player character. */
    @NotNull(message = "Character type is required.")
    private CharacterType characterType = CharacterType.Player_Character;

    /** Public access setting; defaults to public. */
    @NotNull(message = "Visibility is required.")
    private Visibility visibility = Visibility.Public;

    /** Optional portrait URL, constrained to the database column length. */
    @Size(max = 2048, message = "Image URL cannot exceed 2048 characters.")
    private String imageUrl;


    // -------------------- Character Profile -------------------- //

    @Size(max = 50) private String age;
    @Size(max = 100) private String gender;
    @Size(max = 50) private String height;
    @Size(max = 50) private String weight;
    private String description;
    private String specialCharacteristics;

    // Cloudinary metadata is managed by ImageService, never trusted as an owner ID.
    private String imageAssetId;
    private String imagePublicId;
    private boolean imageRemoved;

    // -------------------- Constructors -------------------- //

    /**
     * Constructs an empty CharacterForm for Spring MVC form binding.
     */
    public CharacterForm() {
    }

    // -------------------- Getters and Setters -------------------- //

    /**
     * Returns identifier of the selected Game System.
     *
     * @return the selected Game System ID
     */
    public Long getGameSystemId() {
        return gameSystemId;
    }

    /**
     * Sets identifier of the selected Game System.
     *
     * @param gameSystemId identifier of the selected Game System
     */
    public void setGameSystemId(Long gameSystemId) {
        this.gameSystemId = gameSystemId;
    }

    /**
     * Returns Character display name entered in the form.
     *
     * @return the Character name
     */
    public String getCharacterName() {
        return characterName;
    }

    /**
     * Sets Character display name entered in the form.
     *
     * @param characterName Character display name entered in the form
     */
    public void setCharacterName(String characterName) {
        this.characterName = characterName;
    }

    /**
     * Returns Character category selected by the user.
     *
     * @return the Character type
     */
    public CharacterType getCharacterType() {
        return characterType;
    }

    /**
     * Sets Character category selected by the user.
     *
     * @param characterType Character category selected by the user
     */
    public void setCharacterType(CharacterType characterType) {
        this.characterType = characterType;
    }

    /**
     * Returns visibility setting selected by the user.
     *
     * @return the selected visibility
     */
    public Visibility getVisibility() {
        return visibility;
    }

    /**
     * Sets visibility setting selected by the user.
     *
     * @param visibility visibility setting selected by the user
     */
    public void setVisibility(Visibility visibility) {
        this.visibility = visibility;
    }

    /**
     * Returns optional Character image URL.
     *
     * @return the Character image URL
     */
    public String getImageUrl() {
        return imageUrl;
    }

    /**
     * Sets optional Character image URL.
     *
     * @param imageUrl optional Character image URL
     */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    public String getAge() { return age; }
    public void setAge(String age) { this.age = age; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getHeight() { return height; }
    public void setHeight(String height) { this.height = height; }
    public String getWeight() { return weight; }
    public void setWeight(String weight) { this.weight = weight; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSpecialCharacteristics() { return specialCharacteristics; }
    public void setSpecialCharacteristics(String specialCharacteristics) { this.specialCharacteristics = specialCharacteristics; }
    public String getImageAssetId() { return imageAssetId; }
    public void setImageAssetId(String imageAssetId) { this.imageAssetId = imageAssetId; }
    public String getImagePublicId() { return imagePublicId; }
    public void setImagePublicId(String imagePublicId) { this.imagePublicId = imagePublicId; }
    public boolean isImageRemoved() { return imageRemoved; }
    public void setImageRemoved(boolean imageRemoved) { this.imageRemoved = imageRemoved; }
}
