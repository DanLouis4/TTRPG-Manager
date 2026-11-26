package com.danlouis.ttrpgmanager.entity;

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
 * Stores a text value for one Character statistic definition.
 *
 * <p>Game System compatibility and user permissions are validated in the
 * service layer before records are saved.</p>
 *
 * @author Daniel Louis
 */
@Entity
@Table(name = "character_stats", uniqueConstraints = {
        @UniqueConstraint(name = "uk_character_stats_character_stat", columnNames = {"character_id", "stat_definition_id"})
})
public class CharacterStat {

    // -------------------- Fields -------------------- //

    /** Database-generated identifier. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "character_stat_id", nullable = false, updatable = false)
    private Long characterStatId;

    /** Associated Character. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "character_id", nullable = false)
    private Character character;

    /** Associated StatDefinition. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stat_definition_id", nullable = false)
    private StatDefinition statDefinition;

    /** Optional statValue detail. */
    @Column(name = "stat_value", length = 50)
    private String statValue;

    // -------------------- Constructors -------------------- //

    /** Constructs an empty CharacterStat for JPA. */
    public CharacterStat() {
    }

    // -------------------- Getters and Setters -------------------- //

    /** Returns characterStatId.
     * @return characterStatId
     */
    public Long getCharacterStatId() {
        return characterStatId;
    }

    /** Sets characterStatId.
     * @param characterStatId characterStatId
     */
    public void setCharacterStatId(Long characterStatId) {
        this.characterStatId = characterStatId;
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

    /** Returns statDefinition.
     * @return statDefinition
     */
    public StatDefinition getStatDefinition() {
        return statDefinition;
    }

    /** Sets statDefinition.
     * @param statDefinition statDefinition
     */
    public void setStatDefinition(StatDefinition statDefinition) {
        this.statDefinition = statDefinition;
    }

    /** Returns statValue.
     * @return statValue
     */
    public String getStatValue() {
        return statValue;
    }

    /** Sets statValue.
     * @param statValue statValue
     */
    public void setStatValue(String statValue) {
        this.statValue = statValue;
    }
}
