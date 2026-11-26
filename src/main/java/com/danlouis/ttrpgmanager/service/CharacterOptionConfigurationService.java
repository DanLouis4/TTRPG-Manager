package com.danlouis.ttrpgmanager.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.entity.OptionGroup;
import com.danlouis.ttrpgmanager.entity.OptionValue;
import com.danlouis.ttrpgmanager.entity.SystemTerm;
import com.danlouis.ttrpgmanager.repository.OptionGroupRepository;
import com.danlouis.ttrpgmanager.repository.OptionValueRepository;
import com.danlouis.ttrpgmanager.repository.SystemTermRepository;

/**
 * Builds Game System-driven Character option configuration sections.
 * Rule legality remains the Player's responsibility; only configured
 * selectable values are presented.
 *
 * @author Daniel Louis
 */
@Service
public class CharacterOptionConfigurationService {

    private final CharacterService characterService;
    private final SystemTermRepository termRepository;
    private final OptionGroupRepository groupRepository;
    private final OptionValueRepository valueRepository;

    public CharacterOptionConfigurationService(CharacterService characterService,
            SystemTermRepository termRepository, OptionGroupRepository groupRepository,
            OptionValueRepository valueRepository) {
        this.characterService = characterService;
        this.termRepository = termRepository;
        this.groupRepository = groupRepository;
        this.valueRepository = valueRepository;
    }

    @Transactional(readOnly = true)
    public List<TermSection> getSections(Long characterId, String username) {
        Character character = characterService.getManageableCharacterById(characterId, username);
        List<TermSection> sections = new ArrayList<>();
        for (SystemTerm term : termRepository
                .findByGameSystemAndActiveTrueOrderByDisplayOrderAscSingularLabelAsc(character.getGameSystem())) {
            if (!term.isHasCharacterOptions()) {
                continue;
            }
            List<GroupSection> groups = new ArrayList<>();
            for (OptionGroup group : groupRepository
                    .findBySystemTermAndActiveTrueOrderByDisplayOrderAscGroupNameAsc(term)) {
                List<OptionValue> values = valueRepository
                        .findByOptionGroupAndActiveTrueOrderByDisplayOrderAscValueNameAsc(group);
                groups.add(new GroupSection(group, values));
            }
            sections.add(new TermSection(term, groups));
        }
        return sections;
    }

    public static final class TermSection {
        private final SystemTerm term;
        private final List<GroupSection> groups;

        public TermSection(SystemTerm term, List<GroupSection> groups) {
            this.term = term;
            this.groups = groups;
        }

        public SystemTerm getTerm() { return term; }
        public List<GroupSection> getGroups() { return groups; }
    }

    public static final class GroupSection {
        private final OptionGroup group;
        private final List<OptionValue> values;

        public GroupSection(OptionGroup group, List<OptionValue> values) {
            this.group = group;
            this.values = values;
        }

        public OptionGroup getGroup() { return group; }
        public List<OptionValue> getValues() { return values; }
    }
}
