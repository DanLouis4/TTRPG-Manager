package com.danlouis.ttrpgmanager.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.danlouis.ttrpgmanager.entity.Campaign;
import com.danlouis.ttrpgmanager.entity.CampaignSection;
import com.danlouis.ttrpgmanager.entity.GameSystem;
import com.danlouis.ttrpgmanager.entity.User;
import com.danlouis.ttrpgmanager.repository.CampaignRepository;
import com.danlouis.ttrpgmanager.repository.CampaignSectionRepository;
import com.danlouis.ttrpgmanager.repository.GameSystemRepository;
import com.danlouis.ttrpgmanager.repository.UserRepository;

/**
 * Provides business logic for Campaign Management.
 *
 * The service manages campaign retrieval, creation, modification, lifecycle
 * management, cloning, ownership validation, and input normalization.
 *
 * @author Daniel Louis
 */
@Service
public class CampaignService {

    private static final String GAME_MASTER_ROLE = "GAME_MASTER";
    private static final String GAME_DESIGNER_ROLE = "GAME_DESIGNER";
    private static final String GAME_ADMIN_ROLE = "ADMINISTRATOR";

    private final CampaignRepository campaignRepository;
    private final GameSystemRepository gameSystemRepository;
    private final UserRepository userRepository;
    private final CampaignSectionRepository campaignSectionRepository;
    private final ImageService imageService;

    private static final Logger logger = LoggerFactory.getLogger(CampaignService.class);

    /**
     * Constructs the CampaignService with its required repositories.
     *
     * @param campaignRepository repository for Campaign records
     * @param gameSystemRepository repository for Game System records
     * @param campaignSectionRepository repository for Campaign Section records
     * @param userRepository repository for application users
     */
    public CampaignService(
            CampaignRepository campaignRepository,
            GameSystemRepository gameSystemRepository,
            CampaignSectionRepository campaignSectionRepository,
            UserRepository userRepository,
            ImageService imageService) {

        this.campaignRepository = campaignRepository;
        this.gameSystemRepository = gameSystemRepository;
        this.campaignSectionRepository = campaignSectionRepository;
        this.userRepository = userRepository;
        this.imageService = imageService;
    }

    // -------------------- Campaign Retrieval -------------------- //
    /**
     * Returns all active, publicly viewable campaigns.
     *
     * @return public campaigns ordered by name
     */
    @Transactional(readOnly = true)
    public List<Campaign> getPublicCampaigns() {

        return campaignRepository.findPublicCampaigns();
    }

    /**
     * Returns all campaigns owned by the specified user.
     *
     * @param username username of the campaign owner
     * @return owned campaigns ordered by most recent update
     */
    @Transactional(readOnly = true)
    public List<Campaign> getOwnedCampaigns(String username) {

        User owner = getUserByUsername(username);

        return campaignRepository.findByOwnerAndIsDeletedFalseOrderByUpdatedAtDesc(owner);
    }

    /**
     * Returns all soft-deleted Campaigns owned by the specified user.
     *
     * <p>
     * Deleted Campaigns are retained for restoration or permanent
     * purging through the owner's Trash Bin. They are excluded
     * from normal Dashboard and public Campaign listings.
     * </p>
     *
     * @param username username of the Campaign owner
     * @return deleted Campaigns ordered by deletion date, newest first
     * @throws SecurityException if authentication is required
     */
    @Transactional(readOnly = true)
    public List<Campaign> getDeletedCampaigns(String username) {

        User owner = getUserByUsername(username);

        return campaignRepository.findByOwnerAndIsDeletedTrueOrderByDeletedAtDesc(owner);
    }

