
package com.danlouis.ttrpgmanager.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.danlouis.ttrpgmanager.entity.Campaign;
import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.entity.CampaignSection;
import com.danlouis.ttrpgmanager.entity.GameSystem;
import com.danlouis.ttrpgmanager.service.CampaignSectionService;
import com.danlouis.ttrpgmanager.service.CampaignService;
import com.danlouis.ttrpgmanager.service.CharacterService;
import com.danlouis.ttrpgmanager.service.GameSystemService;
import com.danlouis.ttrpgmanager.service.TrashBinService;


/**
 * Handles access to the authenticated user's Trash Bin.
 *
 * <p>
 * The Trash Bin contains soft-deleted Game Systems, Campaigns,
 * and Characters owned by the current user. Deleted records
 * remain available for review, restoration, or permanent purging.
 * </p>
 *
 * @author Daniel Louis
 */
@Controller
@RequestMapping("/trashbin")
public class TrashBinController {

    private final CampaignService campaignService;
    private final CampaignSectionService campaignSectionService;
    private final GameSystemService gameSystemService;
    private final CharacterService characterService;
    private final TrashBinService trashBinService;

    /**
     * Constructs the TrashBinController with its required services.
     *
     * @param campaignService service for Campaign retrieval
     * @param campaignSectionService service for Campaign Section retrieval
     * @param gameSystemService service for Game System retrieval
     * @param characterService service for deleted Character retrieval
     * @param trashBinService service for record restoration and purging
     */
    public TrashBinController(CampaignService campaignService,
                              CampaignSectionService campaignSectionService,
                              GameSystemService gameSystemService,
                              CharacterService characterService,
                              TrashBinService trashBinService) {
        this.campaignService = campaignService;
        this.campaignSectionService = campaignSectionService;
        this.gameSystemService = gameSystemService;
        this.characterService = characterService;
        this.trashBinService = trashBinService;
    }

    // -------------------- Trash Bin Records Retrieval -------------------- //

    /**
     * Displays the authenticated user's Trash Bin.
     *
     * <p>
     * Retrieves soft-deleted Game Systems, Campaigns, and Characters
     * belonging to the authenticated user. Character restore and purge
     * actions remain unavailable until Character lifecycle operations exist.
     * </p>
     *
     * @param authentication authenticated user
     * @param model view model
     * @return Trash Bin template
     */
    @GetMapping
    public String showTrashBin(Authentication authentication, Model model) {

        String username = authentication.getName();

        // Retrieve deleted Game Systems.
        List<GameSystem> deletedGameSystems = gameSystemService.getDeletedGameSystems(username);

        // Retrieve deleted Campaigns.
        List<Campaign> deletedCampaigns = campaignService.getDeletedCampaigns(username);

        model.addAttribute("deletedGameSystems", deletedGameSystems);
        model.addAttribute("deletedCampaigns", deletedCampaigns);

        // Retrieve soft-deleted Characters owned by the signed-in user.
        List<Character> deletedCharacters = characterService.getDeletedCharacters(username);
        model.addAttribute("deletedCharacters", deletedCharacters);

        return "users/trashbin";
    }


    // -------------------- Deleted Record Review -------------------- //

    /**
     * Routes owner-authorized deleted-record review requests
     * to the appropriate module profile.
     *
     * <p>
     * Campaigns use their existing read-only profile model.
     * Game Systems use their existing profile controller to
     * prepare terminology, options, statistics, and image data.
     * </p>
     *
     * @param recordType record type being reviewed
     * @param recordId identifier of the deleted record
     * @param authentication authenticated user
     * @param model view model
     * @return appropriate read-only profile or Trash Bin redirect
     */
    @GetMapping("/{recordType}/{recordId}")
    public String reviewDeletedRecord(
            @PathVariable String recordType,
            @PathVariable Long recordId,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        try {

            return switch (recordType) {

                case "campaigns" -> {

                    Campaign campaign = campaignService.getDeletedCampaignById(recordId, username);

                    List<CampaignSection> sections = campaignSectionService.getDeletedCampaignSections(recordId, username);

                    model.addAttribute("campaign", campaign);
                    model.addAttribute("campaignSections", sections);
                    model.addAttribute("canManageCampaign", false);
                    model.addAttribute("trashReview", true);

                    yield "campaigns/profile";
                }

                case "characters" -> {
                    Character character = characterService.getDeletedCharacterById(recordId, username);
                    model.addAttribute("character", character);
                    model.addAttribute("canManageCharacter", false);
                    model.addAttribute("trashReview", true);
                    yield "characters/profile";
                }

                case "systems" -> {

                    gameSystemService.getDeletedGameSystemById(recordId, username);

                    yield "redirect:/systems/" + recordId
                            + "?trashReview=true&returnUrl=/trashbin";
                }

                default -> "redirect:/trashbin";
            };

        } catch (SecurityException | IllegalArgumentException exception) {

            return "redirect:/trashbin";
        }
    }

    // -------------------- Record Restoration -------------------- //

    /**
     * Restores a soft-deleted record through the Trash Bin.
     *
     * <p>
     * Delegates the operation to TrashBinService, which routes
     * the request to the appropriate module Service.
     * </p>
     *
     * @param recordType type of record being restored
     * @param recordId identifier of the deleted record
     * @param authentication authenticated user
     * @param redirectAttributes feedback attributes
     * @return redirect to the Trash Bin
     */
    @PostMapping("/{recordType}/{recordId}/restore")
    public String restoreRecord(
            @PathVariable String recordType,
            @PathVariable Long recordId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            String recordName = trashBinService.restoreRecord(
                    recordType,
                    recordId,
                    username);

            redirectAttributes.addFlashAttribute(
                    "message",
                    "Record \"" + recordName
                    + "\" restored successfully.");

        } catch (SecurityException | IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
        }

        return "redirect:/trashbin";
    }

    // -------------------- Record Purging -------------------- //

    /**
     * Permanently purges a soft-deleted record through
     * the Trash Bin.
     *
     * <p>
     * The appropriate module Service enforces ownership,
     * deletion status, and the required confirmation phrase.
     * </p>
     *
     * @param recordType type of record being purged
     * @param recordId identifier of the deleted record
     * @param confirmationPhrase user-entered confirmation phrase
     * @param authentication authenticated user
     * @param redirectAttributes feedback attributes
     * @return redirect to the Trash Bin
     */
    @PostMapping("/{recordType}/{recordId}/purge")
    public String purgeRecord(
            @PathVariable String recordType,
            @PathVariable Long recordId,
            @RequestParam String confirmationPhrase,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            String recordName = trashBinService.purgeRecord(
                    recordType,
                    recordId,
                    username,
                    confirmationPhrase);

            redirectAttributes.addFlashAttribute(
                    "message",
                    "Record \"" + recordName
                    + "\" permanently deleted.");

        } catch (SecurityException | IllegalArgumentException
                | IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    exception.getMessage());
        }

        return "redirect:/trashbin";
    }

}
