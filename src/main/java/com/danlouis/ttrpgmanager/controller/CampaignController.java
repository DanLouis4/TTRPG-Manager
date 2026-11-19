package com.danlouis.ttrpgmanager.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.danlouis.ttrpgmanager.entity.Campaign;
import com.danlouis.ttrpgmanager.entity.CampaignSection;
import com.danlouis.ttrpgmanager.entity.GameSystem;
import com.danlouis.ttrpgmanager.entity.Image;
import com.danlouis.ttrpgmanager.form.CampaignForm;
import com.danlouis.ttrpgmanager.form.CampaignSectionForm;
import com.danlouis.ttrpgmanager.service.CampaignSectionService;
import com.danlouis.ttrpgmanager.service.CampaignService;
import com.danlouis.ttrpgmanager.service.ImageService;

import jakarta.validation.Valid;

/**
 * Handles web requests for the Campaign Management module.
 *
 * <p>
 * The CampaignController provides access to campaign browsing, profile,
 * creation, editing, and management functions according to the permissions of
 * the current user.</p>
 *
 * @author Daniel Louis
 */
@Controller
@RequestMapping("/campaigns")
public class CampaignController {

    // Redirect URL used when a game system is unavailable.
    private static final String UNAVAILABLE_REDIRECT = "redirect:/campaigns?status=unavailable";
    private static final String UNAUTHORIZED_REDIRECT = "redirect:/campaigns?status=unauthorized";

    private final CampaignService campaignService;
    private final CampaignSectionService campaignSectionService;
    private final ImageService imageService;

    /**
     * Constructs a new CampaignController with the specified services.
     *
     * @param campaignService the service for managing campaigns
     * @param campaignSectionService the service for managing campaign sections
     * @param imageService the service for managing images
     */
    public CampaignController(CampaignService campaignService, CampaignSectionService campaignSectionService, ImageService imageService) {

        this.campaignService = campaignService;
        this.campaignSectionService = campaignSectionService;
        this.imageService = imageService;
    }

    // -------------------- Campaign Browsing and Retrieval -------------------- //
    /**
     * Displays the Campaigns index page.
     *
     * <p>
     * The index page serves as the primary public browse page for available
     * campaigns.</p>
     *
     * @param status optional status message to display on the index page
     * @param model the model to populate with campaign data
     * @return the name of the Campaigns index Thymeleaf template
     */
    @GetMapping
    public String showCampaigns(
            @RequestParam(required = false) String status,
            Model model) {

        List<Campaign> campaigns = campaignService.getPublicCampaigns();

        Map<Long, Image> campaignImages = new HashMap<>();

        for (Campaign campaign : campaigns) {

            imageService.getImageForCampaign(campaign.getCampaignId())
                    .ifPresent(image -> campaignImages.put(campaign.getCampaignId(), image));
        }
        model.addAttribute("campaignImages", campaignImages);

        model.addAttribute("campaigns", campaigns);

        if ("unavailable".equals(status)) {
            model.addAttribute(
                    "message",
                    "Campaign Unavailable.");

        } else if ("unauthorized".equals(status)) {
            model.addAttribute(
                    "message",
                    "You are not authorized to modify this Campaign.");
        }

        return "campaigns/index";
    }

