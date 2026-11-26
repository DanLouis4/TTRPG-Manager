package com.danlouis.ttrpgmanager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Lob;

/**
 * Stores optional descriptive details for one Character.
 *
 * <p>Game System compatibility and user permissions are validated in the
 * service layer before records are saved.</p>
 *
 * @author Daniel Louis
 */
@Entity
@Table(name = "character_profiles", uniqueConstraints = {
        @UniqueConstraint(name = "uk_character_profiles_character", columnNames = "character_id")
})
public class CharacterProfile {

    // -------------------- Fields -------------------- //

    /** Database-generated identifier. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "character_profile_id", nullable = false, updatable = false)
    private Long characterProfileId;

    /** Associated Character. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "character_id", nullable = false, unique = true)
    private Character character;

    /** Optional description detail. */
    @Lob
    @Column(name = "description", columnDefinition = "LONGTEXT")
    private String description;

    /** Optional age detail. */
    @Column(name = "age", length = 50)
    private String age;

    /** Optional gender detail. */
    @Column(name = "gender", length = 100)
    private String gender;

    /** Optional height detail. */
    @Column(name = "height", length = 50)
    private String height;

    /** Optional weight detail. */
    @Column(name = "weight", length = 50)
    private String weight;

    /** Optional specialCharacteristics detail. */
    @Lob
    @Column(name = "special_characteristics", columnDefinition = "LONGTEXT")
    private String specialCharacteristics;

    // -------------------- Constructors -------------------- //

    /** Constructs an empty CharacterProfile for JPA. */
    public CharacterProfile() {
    }

    // -------------------- Getters and Setters -------------------- //

    /** Returns characterProfileId.
     * @return characterProfileId
     */
    public Long getCharacterProfileId() {
        return characterProfileId;
    }

    /** Sets characterProfileId.
     * @param characterProfileId characterProfileId
     */
    public void setCharacterProfileId(Long characterProfileId) {
        this.characterProfileId = characterProfileId;
    }

    /** Returns character.
     * @return character
     */
    public Character getCharacter() {
        return character;
    }

    /** Sets character.
     * @param character character
     */
    public void setCharacter(Character character) {
        this.character = character;
    }

    /** Returns description.
     * @return description
     */
    public String getDescription() {
        return description;
    }

    /** Sets description.
     * @param description description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /** Returns age.
     * @return age
     */
    public String getAge() {
        return age;
    }

    /** Sets age.
     * @param age age
     */
    public void setAge(String age) {
        this.age = age;
    }

    /** Returns gender.
     * @return gender
     */
    public String getGender() {
        return gender;
    }

    /** Sets gender.
     * @param gender gender
     */
    public void setGender(String gender) {
        this.gender = gender;
    }

    /** Returns height.
     * @return height
     */
    public String getHeight() {
        return height;
    }

    /** Sets height.
     * @param height height
     */
    public void setHeight(String height) {
        this.height = height;
    }

    /** Returns weight.
     * @return weight
     */
    public String getWeight() {
        return weight;
    }

    /** Sets weight.
     * @param weight weight
     */
    public void setWeight(String weight) {
        this.weight = weight;
    }

    /** Returns specialCharacteristics.
     * @return specialCharacteristics
     */
    public String getSpecialCharacteristics() {
        return specialCharacteristics;
    }

    /** Sets specialCharacteristics.
     * @param specialCharacteristics specialCharacteristics
     */
    public void setSpecialCharacteristics(String specialCharacteristics) {
        this.specialCharacteristics = specialCharacteristics;
    }
}
