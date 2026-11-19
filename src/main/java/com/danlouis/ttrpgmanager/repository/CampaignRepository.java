package com.danlouis.ttrpgmanager.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.danlouis.ttrpgmanager.entity.Campaign;
import com.danlouis.ttrpgmanager.entity.User;

/**
 * Provides persistence operations for Campaign entities.
 *
 * The repository supports standard CRUD operations along with queries used to
 * retrieve campaigns by ownership, visibility, and status.
 *
 * @author Daniel Louis
 */
public interface CampaignRepository
        extends JpaRepository<Campaign, Long> {

    /**
     * Returns all campaigns owned by the specified user.
     *
     * @param owner the owning user
     * @return campaigns owned by the user, newest updates first
     */
    @EntityGraph(attributePaths = {"owner", "gameSystem"})
    List<Campaign> findByOwnerOrderByUpdatedAtDesc(User owner);

    /**
     * Returns all publicly viewable and active campaigns.
     *
     * @return active public campaigns ordered by name
     */
    @EntityGraph(attributePaths = {"owner", "gameSystem"})
    List<Campaign> findByIsPublicTrueAndIsActiveTrueOrderByNameAsc();

    /**
     * Returns all non-deleted Campaigns owned by the specified user,
     * ordered by their most recent update.
     *
     * @param owner the Campaign owner
     * @return non-deleted Campaigns belonging to the owner
     */
    List<Campaign> findByOwnerAndIsDeletedFalseOrderByUpdatedAtDesc(User owner);

    /**
     * Returns soft-deleted Campaigns owned by the specified user,
     * ordered by their most recent deletion.
     *
     * <p>
     * Used to populate the owner's Trash Bin. Deleted Campaigns
     * are excluded from normal Dashboard and public listings.
     * </p>
     *
     * @param owner the Campaign owner
     * @return deleted Campaigns belonging to the owner
     */
    List<Campaign> findByOwnerAndIsDeletedTrueOrderByDeletedAtDesc(User owner);

    /**
     * Returns all campaigns flagged for administrative review.
     *
     * @return flagged campaigns ordered by latest update
     */
    @EntityGraph(attributePaths = {"owner", "gameSystem"})
    List<Campaign> findByIsFlaggedTrueOrderByUpdatedAtDesc();

    /**
     * Returns a campaign with its associated game system, owner, and source
     * campaign.
     *
     * @param campaignId identifier of the campaign
     * @return the matching campaign, if one exists
     */
    @EntityGraph(attributePaths = {
        "owner",
        "gameSystem",
        "gameSystem.owner",
        "clonedFromCampaign"
    })
    Optional<Campaign> findByCampaignId(Long campaignId);

    /**
     * Returns publicly available Campaigns.
     *
     * <p>
     * Campaigns must be public, active, unflagged, and not deleted.
     * Their associated Game Systems must also be public, active,
     * unflagged, and not deleted.
     * </p>
     *
     * @return publicly available Campaigns ordered by name
     */
    @Query("""
        SELECT c FROM Campaign c
        WHERE c.isPublic = true
        AND c.isActive = true
        AND c.isFlagged = false
        AND c.isDeleted = false
        AND c.gameSystem.isPublic = true
        AND c.gameSystem.isActive = true
        AND c.gameSystem.isFlagged = false
        AND c.gameSystem.isDeleted = false
        ORDER BY c.name ASC
    """)
    @EntityGraph(attributePaths = {"owner", "gameSystem"})
    List<Campaign> findPublicCampaigns();

    /**
     * Returns all Campaigns associated with the specified Game System.
     *
     * <p>
     * Used during Game System deletion to restrict the visibility
     * of dependent Campaigns without deleting their records.
     * </p>
     *
     * @param gameSystemId identifier of the associated Game System
     * @return Campaigns referencing the Game System
     */
    List<Campaign> findByGameSystem_GameSystemId(Long gameSystemId);

}