    /**
     * Displays the profile page for a specific Campaign.
     *
     * <p>The profile page displays detailed information about a specific Campaign,
     * including its settings, associated Game System, and other relevant details.</p>
     *
     * @param campaignId the ID of the Campaign to display
     * @param authentication current authenticated user
     * @param model model containing Campaign data
     * @return the Campaign profile template or a redirect if unavailable or unauthorized
     */
    @GetMapping("/{campaignId}")
    public String showCampaign(
            @PathVariable Long campaignId,
            Authentication authentication,
            Model model) {

        String username = authentication != null
                ? authentication.getName()
                : null;

        try {

            Campaign campaign = campaignService.getViewableCampaignById(campaignId, username);

            model.addAttribute("campaign", campaign);
            model.addAttribute("campaignImage", imageService.getImageForCampaign(campaignId).orElse(null));

            // Determine whether the current user can manage Campaign Sections.
            boolean canManageCampaign = campaignService.isOwner(campaign, username);

            model.addAttribute("canManageCampaign", canManageCampaign);

            // Suggest a name for the cloned Campaign.
            final String suffix = " - Copy";
            final int maxLength = 150;

            String sourceName = campaign.getName();

            String baseName = sourceName.substring(
                    0,
                    Math.min(sourceName.length(),
                            maxLength - suffix.length()));

            model.addAttribute(
                    "suggestedCloneName",
                    baseName.trim() + suffix);

            // Retrieve Campaign Sections according to viewer permissions.
            model.addAttribute(
                    "campaignSections",
                    campaignSectionService.getViewableSections(campaignId, username));

            return "campaigns/profile";

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;
        }
    }

    // -------------------- Campaign Creation -------------------- //
    /**
     * Displays the Campaign creation form.
     *
     * @param gameSystemId optional Game System to preselect
     * @param authentication current authenticated user
     * @param model model containing form data and available Game Systems
     * @return the Campaign creation template
     */
    @GetMapping("/create")
    public String showCreateForm(
            @RequestParam(required = false) Long gameSystemId,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        List<GameSystem> availableSystems =
                campaignService.getGameSystemsForCreation(username);

        CampaignForm campaignForm = new CampaignForm();

        // Preselect only a Game System available to this user.
        if (gameSystemId != null && availableSystems.stream()
                .anyMatch(system -> gameSystemId.equals(system.getGameSystemId()))) {
            campaignForm.setGameSystemId(gameSystemId);
        }

        model.addAttribute("campaignForm", campaignForm);
        model.addAttribute("gameSystems", availableSystems);
        model.addAttribute("formMode", "create");

        return "campaigns/form";
    }

    /**
     * Processes the Campaign creation form.
     *
     * Validates submitted fields, verifies business rules, and creates a
     * Campaign when the request is valid.
     *
     * @param campaignForm submitted Campaign form
     * @param bindingResult form validation results
     * @param authentication current authenticated user
     * @param model model used to redisplay the form
     * @return Campaign index redirect or creation form
     */
    @PostMapping("/create")
    public String createCampaign(
            @Valid @ModelAttribute("campaignForm") CampaignForm campaignForm,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        if (!bindingResult.hasErrors()) {

            try {

                Campaign campaign = campaignService.createCampaign(
                        username,
                        campaignForm.getGameSystemId(),
                        campaignForm.getName(),
                        campaignForm.getDescription(),
                        campaignForm.getIsPublic(),
                        campaignForm.getIsActive(),
                        campaignForm.getIsCloneable());

                // The Campaign must exist before its image can be associated.
                if (hasImageData(campaignForm)) {
                    imageService.saveCampaignImage(campaign.getCampaignId(), username,
                            campaignForm.getImageAssetId(),
                            campaignForm.getImagePublicId(), campaignForm.getImageUrl());
                }

                redirectAttributes.addFlashAttribute(
                        "message",
                        "Campaign \"" + campaign.getName()
                        + "\" created successfully.");

                return "redirect:/campaigns";

            } catch (IllegalArgumentException exception) {

                bindingResult.reject(
                        "campaign.creation.error",
                        exception.getMessage());
            }
        }

        // Redisplay form after validation or business-rule errors.
        model.addAttribute("formMode", "create");

        model.addAttribute(
                "gameSystems",
                campaignService.getGameSystemsForCreation(username));

        return "campaigns/form";
    }

    // -------------------- Campaign Editing -------------------- //

