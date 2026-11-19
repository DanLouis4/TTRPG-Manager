
package com.danlouis.ttrpgmanager.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danlouis.ttrpgmanager.entity.Campaign;
import com.danlouis.ttrpgmanager.entity.CampaignSection;
import com.danlouis.ttrpgmanager.repository.CampaignSectionRepository;

/**
 * Provides business logic for Campaign Section Management.
 *
 * <p>
 * The service manages section retrieval, creation, modification,
 * deletion, privacy enforcement, and input validation.
 * </p>
 *
 * <p>
 * Campaign Sections belong to a specific Campaign and may be
 * modified only by the Campaign's authorized owner.
 * </p>
 *
 * @author Daniel Louis
 */
@Service
public class CampaignSectionService {

    private final CampaignSectionRepository campaignSectionRepository;
    private final CampaignService campaignService;

    /**
     * Constructs the CampaignSectionService with its required dependencies.
     *
     * @param campaignSectionRepository repository for Campaign Sections
     * @param campaignService service for Campaign access and authorization
     */
    public CampaignSectionService(
            CampaignSectionRepository campaignSectionRepository,
            CampaignService campaignService) {

        this.campaignSectionRepository = campaignSectionRepository;
        this.campaignService = campaignService;
    }

    // -------------------- Section Retrieval -------------------- //

    /**
     * Returns the sections visible to the specified user.
     *
     * <p>
     * Campaign owners may view both public and private sections.
     * Other authorized viewers may access only non-private sections.
     * Results are ordered by display order and section ID.
     * </p>
     *
     * @param campaignId identifier of the parent Campaign
     * @param username authenticated username, or null for guests
     * @return ordered list of viewable Campaign Sections
     */
    @Transactional(readOnly = true)
    public List<CampaignSection> getViewableSections(Long campaignId, String username) {

        Campaign campaign = campaignService.getViewableCampaignById(campaignId, username);

        List<CampaignSection> sections =
                campaignSectionRepository
                        .findByCampaign_CampaignIdOrderByIsPrivateAscDisplayOrderAscCampaignSectionIdAsc(campaignId);

        if (campaignService.isOwner(campaign, username)) {
            return sections;
        }

        return sections.stream()
                .filter(section -> !section.isPrivate())
                .toList();
    }

    /**
     * Returns all Sections belonging to a deleted Campaign for
     * owner-only, read-only inspection.
     *
     * <p>
     * This method is used by the Trash Bin workflow. It verifies
     * ownership and deletion status before retrieving the Sections,
     * including those marked private.
     * </p>
     *
     * @param campaignId identifier of the deleted Campaign
     * @param username authenticated username of the Campaign owner
     * @return all Campaign Sections in their configured display order
     * @throws SecurityException if ownership or permission checks fail
     * @throws IllegalArgumentException if the Campaign is not deleted
     */
    @Transactional(readOnly = true)
    public List<CampaignSection> getDeletedCampaignSections(
            Long campaignId,
            String username) {

        // Verify ownership and deleted status.
        campaignService.getDeletedCampaignById(
                campaignId, username);

        // Retrieve all Sections, including private Sections.
        return campaignSectionRepository
                .findByCampaign_CampaignIdOrderByIsPrivateAscDisplayOrderAscCampaignSectionIdAsc(
                        campaignId);
    }

    /**
     * Returns a specific section when the current user may view it.
     *
     * @param campaignId identifier of the parent Campaign
     * @param sectionId identifier of the Campaign Section
     * @param username authenticated username, or null for guests
     * @return the viewable Campaign Section
     * @throws IllegalArgumentException if the section is unavailable
     */
    @Transactional(readOnly = true)
    public CampaignSection getViewableSection(
            Long campaignId,
            Long sectionId,
            String username) {

        Campaign campaign = campaignService.getViewableCampaignById(campaignId, username);

        CampaignSection section = getSectionById(campaignId, sectionId);

        if (section.isPrivate()
                && !campaignService.isOwner(campaign, username)) {

            throw new IllegalArgumentException(
                    "Campaign Section unavailable.");
        }

        return section;
    }