    /**
     * Returns a campaign by its identifier.
     *
     * This method does not authorize access for a viewer. Callers must enforce
     * visibility or ownership rules.
     *
     * @param campaignId identifier of the campaign
     * @return the matching campaign
     * @throws IllegalArgumentException if the campaign does not exist
     */
    @Transactional(readOnly = true)
    public Campaign getCampaignById(Long campaignId) {

        return campaignRepository
                .findByCampaignId(campaignId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign unavailable."));
    }

    /**
     * Returns a Campaign when it is viewable by the specified user.
     *
     * <p>
     * Owners may view their non-deleted Campaigns regardless of
     * visibility or active status. Other users may view only
     * public, non-deleted, unflagged Campaigns associated with
     * public, non-deleted, unflagged Game Systems.
     * </p>
     *
     * <p>
     * Inactive Campaigns remain viewable but are unavailable
     * for normal use. Deleted Campaigns require a separate
     * owner-authorized Trash Bin retrieval method.
     * </p>
     *
     * @param campaignId identifier of the Campaign
     * @param username authenticated username, or null for guests
     * @return the viewable Campaign
     * @throws IllegalArgumentException if the Campaign is unavailable
     */
    @Transactional(readOnly = true)
    public Campaign getViewableCampaignById(Long campaignId, String username) {

        Campaign campaign = getCampaignById(campaignId);

        // Deleted Campaigns cannot use normal profile retrieval.
        if (campaign.isDeleted()) {
            throw new IllegalArgumentException("Campaign unavailable.");
        }

        // Owners retain access to their non-deleted Campaigns.
        if (isOwner(campaign, username)) {
            return campaign;
        }

        GameSystem gameSystem = campaign.getGameSystem();

        // Public visibility requires an available, public Game System.
        if (campaign.isPublic()
                && !campaign.isFlagged()
                && gameSystem != null
                && gameSystem.isPublic()
                && !gameSystem.isDeleted()
                && !gameSystem.isFlagged()) {

            return campaign;
        }

        throw new IllegalArgumentException("Campaign unavailable.");
    }

    /**
     * Returns a campaign only when the specified user may manage it.
     *
     * @param campaignId identifier of the campaign
     * @param username username of the authenticated user
     * @return the manageable campaign
     * @throws SecurityException if authorization fails
     */
    @Transactional(readOnly = true)
    public Campaign getManageableCampaignById(Long campaignId, String username) {

        User user = getUserByUsername(username);

        requireCampaignManagementRole(user);

        Campaign campaign = getCampaignById(campaignId);

        requireOwner(campaign, user);

        return campaign;
    }

    /**
     * Returns a deleted Campaign for owner-only, read-only inspection.
     *
     * <p>
     * This method is used by the Trash Bin workflow. It verifies
     * Campaign Management permissions and ownership before allowing
     * access to a soft-deleted Campaign.
     * </p>
     *
     * <p>
     * Active Campaigns must be accessed through normal Campaign
     * retrieval rather than the Trash Bin.
     * </p>
     *
     * @param campaignId identifier of the deleted Campaign
     * @param username authenticated username of the owner
     * @return the deleted Campaign
     * @throws SecurityException if the user lacks permission or ownership
     * @throws IllegalArgumentException if the Campaign is not deleted
     */
    @Transactional(readOnly = true)
    public Campaign getDeletedCampaignById(Long campaignId, String username) {

        // Verify Campaign Management permissions and ownership.
        Campaign campaign = getManageableCampaignById(campaignId, username);

        // Only deleted Campaigns can be viewed through the Trash Bin.
        if (!campaign.isDeleted()) {
            throw new IllegalArgumentException("Campaign is not in the Trash Bin.");
        }

        return campaign;
    }

    /**
     * Returns the Game Systems available for Campaign creation.
     *
     * Game Masters may use public, unflagged systems. Game Designers and
     * Administrators may additionally use their own private, unflagged systems.
     *
     * @param username username of the authenticated user
     * @return Game Systems available for Campaign creation
     */
    @Transactional(readOnly = true)
    public List<GameSystem> getGameSystemsForCreation(String username) {

        User user = getUserByUsername(username);

        requireCampaignManagementRole(user);

        Map<Long, GameSystem> availableSystems = new LinkedHashMap<>();

        // Public Game Systems available to all eligible creators.
        for (GameSystem system : gameSystemRepository.findByIsPublicTrueOrderByNameAsc()) {

            if (!system.isFlagged() && !system.isDeleted() && system.isActive()) {
                availableSystems.put(system.getGameSystemId(), system);
            }
        }

        // Game Designers and Administrators can also select
        // their own private Game Systems.
        String roleName = user.getRole().getRoleName();

        if (GAME_DESIGNER_ROLE.equals(roleName) || GAME_ADMIN_ROLE.equals(roleName)) {

            for (GameSystem system : gameSystemRepository.findByOwnerOrderByUpdatedAtDesc(user)) {

                if (!system.isFlagged() && !system.isDeleted() && system.isActive()) {
                    availableSystems.put(system.getGameSystemId(), system);
                }
            }
        }

        return new ArrayList<>(availableSystems.values());
    }

    // -------------------- Ownership -------------------- //
    /**
     * Determines whether a user owns the specified campaign.
     *
     * @param campaign campaign to evaluate
     * @param username authenticated username, or null for guests
     * @return true when the user owns the campaign
     */
    @Transactional(readOnly = true)
    public boolean isOwner(Campaign campaign, String username) {

        if (username == null || username.isBlank()) {
            return false;
        }

        return userRepository
                .findByUsername(username)
                .map(user -> campaign.getOwner().getUserId().equals(user.getUserId()))
                .orElse(false);
    }

    /**
     * Creates a Campaign associated with an accessible Game System.
     *
     * Campaigns associated with private Game Systems must remain private.
     *
     * @param username authenticated username
     * @param gameSystemId selected Game System identifier
     * @param name Campaign name
     * @param description Campaign description
     * @param isPublic requested visibility
     * @return the newly created Campaign
     */
    @Transactional
    public Campaign createCampaign(
            String username,
            Long gameSystemId,
            String name,
            String description,
            boolean isPublic,
            boolean isActive,
            boolean isCloneable) {

        User owner = getUserByUsername(username);

        requireCampaignManagementRole(owner);

        GameSystem gameSystem = getAccessibleGameSystem(gameSystemId, owner);

        // A private Game System cannot have a public Campaign.
        if (isPublic && !gameSystem.isPublic()) {
            throw new IllegalArgumentException(
                    "A Campaign associated with a private " + "Game System must also be private.");
        }

        Campaign campaign = new Campaign(
                owner,
                gameSystem,
                normalizeName(name),
                normalizeDescription(description),
                isPublic,
                isActive,
                isCloneable);

        return campaignRepository.save(campaign);
    }

    // -------------------- Campaign Modification -------------------- //
    /**
     * Updates an existing campaign owned by an authorized user.
     *
     * The associated Game System and owner remain unchanged.
     *
     * @param campaignId identifier of the campaign
     * @param username authenticated username
     * @param name updated campaign name
     * @param description updated campaign description
     * @param isPublic updated visibility setting
     * @return the updated campaign
     */
    @Transactional
    public Campaign updateCampaign(
            Long campaignId,
            String username,
            String name,
            String description,
            boolean isPublic,
            boolean isActive,
            boolean isCloneable) {

        Campaign campaign = getManageableCampaignById(campaignId, username);

        campaign.setName(normalizeName(name));
        campaign.setDescription(normalizeDescription(description));

        // A private Game System cannot have a public Campaign.
        if (isPublic && !campaign.getGameSystem().isPublic()) {
            throw new IllegalArgumentException(
                    "A Campaign associated with a private " + "Game System must also be private.");
        }

        campaign.setPublic(isPublic);
        campaign.setActive(isActive);
        campaign.setCloneable(isCloneable);

        return campaignRepository.save(campaign);
    }

    /**
     * Changes the active status of an owned campaign.
     *
     * @param campaignId identifier of the campaign
     * @param username authenticated username
     * @param active desired active status
     * @return the updated campaign
     */
    @Transactional
    public Campaign setCampaignActive(Long campaignId, String username, boolean active) {

        Campaign campaign = getManageableCampaignById(campaignId, username);

        campaign.setActive(active);

        return campaignRepository.save(campaign);
    }

    // -------------------- Campaign Deletion, Restoration and Purging -------------------- //

    /**
     * Soft-deletes a Campaign owned by an authorized user.
     *
     * <p>
     * The Campaign is marked as deleted, private, and inactive.
     * Its deletion timestamp is recorded, and the Campaign remains
     * in the database for restoration or permanent purging.
     * </p>
     *
     * <p>
     * Associated Campaign Sections and Character relationships
     * are preserved. No dependent records are physically deleted.
     * </p>
     *
     * @param campaignId identifier of the Campaign to delete
     * @param username username of the authenticated user
     * @return name of the deleted Campaign
     * @throws SecurityException if the user lacks ownership
     *         or Campaign Management permissions
     * @throws IllegalArgumentException if the Campaign is
     *         already deleted
     */
    @Transactional
    public String deleteCampaign(Long campaignId, String username) {

        // Verify Campaign Management permissions and ownership.
        Campaign campaign = getManageableCampaignById(campaignId, username);

        // Prevent repeated deletion.
        if (campaign.isDeleted()) {
            throw new IllegalArgumentException("Campaign has already been deleted.");
        }

        String campaignName = campaign.getName();

        // Apply the soft-deletion lifecycle.
        campaign.setDeleted(true);
        campaign.setDeletedAt(LocalDateTime.now());
        campaign.setPublic(false);
        campaign.setActive(false);

        // Preserve all associated Campaign content.
        campaignRepository.save(campaign);

        return campaignName;
    }

    /**
     * Restores a soft-deleted Campaign owned by an authorized user.
     *
     * <p>
     * The Campaign is removed from the Trash Bin and returned to
     * the owner's Dashboard. It remains private and inactive until
     * the owner explicitly changes its availability settings.
     * </p>
     *
     * <p>
     * Associated Sections, Character relationships, and the Game
     * System association are preserved.
     * </p>
     *
     * @param campaignId identifier of the deleted Campaign
     * @param username username of the authenticated owner
     * @return name of the restored Campaign
     * @throws SecurityException if the user lacks permission or ownership
     * @throws IllegalArgumentException if the Campaign is not deleted
     */
    @Transactional
    public String restoreCampaign(Long campaignId, String username) {

        // Verify permissions, ownership, and deleted status.
        Campaign campaign = getDeletedCampaignById(campaignId, username);

        String campaignName = campaign.getName();

        // Restore the Campaign without republishing or reactivating it.
        campaign.setDeleted(false);
        campaign.setDeletedAt(null);
        campaign.setPublic(false);
        campaign.setActive(false);

        campaignRepository.save(campaign);

        return campaignName;
    }

    /**
     * Permanently deletes a previously soft-deleted Campaign.
     *
     * <p>
     * Only the Campaign owner may purge it. The operation requires
     * the exact confirmation phrase "PERMANENTLY DELETE".
     * </p>
     *
     * <p>
     * Campaign-owned database records are removed according to
     * their configured foreign-key constraints. Associated
     * Characters and the Game System are preserved.
     * </p>
     *
     * <p>
     * Any associated image is marked for cleanup within the
     * transaction. Cloudinary deletion is attempted only after
     * the database transaction successfully commits. If external
     * cleanup fails, the pending image record remains available
     * for administrative recovery.
     * </p>
     *
     * @param campaignId identifier of the Campaign to purge
     * @param username authenticated Campaign owner's username
     * @param confirmationPhrase permanent deletion confirmation
     * @return name of the purged Campaign
     * @throws SecurityException if the user lacks ownership or permission
     * @throws IllegalArgumentException if confirmation is invalid
     */
    @Transactional
    public String purgeCampaign(Long campaignId, String username, String confirmationPhrase) {

        // Verify owner permissions and deleted status.
        Campaign campaign = getDeletedCampaignById(campaignId, username);

        // Require exact confirmation.
        if (!"PERMANENTLY DELETE".equals(confirmationPhrase)) {
            throw new IllegalArgumentException("Permanent deletion confirmation does not match.");
        }

        String campaignName = campaign.getName();

        // Mark any associated image for external cleanup.
        Optional<Long> pendingImageId = imageService.markCampaignImageForCleanup(campaignId);

        // Permanently delete the Campaign.
        // Database foreign keys handle dependent records.
        campaignRepository.delete(campaign);
        campaignRepository.flush();

        // Cloudinary cleanup must not run before the DB commits.
        if (pendingImageId.isPresent()) {

            Long imageId = pendingImageId.get();

            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

                @Override
                public void afterCommit() {

                    try {
                        imageService.deletePendingCloudinaryImage(imageId);

                    } catch (RuntimeException exception) {

                        logger.error(
                                "Cloudinary cleanup failed after purging Campaign {}. "
                                + "Pending image ID: {}",
                                campaignId,
                                imageId,
                                exception);

                    }
                }
            });
        }

