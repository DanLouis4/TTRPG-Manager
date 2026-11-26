package com.danlouis.ttrpgmanager.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.entity.CharacterStat;
import com.danlouis.ttrpgmanager.service.CharacterDetailsService;
import com.danlouis.ttrpgmanager.service.CharacterService;
import com.danlouis.ttrpgmanager.service.CharacterStatConfigurationService;

/**
 * Handles owner-only Character statistic configuration.
 *
 * @author Daniel Louis
 */
@Controller
@RequestMapping("/characters/{characterId}/configure/stats")
public class CharacterStatConfigurationController {

    private final CharacterService characterService;
    private final CharacterDetailsService detailsService;
    private final CharacterStatConfigurationService configurationService;

    public CharacterStatConfigurationController(CharacterService characterService,
            CharacterDetailsService detailsService,
            CharacterStatConfigurationService configurationService) {
        this.characterService = characterService;
        this.detailsService = detailsService;
        this.configurationService = configurationService;
    }

    @GetMapping
    public String showStats(@PathVariable Long characterId, Authentication authentication, Model model) {
        String username = authentication == null ? null : authentication.getName();
        try {
            Character character = characterService.getManageableCharacterById(characterId, username);
            Map<Long, String> values = new HashMap<>();
            for (CharacterStat stat : detailsService.getStats(characterId, username)) {
                values.put(stat.getStatDefinition().getStatDefinitionId(), stat.getStatValue());
            }
            model.addAttribute("character", character);
            model.addAttribute("statSections", configurationService.getSections(characterId, username));
            model.addAttribute("statValues", values);
            return "characters/configure-stats";
        } catch (SecurityException exception) {
            return "redirect:/characters?status=unauthorized";
        } catch (IllegalArgumentException exception) {
            return "redirect:/characters?status=unavailable";
        }
    }

    @PostMapping
    public String saveStats(@PathVariable Long characterId,
            @RequestParam Map<String, String> submitted,
            Authentication authentication, RedirectAttributes redirectAttributes) {
        String username = authentication == null ? null : authentication.getName();
        try {
            characterService.getManageableCharacterById(characterId, username);
            // Do not accept arbitrary IDs or hidden values from another Game System.
            // The existing details service independently validates every definition.
            Map<Long, String> values = new HashMap<>();
            for (Map.Entry<String, String> entry : submitted.entrySet()) {
                if (entry.getKey().startsWith("stat_")) {
                    Long id = Long.valueOf(entry.getKey().substring(5));
                    values.put(id, entry.getValue());
                }
            }
            detailsService.replaceStats(characterId, username, values);
            redirectAttributes.addFlashAttribute("message", "Character statistics saved successfully.");
            return "redirect:/characters/" + characterId;
        } catch (SecurityException exception) {
            return "redirect:/characters?status=unauthorized";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/characters/" + characterId + "/configure/stats";
        }
    }
}