    /**
     * Displays the Campaign editing form.
     *
     * <p>
     * Retrieves the requested Campaign after verifying the current
     * user's management permissions and ownership. Populates the form
     * with the Campaign's existing values.
     * </p>
     *
     * @param campaignId ID of the Campaign to edit
     * @param authentication current authenticated user
     * @param model model used to display the form
     * @return Campaign editing form or authorization redirect
     */
    @GetMapping("/{campaignId}/edit")
    public String editCampaign(
            @PathVariable Long campaignId,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        try {

            // Verify Campaign management permissions and ownership.
            Campaign campaign = campaignService.getManageableCampaignById(campaignId, username);

            CampaignForm campaignForm = new CampaignForm();

            campaignForm.setName(campaign.getName());
            campaignForm.setDescription(campaign.getDescription());
            campaignForm.setGameSystemId(campaign.getGameSystem().getGameSystemId());
            campaignForm.setIsPublic(campaign.isPublic());
            campaignForm.setIsActive(campaign.isActive());
            campaignForm.setIsCloneable(campaign.isCloneable());
            imageService.getImageForCampaign(campaignId).ifPresent(image -> {
                campaignForm.setImageAssetId(image.getCloudinaryAssetId());
                campaignForm.setImagePublicId(image.getCloudinaryPublicId());
                campaignForm.setImageUrl(image.getImageUrl());
            });

            model.addAttribute("campaignForm", campaignForm);
            model.addAttribute("campaignId", campaignId);
            model.addAttribute("formMode", "edit");

            model.addAttribute("gameSystems", campaignService.getGameSystemsForCreation(username));

            model.addAttribute("returnUrl", "/campaigns/" + campaignId);

            return "campaigns/form";

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;
        }
    }