        return campaignName;
    }

    // -------------------- Campaign Cloning -------------------- //

    /**
     * Creates an independent copy of an existing Campaign and its Sections.
     *
     * <p>
     * Only the Campaign owner may clone the Campaign. The source Campaign
     * must be active and not deleted, and its associated Game System must
     * remain available.
     * </p>
     *
     * <p>
     * The clone retains the source Game System and records its original
     * Campaign. Each Section is duplicated as a new database record,
     * preserving its title, content, privacy, and display order.
     * </p>
     *
     * <p>
     * The cloned Campaign begins private and inactive.
     * </p>
     *
     * @param campaignId identifier of the source Campaign
     * @param username username of the authenticated user
     * @param cloneName desired name for the cloned Campaign
     * @return the newly created Campaign
     * @throws IllegalArgumentException if cloning is unavailable
     */
    @Transactional
    public Campaign cloneCampaign(Long campaignId, String username, String cloneName) {

        // Verify Campaign ownership and management permissions.
        Campaign source = getManageableCampaignById(campaignId, username);

        // Owners may clone their Campaign regardless of visibility,
        // active status, or cloneability. Deleted Campaigns are excluded.
        if (source.isDeleted()) {
            throw new IllegalArgumentException("Deleted Campaigns must be restored before cloning.");
        }

        // Verify that the associated Game System still exists.
        GameSystem gameSystem = source.getGameSystem();

        if (gameSystem == null || gameSystem.isDeleted() || !gameSystem.isActive()) {
            throw new IllegalArgumentException("The associated Game System is unavailable.");
        }

        // Create an independent Campaign record.
        Campaign clone = new Campaign(
                source.getOwner(), gameSystem, normalizeName(cloneName), source.getDescription(), false, false, false);

        clone.setClonedFromCampaign(source);

        // Preserve original authorship across cloning generations.
        User originalAddedBy = source.getOriginalAddedBy() != null
                ? source.getOriginalAddedBy()
                : source.getOwner();

        clone.setOriginalAddedBy(originalAddedBy);

        clone.setActive(false);

        // Save the Campaign first to generate its new ID.
        clone = campaignRepository.save(clone);

        // Retrieve the original Campaign Sections.
        List<CampaignSection> sections =
                campaignSectionRepository
                        .findByCampaign_CampaignIdOrderByIsPrivateAscDisplayOrderAscCampaignSectionIdAsc(campaignId);

        List<CampaignSection> clonedSections = new ArrayList<>();

        // Duplicate each Section without copying its primary key.
        for (CampaignSection section : sections) {

            CampaignSection clonedSection = new CampaignSection(
                    clone,
                    section.getSectionTitle(),
                    section.getContent(),
                    section.isPrivate(),
                    section.getDisplayOrder());

            clonedSections.add(clonedSection);
        }

        // Persist all cloned Sections.
        campaignSectionRepository.saveAll(clonedSections);

        return clone;
    }

    // -------------------- User and Permission Checks -------------------- //
    /**
     * Retrieves an application user by username.
     *
     * @param username username to locate
     * @return the matching user
     */
    private User getUserByUsername(String username) {

        if (username == null || username.isBlank()) {
            throw new SecurityException("Authentication is required.");
        }

        return userRepository
                .findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
    }

    /**
     * Verifies that the user may manage Campaign records.
     *
     * @param user user being evaluated
     */
    private void requireCampaignManagementRole(User user) {

        String roleName = user.getRole().getRoleName();

        if (!GAME_MASTER_ROLE.equals(roleName)
                && !GAME_DESIGNER_ROLE.equals(roleName)
                && !GAME_ADMIN_ROLE.equals(roleName)) {

            throw new SecurityException("Campaign management permissions are required.");
        }
    }

    /**
     * Verifies that the user owns the campaign.
     *
     * @param campaign campaign being managed
     * @param user authenticated user
     */
    private void requireOwner(Campaign campaign, User user) {

        if (!campaign.getOwner().getUserId().equals(user.getUserId())) {

            throw new SecurityException("You do not have permission to manage this Campaign.");
        }
    }

    /**
     * Retrieves a Game System available for Campaign creation.
     *
     * Public Game Systems may be used by authorized Campaign creators. Private
     * Game Systems may be used only by their owning Game Designer or
     * Administrator.
     *
     * Flagged Game Systems cannot be used for new Campaigns.
     *
     * @param gameSystemId identifier of the selected Game System
     * @param user authenticated user
     * @return the accessible Game System
     */
    private GameSystem getAccessibleGameSystem(Long gameSystemId, User user) {

        if (gameSystemId == null) {
            throw new IllegalArgumentException("A Game System is required.");
        }

        GameSystem gameSystem = gameSystemRepository
                .findByGameSystemId(gameSystemId)
                .orElseThrow(() -> new IllegalArgumentException("Game System unavailable."));

        if (gameSystem.isFlagged()) {
            throw new IllegalArgumentException("Game System unavailable.");
        }

        // Campaigns may only be created under active, non-deleted systems.
        if (gameSystem.isDeleted() || !gameSystem.isActive()) {
            throw new IllegalArgumentException(
                    "The selected Game System is inactive or unavailable.");
        }

        boolean isOwner = gameSystem.getOwner().getUserId().equals(user.getUserId());

        String roleName = user.getRole().getRoleName();

        boolean canUseOwnedPrivateSystem =
                isOwner && (GAME_DESIGNER_ROLE.equals(roleName) || GAME_ADMIN_ROLE.equals(roleName));

        if (!gameSystem.isPublic() && !canUseOwnedPrivateSystem) {

            throw new IllegalArgumentException("Game System unavailable.");
        }

        return gameSystem;
    }

    // -------------------- Input Normalization -------------------- //
    /**
     * Normalizes and validates a campaign name.
     *
     * @param value campaign name
     * @return normalized campaign name
     */
    private String normalizeName(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Campaign name is required.");
        }

        String normalized = value.trim();

        if (normalized.length() > 150) {
            throw new IllegalArgumentException("Campaign name cannot exceed 150 characters.");
        }

        return normalized;
    }

    /**
     * Normalizes an optional campaign description.
     *
     * @param value campaign description
     * @return normalized description or null
     */
    private String normalizeDescription(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
