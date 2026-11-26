package com.danlouis.ttrpgmanager.service;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.entity.StatDefinition;
import com.danlouis.ttrpgmanager.entity.SystemTerm;
import com.danlouis.ttrpgmanager.repository.StatDefinitionRepository;
import com.danlouis.ttrpgmanager.repository.SystemTermRepository;

/**
 * Builds Game System-defined Character statistic configuration sections.
 * Values are recorded, not calculated or evaluated against game rules.
 *
 * @author Daniel Louis
 */
@Service
public class CharacterStatConfigurationService {

    private final CharacterService characterService;
    private final SystemTermRepository termRepository;
    private final StatDefinitionRepository definitionRepository;

    public CharacterStatConfigurationService(CharacterService characterService,
            SystemTermRepository termRepository, StatDefinitionRepository definitionRepository) {
        this.characterService = characterService;
        this.termRepository = termRepository;
        this.definitionRepository = definitionRepository;
    }

    @Transactional(readOnly = true)
    public List<StatSection> getSections(Long characterId, String username) {
        Character character = characterService.getManageableCharacterById(characterId, username);
        List<StatSection> sections = new ArrayList<>();
        for (SystemTerm term : termRepository
                .findByGameSystemAndActiveTrueOrderByDisplayOrderAscSingularLabelAsc(character.getGameSystem())) {
            if (!term.isHasStats()) {
                continue;
            }
            List<StatDefinition> definitions = definitionRepository
                    .findBySystemTermAndActiveTrueOrderByDisplayOrderAscStatNameAsc(term);
            sections.add(new StatSection(term, definitions));
        }
        return sections;
    }

    public static final class StatSection {
        private final SystemTerm term;
        private final List<StatDefinition> definitions;
        private final List<StatNode> roots;
        private final List<StatDisplayBlock> displayBlocks;

        public StatSection(SystemTerm term, List<StatDefinition> definitions) {
            this.term = term;
            this.definitions = definitions;
            this.roots = buildTree(definitions);
            this.displayBlocks = buildDisplayBlocks(this.roots);
        }

        public SystemTerm getTerm() { return term; }
        public List<StatDefinition> getDefinitions() { return definitions; }
        public List<StatNode> getRoots() { return roots; }
        public List<StatDisplayBlock> getDisplayBlocks() { return displayBlocks; }
    }

    /** Node used only for rendering. It does not modify the JPA model. */
    public static final class StatNode {
        private final StatDefinition definition;
        private final List<StatNode> children = new ArrayList<>();

        public StatNode(StatDefinition definition) { this.definition = definition; }
        public StatDefinition getDefinition() { return definition; }
        public List<StatNode> getChildren() { return children; }
    }

    /**
     * Presentation-only block: a hierarchical parent, or a consecutive run
     * of independent root Stats. Keeping runs separate preserves display order.
     */
    public static final class StatDisplayBlock {
        private final List<StatNode> nodes;
        private final boolean standalone;

        private StatDisplayBlock(List<StatNode> nodes, boolean standalone) {
            this.nodes = nodes;
            this.standalone = standalone;
        }

        public List<StatNode> getNodes() { return nodes; }
        public boolean isStandalone() { return standalone; }
    }

    private static List<StatDisplayBlock> buildDisplayBlocks(List<StatNode> roots) {
        List<StatDisplayBlock> blocks = new ArrayList<>();
        List<StatNode> standaloneRun = new ArrayList<>();
        for (StatNode node : roots) {
            if (node.getChildren().isEmpty()) {
                standaloneRun.add(node);
            } else {
                if (!standaloneRun.isEmpty()) {
                    blocks.add(new StatDisplayBlock(new ArrayList<>(standaloneRun), true));
                    standaloneRun.clear();
                }
                blocks.add(new StatDisplayBlock(List.of(node), false));
            }
        }
        if (!standaloneRun.isEmpty()) {
            blocks.add(new StatDisplayBlock(new ArrayList<>(standaloneRun), true));
        }
        return blocks;
    }

    /** Preserves the repository's display order while grouping by parent Stat. */
    private static List<StatNode> buildTree(List<StatDefinition> definitions) {
        Map<Long, StatNode> nodes = new LinkedHashMap<>();
        for (StatDefinition definition : definitions) {
            nodes.put(definition.getStatDefinitionId(), new StatNode(definition));
        }
        List<StatNode> roots = new ArrayList<>();
        for (StatDefinition definition : definitions) {
            StatNode node = nodes.get(definition.getStatDefinitionId());
            StatDefinition parent = definition.getParentStat();
            Long parentId = parent == null ? null : parent.getStatDefinitionId();
            if (parentId == null || !nodes.containsKey(parentId)
                    || parentId.equals(definition.getStatDefinitionId())
                    || createsCycle(definition, nodes)) {
                roots.add(node);
            } else {
                nodes.get(parentId).getChildren().add(node);
            }
        }
        return roots;
    }

    /** Malformed parent chains must never cause recursive template rendering. */
    private static boolean createsCycle(StatDefinition definition, Map<Long, StatNode> nodes) {
        Set<Long> visited = new HashSet<>();
        visited.add(definition.getStatDefinitionId());
        StatDefinition current = definition.getParentStat();
        while (current != null && nodes.containsKey(current.getStatDefinitionId())) {
            if (!visited.add(current.getStatDefinitionId())) return true;
            current = current.getParentStat();
        }
        return false;
    }
}
