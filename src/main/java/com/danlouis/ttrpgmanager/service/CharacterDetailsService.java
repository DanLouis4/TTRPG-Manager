package com.danlouis.ttrpgmanager.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.entity.CharacterOption;
import com.danlouis.ttrpgmanager.entity.CharacterProfile;
import com.danlouis.ttrpgmanager.entity.CharacterStat;
import com.danlouis.ttrpgmanager.entity.OptionGroup;
import com.danlouis.ttrpgmanager.entity.OptionValue;
import com.danlouis.ttrpgmanager.entity.StatDefinition;
import com.danlouis.ttrpgmanager.entity.SystemTerm;
import com.danlouis.ttrpgmanager.repository.CharacterOptionRepository;
import com.danlouis.ttrpgmanager.repository.CharacterProfileRepository;
import com.danlouis.ttrpgmanager.repository.CharacterStatRepository;
import com.danlouis.ttrpgmanager.repository.OptionValueRepository;
import com.danlouis.ttrpgmanager.repository.StatDefinitionRepository;

/**
 * Manages optional Character details while enforcing existing record ownership
 * and Game System compatibility rules.
 *
 * <p>These methods are not exposed by a controller until the guided Character
 * form is implemented. Replacing selections uses an all-or-nothing transaction.</p>
 *
 * @author Daniel Louis
 */
@Service
public class CharacterDetailsService {

    private final CharacterService characterService;
    private final CharacterProfileRepository profileRepository;
    private final CharacterOptionRepository optionRepository;
    private final CharacterStatRepository statRepository;
    private final OptionValueRepository optionValueRepository;
    private final StatDefinitionRepository statDefinitionRepository;

    public CharacterDetailsService(CharacterService characterService,
            CharacterProfileRepository profileRepository,
            CharacterOptionRepository optionRepository,
            CharacterStatRepository statRepository,
            OptionValueRepository optionValueRepository,
            StatDefinitionRepository statDefinitionRepository) {
        this.characterService = characterService;
        this.profileRepository = profileRepository;
        this.optionRepository = optionRepository;
        this.statRepository = statRepository;
        this.optionValueRepository = optionValueRepository;
        this.statDefinitionRepository = statDefinitionRepository;
    }

    // -------------------- Retrieval Methods -------------------- //

    /** Returns the optional profile of an accessible Character. */
    @Transactional(readOnly = true)
    public CharacterProfile getProfile(Long characterId, String username) {
        characterService.getViewableCharacterById(characterId, username);
        return profileRepository.findByCharacter_CharacterId(characterId).orElse(null);
    }

    /** Returns selected options of an accessible Character. */
    @Transactional(readOnly = true)
    public List<CharacterOption> getOptions(Long characterId, String username) {
        characterService.getViewableCharacterById(characterId, username);
        return optionRepository.findByCharacter_CharacterIdOrderByCharacterOptionIdAsc(characterId);
    }

    /** Returns statistics of an accessible Character. */
    @Transactional(readOnly = true)
    public List<CharacterStat> getStats(Long characterId, String username) {
        characterService.getViewableCharacterById(characterId, username);
        return statRepository.findByCharacter_CharacterIdOrderByCharacterStatIdAsc(characterId);
    }

    // -------------------- Profile Management -------------------- //

    /**
     * Saves optional descriptive fields without allowing callers to alter the
     * profile identifier or parent Character relationship.
     */
    @Transactional
    public CharacterProfile saveProfile(Long characterId, String username, CharacterProfile submitted) {
        Character character = characterService.getManageableCharacterById(characterId, username);
        if (submitted == null) {
            throw new IllegalArgumentException("Character profile details are required.");
        }
        validateLength(submitted.getAge(), 50, "Age");
        validateLength(submitted.getGender(), 100, "Gender");
        validateLength(submitted.getHeight(), 50, "Height");
        validateLength(submitted.getWeight(), 50, "Weight");

        CharacterProfile profile = profileRepository.findByCharacter_CharacterId(characterId)
                .orElseGet(CharacterProfile::new);
        profile.setCharacter(character);
        profile.setDescription(submitted.getDescription());
        profile.setAge(submitted.getAge());
        profile.setGender(submitted.getGender());
        profile.setHeight(submitted.getHeight());
        profile.setWeight(submitted.getWeight());
        profile.setSpecialCharacteristics(submitted.getSpecialCharacteristics());
        return profileRepository.save(profile);
    }

    // -------------------- Option Management -------------------- //

