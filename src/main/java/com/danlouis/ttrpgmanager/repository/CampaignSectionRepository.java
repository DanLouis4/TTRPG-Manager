
package com.danlouis.ttrpgmanager.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.danlouis.ttrpgmanager.entity.CampaignSection;

/**
 * Provides persistence operations for CampaignSection entities.
 *
 * <p>
 * The repository supports standard CRUD operations along with queries
 * used to retrieve Campaign Sections belonging to a specific Campaign.
 * Sections are ordered according to their configured display order.
 * </p>
 *
 * @author Daniel Louis
 */
public interface CampaignSectionRepository
        extends JpaRepository<CampaignSection, Long> {

    /**
     * Returns all sections belonging to the specified Campaign.
     *
     * <p>
     * Public sections are listed before private sections.
     * Within each privacy group, sections are ordered by their
     * configured display order and then by their unique identifier.
     * </p>
     *
     * @param campaignId identifier of the parent Campaign
     * @return ordered list of Campaign Sections
     */
    List<CampaignSection>
            findByCampaign_CampaignIdOrderByIsPrivateAscDisplayOrderAscCampaignSectionIdAsc(
                    Long campaignId);

    /**
     * Returns a Campaign Section by its identifier when it belongs
     * to the specified Campaign.
     *
     * @param campaignSectionId identifier of the Campaign Section
     * @param campaignId identifier of the parent Campaign
     * @return matching Campaign Section, if one exists
     */
    Optional<CampaignSection>
            findByCampaignSectionIdAndCampaign_CampaignId(
                    Long campaignSectionId,
                    Long campaignId);
}
