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
import jakarta.persistence.ManyToOne;

/**
 * Records one option value selected for a Character.
 *
 * <p>Game System compatibility and user permissions are validated in the
 * service layer before records are saved.</p>
 *
 * @author Daniel Louis
 */
@Entity
@Table(name = "character_options", uniqueConstraints = {
        @UniqueConstraint(name = "uk_character_options_character_value", columnNames = {"character_id", "option_value_id"})
})
public class CharacterOption {

    // -------------------- Fields -------------------- //

    /** Database-generated identifier. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "character_option_id", nullable = false, updatable = false)
    private Long characterOptionId;

    /** Associated Character. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "character_id", nullable = false)
    private Character character;

    /** Associated OptionValue. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "option_value_id", nullable = false)
    private OptionValue optionValue;

    // -------------------- Constructors -------------------- //

    /** Constructs an empty CharacterOption for JPA. */
    public CharacterOption() {
    }

    // -------------------- Getters and Setters -------------------- //

    /** Returns characterOptionId.
     * @return characterOptionId
     */
    public Long getCharacterOptionId() {
        return characterOptionId;
    }

    /** Sets characterOptionId.
     * @param characterOptionId characterOptionId
     */
    public void setCharacterOptionId(Long characterOptionId) {
        this.characterOptionId = characterOptionId;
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

    /** Returns optionValue.
     * @return optionValue
     */
    public OptionValue getOptionValue() {
        return optionValue;
    }

    /** Sets optionValue.
     * @param optionValue optionValue
     */
    public void setOptionValue(OptionValue optionValue) {
        this.optionValue = optionValue;
    }
}