    /**
     * Replaces a Character's selected option values after validating their
     * system, active status, duplicate IDs, and single-choice group limits.
     * An empty list clears all selections.
     */
    @Transactional
    public List<CharacterOption> replaceOptions(Long characterId, String username, List<Long> optionValueIds) {
        Character character = characterService.getManageableCharacterById(characterId, username);
        if (optionValueIds == null) {
            throw new IllegalArgumentException("Option selections are required (use an empty list to clear).");
        }
        Set<Long> seen = new HashSet<>();
        Set<String> singleChoiceScopes = new HashSet<>();
        List<OptionValue> values = new ArrayList<>();
        for (Long valueId : optionValueIds) {
            if (valueId == null || !seen.add(valueId)) {
                throw new IllegalArgumentException("Duplicate or missing Character option selection.");
            }
            OptionValue value = optionValueRepository.findById(valueId)
                    .orElseThrow(() -> new IllegalArgumentException("Character option unavailable."));
            OptionGroup group = value.getOptionGroup();
            SystemTerm term = group == null ? null : group.getSystemTerm();
            if (!value.isActive() || group == null || !group.isActive()
                    || term == null || !term.isActive()
                    || term.getGameSystem() == null
                    || !character.getGameSystem().getGameSystemId()
                            .equals(term.getGameSystem().getGameSystemId())) {
                throw new IllegalArgumentException("Character option is not available for this Game System.");
            }
            // A single-choice child group is single-choice PER selected parent
            // value. Different Classes may each have their own Subclass.
            // Root groups remain single-choice across the whole group.
            if (!group.isAllowMultiple()) {
                Long parentValueId = value.getParentOptionValue() == null
                        ? null : value.getParentOptionValue().getOptionValueId();
                String scope = group.getOptionGroupId() + ":" +
                        (parentValueId == null ? "root" : parentValueId);
                if (!singleChoiceScopes.add(scope)) {
                    throw new IllegalArgumentException("Only one selection is allowed for "
                            + group.getGroupName() + " under the same parent selection.");
                }
            }
            values.add(value);
        }

        optionRepository.deleteAll(optionRepository.findByCharacter_CharacterIdOrderByCharacterOptionIdAsc(characterId));
        optionRepository.flush();
        List<CharacterOption> selections = new ArrayList<>();
        for (OptionValue value : values) {
            CharacterOption selection = new CharacterOption();
            selection.setCharacter(character);
            selection.setOptionValue(value);
            selections.add(selection);
        }
        return optionRepository.saveAll(selections);
    }

    // -------------------- Statistic Management -------------------- //

    /**
     * Replaces a Character's statistic values after validating all submitted
     * definition IDs, system relationships, and value lengths. An empty map
     * clears all values; an empty or null individual value is not stored.
     */
    @Transactional
    public List<CharacterStat> replaceStats(Long characterId, String username, Map<Long, String> statValues) {
        Character character = characterService.getManageableCharacterById(characterId, username);
        if (statValues == null) {
            throw new IllegalArgumentException("Statistic values are required (use an empty map to clear).");
        }
        Map<StatDefinition, String> validated = new HashMap<>();
        for (Map.Entry<Long, String> entry : statValues.entrySet()) {
            if (entry.getKey() == null) {
                throw new IllegalArgumentException("Statistic definition is required.");
            }
            StatDefinition definition = statDefinitionRepository.findById(entry.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Character statistic unavailable."));
            SystemTerm term = definition.getSystemTerm();
            if (!definition.isActive() || term == null || !term.isActive()
                    || term.getGameSystem() == null
                    || !character.getGameSystem().getGameSystemId()
                            .equals(term.getGameSystem().getGameSystemId())) {
                throw new IllegalArgumentException("Character statistic is not available for this Game System.");
            }
            String value = entry.getValue() == null ? null : entry.getValue().trim();
            validateLength(value, 50, "Statistic value");
            if (value != null && !value.isEmpty()) {
                validated.put(definition, value);
            }
        }

        statRepository.deleteAll(statRepository.findByCharacter_CharacterIdOrderByCharacterStatIdAsc(characterId));
        statRepository.flush();
        List<CharacterStat> result = new ArrayList<>();
        for (Map.Entry<StatDefinition, String> entry : validated.entrySet()) {
            CharacterStat stat = new CharacterStat();
            stat.setCharacter(character);
            stat.setStatDefinition(entry.getKey());
            stat.setStatValue(entry.getValue());
            result.add(stat);
        }
        return statRepository.saveAll(result);
    }

    private void validateLength(String value, int maximum, String label) {
        if (value != null && value.length() > maximum) {
            throw new IllegalArgumentException(label + " cannot exceed " + maximum + " characters.");
        }
    }
}