    /**
     * Processes the Campaign editing form.
     *
     * <p>
     * Validates submitted fields, verifies ownership and management
     * permissions, and updates the existing Campaign. The associated
     * Game System and Campaign owner remain unchanged.
     * </p>
     *
     * <p>
     * If validation or business-rule errors occur, the editing form
     * is redisplayed with the submitted values and error messages.
     * </p>
     *
     * @param campaignId ID of the Campaign to update
     * @param campaignForm submitted Campaign form
     * @param bindingResult form validation results
     * @param authentication current authenticated user
     * @param model model used to redisplay the form
     * @param redirectAttributes attributes used for success feedback
     * @return Campaign profile redirect or editing form
     */
    @PostMapping("/{campaignId}/edit")
    public String updateCampaign(
            @PathVariable Long campaignId,
            @Valid @ModelAttribute("campaignForm") CampaignForm campaignForm,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            // Verify Campaign management permissions and ownership.
            campaignService.getManageableCampaignById(campaignId, username);

            // Update the Campaign when validation succeeds.
            if (!bindingResult.hasErrors()) {

                try {

                    Campaign updatedCampaign =
                            campaignService.updateCampaign(
                                    campaignId,
                                    username,
                                    campaignForm.getName(),
                                    campaignForm.getDescription(),
                                    campaignForm.getIsPublic(),
                                    campaignForm.getIsActive(),
                                    campaignForm.getIsCloneable());

                    if (campaignForm.isImageRemoved()) {
                        imageService.deleteCampaignImage(campaignId, username);
                    } else if (hasImageData(campaignForm)) {
                        // Do not change an existing asset unless the submitted
                        // Cloudinary ID differs. Recropping is handled by the editor.
                        Image existingImage = imageService.getImageForCampaign(campaignId)
                                .orElse(null);
                        if (existingImage == null
                                || !existingImage.getCloudinaryAssetId()
                                        .equals(campaignForm.getImageAssetId())) {
                            imageService.saveCampaignImage(campaignId, username,
                                    campaignForm.getImageAssetId(),
                                    campaignForm.getImagePublicId(), campaignForm.getImageUrl());
                        }
                    }

                    redirectAttributes.addFlashAttribute(
                            "message",
                            "Campaign \"" + updatedCampaign.getName()
                            + "\" updated successfully.");

                    return "redirect:/campaigns/" + campaignId;

                } catch (IllegalArgumentException exception) {

                    bindingResult.reject(
                            "campaign.update.error",
                            exception.getMessage());
                }
            }

            // Redisplay the form after validation or business-rule errors.
            model.addAttribute("formMode", "edit");
            model.addAttribute("campaignId", campaignId);

            model.addAttribute("gameSystems", campaignService.getGameSystemsForCreation(username));

            model.addAttribute("returnUrl", "/campaigns/" + campaignId);

            return "campaigns/form";

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;
        }
    }

    // -------------------- Campaign Section Creation -------------------- //

    /**
     * Displays the Campaign Section creation form.
     *
     * <p>
     * Verifies that the current user has permission to manage the
     * parent Campaign before displaying the form.
     * </p>
     *
     * @param campaignId ID of the parent Campaign
     * @param authentication current authenticated user
     * @param model model containing Campaign and form data
     * @return Campaign Section creation form or authorization redirect
     */
    @GetMapping("/{campaignId}/sections/create")
    public String showCreateSectionForm(
            @PathVariable Long campaignId,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        try {

            Campaign campaign = campaignService.getManageableCampaignById(campaignId, username);

            model.addAttribute("campaign", campaign);
            model.addAttribute(
                    "campaignSectionForm",
                    new CampaignSectionForm());

            model.addAttribute("formMode", "create");

            return "campaigns/sections/form";

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;
        }
    }

    /**
     * Processes the Campaign Section creation form.
     *
     * <p>
     * Validates submitted fields, verifies Campaign ownership and
     * management permissions, and creates a new Campaign Section.
     * </p>
     *
     * <p>
     * If validation or business-rule errors occur, the form is
     * redisplayed with the submitted values and error messages.
     * </p>
     *
     * @param campaignId ID of the parent Campaign
     * @param campaignSectionForm submitted Campaign Section form
     * @param bindingResult form validation results
     * @param authentication current authenticated user
     * @param model model used to redisplay the form
     * @param redirectAttributes attributes used for success feedback
     * @return Campaign profile redirect or Section creation form
     */
    @PostMapping("/{campaignId}/sections/create")
    public String createSection(
            @PathVariable Long campaignId,
            @Valid @ModelAttribute("campaignSectionForm")
                    CampaignSectionForm campaignSectionForm,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            // Verify Campaign management permissions and ownership.
            Campaign campaign =
                    campaignService.getManageableCampaignById(
                            campaignId, username);

            if (!bindingResult.hasErrors()) {

                try {

                    CampaignSection section =
                            campaignSectionService.createSection(
                                    campaignId,
                                    username,
                                    campaignSectionForm.getSectionTitle(),
                                    campaignSectionForm.getContent(),
                                    campaignSectionForm.getIsPrivate(),
                                    campaignSectionForm.getDisplayOrder());

                    redirectAttributes.addFlashAttribute(
                            "message",
                            "Campaign Section \""
                            + section.getSectionTitle()
                            + "\" created successfully.");

                    return "redirect:/campaigns/" + campaignId
                            + "#section-"
                            + section.getCampaignSectionId()
                            + "-pane";

                } catch (IllegalArgumentException exception) {

                    bindingResult.reject(
                            "campaign.section.creation.error",
                            exception.getMessage());
                }
            }

            // Redisplay form after validation or business-rule errors.
            model.addAttribute("campaign", campaign);
            model.addAttribute("formMode", "create");

            return "campaigns/sections/form";

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;
        }
    }

    // -------------------- Campaign Section Editing -------------------- //

    /**
     * Displays the Campaign Section editing form.
     *
     * <p>
     * Retrieves the requested Section after verifying that the current
     * user has management permissions and owns the parent Campaign.
     * Populates the form with the Section's existing values.
     * </p>
     *
     * @param campaignId ID of the parent Campaign
     * @param sectionId ID of the Campaign Section to edit
     * @param authentication current authenticated user
     * @param model model used to display the editing form
     * @return Campaign Section editing form or authorization redirect
     */
    @GetMapping("/{campaignId}/sections/{sectionId}/edit")
    public String editSection(
            @PathVariable Long campaignId,
            @PathVariable Long sectionId,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();

        try {

            // Verify Campaign ownership and Section association.
            Campaign campaign =
                    campaignService.getManageableCampaignById(
                            campaignId, username);

            CampaignSection section =
                    campaignSectionService.getManageableSection(
                            campaignId, sectionId, username);

            CampaignSectionForm campaignSectionForm =
                    new CampaignSectionForm();

            campaignSectionForm.setSectionTitle(section.getSectionTitle());
            campaignSectionForm.setContent(section.getContent());
            campaignSectionForm.setIsPrivate(section.isPrivate());
            campaignSectionForm.setDisplayOrder(section.getDisplayOrder());

            model.addAttribute("campaign", campaign);
            model.addAttribute("campaignSectionForm", campaignSectionForm);
            model.addAttribute("sectionId", sectionId);
            model.addAttribute("formMode", "edit");

            return "campaigns/sections/form";

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;
        }
    }

    /**
     * Processes the Campaign Section editing form.
     *
     * <p>
     * Validates submitted fields, verifies Campaign ownership and
     * Section association, and updates the existing Campaign Section.
     * The parent Campaign relationship remains unchanged.
     * </p>
     *
     * <p>
     * If validation or business-rule errors occur, the editing form
     * is redisplayed with the submitted values and error messages.
     * </p>
     *
     * @param campaignId ID of the parent Campaign
     * @param sectionId ID of the Campaign Section to update
     * @param campaignSectionForm submitted Campaign Section form
     * @param bindingResult form validation results
     * @param authentication current authenticated user
     * @param model model used to redisplay the form
     * @param redirectAttributes attributes used for success feedback
     * @return Campaign profile redirect or Section editing form
     */
    @PostMapping("/{campaignId}/sections/{sectionId}/edit")
    public String updateSection(
            @PathVariable Long campaignId,
            @PathVariable Long sectionId,
            @Valid @ModelAttribute("campaignSectionForm")
                    CampaignSectionForm campaignSectionForm,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            // Verify permissions before processing validation results.
            Campaign campaign =
                    campaignService.getManageableCampaignById(
                            campaignId, username);

            campaignSectionService.getManageableSection(
                    campaignId, sectionId, username);

            if (!bindingResult.hasErrors()) {

                try {

                    CampaignSection updatedSection =
                            campaignSectionService.updateSection(
                                    campaignId,
                                    sectionId,
                                    username,
                                    campaignSectionForm.getSectionTitle(),
                                    campaignSectionForm.getContent(),
                                    campaignSectionForm.getIsPrivate(),
                                    campaignSectionForm.getDisplayOrder());

                    redirectAttributes.addFlashAttribute(
                            "message",
                            "Campaign Section \""
                            + updatedSection.getSectionTitle()
                            + "\" updated successfully.");

                    return "redirect:/campaigns/" + campaignId
                            + "#section-" + sectionId + "-pane";

                } catch (IllegalArgumentException exception) {

                    bindingResult.reject(
                            "campaign.section.update.error",
                            exception.getMessage());
                }
            }

            // Redisplay the form after validation or business-rule errors.
            model.addAttribute("campaign", campaign);
            model.addAttribute("sectionId", sectionId);
            model.addAttribute("formMode", "edit");

            return "campaigns/sections/form";

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;
        }
    }

    // -------------------- Campaign Section Deletion -------------------- //

    /**
     * Processes a request to permanently delete a Campaign Section.
     *
     * <p>
     * Verifies Campaign management permissions and Section ownership
     * before evaluating the required deletion confirmation phrase.
     * The Section is deleted only when the submitted phrase matches
     * "DELETE THIS SECTION" exactly.
     * </p>
     *
     * <p>
     * If confirmation fails, the user is returned to the Section
     * editing form without modifying the Section.
     * </p>
     *
     * @param campaignId ID of the parent Campaign
     * @param sectionId ID of the Campaign Section to delete
     * @param confirmationPhrase submitted deletion confirmation phrase
     * @param authentication current authenticated user
     * @param redirectAttributes attributes used for feedback messages
     * @return Campaign profile, Section editing form, or authorization redirect
     */
    @PostMapping("/{campaignId}/sections/{sectionId}/delete")
    public String deleteSection(
            @PathVariable Long campaignId,
            @PathVariable Long sectionId,
            @RequestParam String confirmationPhrase,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            // Verify management permissions and Section ownership.
            CampaignSection section =
                    campaignSectionService.getManageableSection(
                            campaignId, sectionId, username);

            // Require exact confirmation before deleting the Section.
            if (!"DELETE THIS SECTION".equals(confirmationPhrase)) {

                redirectAttributes.addFlashAttribute(
                        "deleteError",
                        "Confirmation phrase does not match. "
                        + "The Section was not deleted.");

                return "redirect:/campaigns/" + campaignId
                        + "/sections/" + sectionId + "/edit";
            }

            String sectionTitle = section.getSectionTitle();

            // Permanently delete the confirmed Campaign Section.
            campaignSectionService.deleteSection(
                    campaignId, sectionId, username);

            redirectAttributes.addFlashAttribute(
                    "message",
                    "Campaign Section \"" + sectionTitle
                    + "\" deleted successfully.");

            return "redirect:/campaigns/" + campaignId;

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            return UNAVAILABLE_REDIRECT;
        }
    }

    // -------------------- Campaign Deletion -------------------- //

    /**
     * Processes a request to soft-delete an owned Campaign.
     *
     * <p>
     * The Campaign Service validates management permissions and
     * ownership before marking the Campaign as deleted, private,
     * and inactive. Associated content remains preserved.
     * </p>
     *
     * @param campaignId identifier of the Campaign to delete
     * @param authentication current authenticated user
     * @param redirectAttributes attributes for feedback messages
     * @return Campaign index or authorization redirect
     */
    @PostMapping("/{campaignId}/delete")
    public String deleteCampaign(
            @PathVariable Long campaignId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            String campaignName = campaignService.deleteCampaign(campaignId, username);

            redirectAttributes.addFlashAttribute(
                    "message",
                    "Campaign \"" + campaignName
                    + "\" moved to the Trash Bin.");

            return "redirect:/dashboard";

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "message",
                    exception.getMessage());

            return UNAVAILABLE_REDIRECT;
        }
    }

    // -------------------- Campaign Cloning -------------------- //

    /**
     * Creates an independent clone of an existing Campaign.
     *
     * <p>
     * The cloning Service verifies permissions and duplicates
     * the Campaign and its Sections using the requested name.
     * </p>
     *
     * @param campaignId identifier of the source Campaign
     * @param cloneName requested name for the new Campaign
     * @param authentication authenticated user
     * @param redirectAttributes feedback attributes
     * @return cloned Campaign profile or source Campaign on error
     */
    @PostMapping("/{campaignId}/clone")
    public String cloneCampaign(
            @PathVariable Long campaignId,
            @RequestParam String cloneName,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {

            Campaign clone = campaignService.cloneCampaign(
                    campaignId,
                    username,
                    cloneName);

            redirectAttributes.addFlashAttribute(
                    "message",
                    "Campaign \"" + clone.getName()
                    + "\" cloned successfully.");

            return "redirect:/campaigns/" + clone.getCampaignId();

        } catch (SecurityException exception) {

            return UNAUTHORIZED_REDIRECT;

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "cloneError",
                    exception.getMessage());

            redirectAttributes.addFlashAttribute(
                    "cloneName",
                    cloneName);

            return "redirect:/campaigns/" + campaignId;
        }
    }

    /** Checks whether all image metadata fields are populated. */
    private boolean hasImageData(CampaignForm form) {
        return form.getImageAssetId() != null && !form.getImageAssetId().isBlank()
                && form.getImagePublicId() != null && !form.getImagePublicId().isBlank()
                && form.getImageUrl() != null && !form.getImageUrl().isBlank();
    }
}