    /**
     * Returns a Campaign Section after verifying management permissions
     * and ownership of its parent Campaign.
     *
     * @param campaignId identifier of the parent Campaign
     * @param sectionId identifier of the Campaign Section
     * @param username authenticated username
     * @return the manageable Campaign Section
     * @throws SecurityException if authorization fails
     */
    @Transactional(readOnly = true)
    public CampaignSection getManageableSection(
            Long campaignId,
            Long sectionId,
            String username) {

        campaignService.getManageableCampaignById(campaignId, username);

        return getSectionById(campaignId, sectionId);
    }

    // -------------------- Section Creation -------------------- //

    /**
     * Creates a new section belonging to an authorized Campaign.
     *
     * @param campaignId identifier of the parent Campaign
     * @param username authenticated username
     * @param title section title
     * @param content section content
     * @param isPrivate whether the section is private
     * @param displayOrder section display position
     * @return the newly created Campaign Section
     */
    @Transactional
    public CampaignSection createSection(
            Long campaignId,
            String username,
            String title,
            String content,
            boolean isPrivate,
            int displayOrder) {

        Campaign campaign = campaignService.getManageableCampaignById(campaignId, username);

        CampaignSection section = new CampaignSection(
                campaign,
                normalizeTitle(title),
                normalizeContent(content),
                isPrivate,
                validateDisplayOrder(displayOrder));

        return campaignSectionRepository.save(section);
    }

    // -------------------- Section Modification -------------------- //

    /**
     * Updates an existing Campaign Section.
     *
     * <p>
     * Only the Campaign owner may modify the section.
     * The parent Campaign relationship remains unchanged.
     * </p>
     *
     * @param campaignId identifier of the parent Campaign
     * @param sectionId identifier of the Campaign Section
     * @param username authenticated username
     * @param title updated section title
     * @param content updated section content
     * @param isPrivate updated privacy setting
     * @param displayOrder updated display position
     * @return the updated Campaign Section
     */
    @Transactional
    public CampaignSection updateSection(
            Long campaignId,
            Long sectionId,
            String username,
            String title,
            String content,
            boolean isPrivate,
            int displayOrder) {

        CampaignSection section = getManageableSection(campaignId, sectionId, username);

        section.setSectionTitle(normalizeTitle(title));
        section.setContent(normalizeContent(content));
        section.setPrivate(isPrivate);
        section.setDisplayOrder(
                validateDisplayOrder(displayOrder));

        return campaignSectionRepository.save(section);
    }

    // -------------------- Section Deletion -------------------- //

    /**
     * Deletes a Campaign Section belonging to an authorized Campaign.
     *
     * <p>
     * Deleting a section does not delete its parent Campaign or
     * any other Campaign Sections.
     * </p>
     *
     * @param campaignId identifier of the parent Campaign
     * @param sectionId identifier of the Campaign Section
     * @param username authenticated username
     */
    @Transactional
    public void deleteSection(
            Long campaignId,
            Long sectionId,
            String username) {

        CampaignSection section = getManageableSection(campaignId, sectionId, username);

        campaignSectionRepository.delete(section);
    }

    // -------------------- Section Lookup -------------------- //

    /**
     * Retrieves a section belonging to the specified Campaign.
     *
     * <p>
     * This method does not independently authorize access.
     * Callers must verify Campaign visibility or ownership first.
     * </p>
     *
     * @param campaignId identifier of the parent Campaign
     * @param sectionId identifier of the Campaign Section
     * @return the matching Campaign Section
     * @throws IllegalArgumentException if no matching section exists
     */
    private CampaignSection getSectionById(
            Long campaignId,
            Long sectionId) {

        return campaignSectionRepository
                .findByCampaignSectionIdAndCampaign_CampaignId(sectionId, campaignId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Campaign Section unavailable."));
    }

    // -------------------- Input Normalization -------------------- //

    /**
     * Normalizes and validates the section title.
     *
     * @param value submitted section title
     * @return normalized section title
     */
    private String normalizeTitle(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Campaign Section title is required.");
        }

        String normalized = value.trim();

        if (normalized.length() > 150) {
            throw new IllegalArgumentException(
                    "Campaign Section title cannot exceed 150 characters.");
        }

        return normalized;
    }

    /**
     * Normalizes optional section content.
     *
     * @param value submitted section content
     * @return normalized content or null
     */
    private String normalizeContent(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    /**
     * Validates the section's display order.
     *
     * @param value requested display order
     * @return validated display order
     */
    private int validateDisplayOrder(int value) {

        if (value < 0) {
            throw new IllegalArgumentException(
                    "Campaign Section display order cannot be negative.");
        }

        return value;
    }
}
