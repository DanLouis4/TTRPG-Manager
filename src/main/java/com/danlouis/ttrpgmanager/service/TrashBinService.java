
package com.danlouis.ttrpgmanager.service;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Coordinates record lifecycle operations performed through
 * the application's Trash Bin.
 *
 * <p>
 * Routes restoration and permanent deletion requests to the
 * appropriate module Service. Each module remains responsible
 * for ownership validation, deletion status, dependent records,
 * and other business rules.
 * </p>
 *
 * <p>
 * Currently supports Campaign records. Game System and
 * Character support will be added as their respective
 * lifecycle operations are implemented.
 * </p>
 *
 * @author Daniel Louis
 */
@Service
public class TrashBinService {

    private final CharacterService characterService;
    private final CampaignService campaignService;
    private final GameSystemService gameSystemService;
    private final ImageService imageService;

    private static final Logger logger = LoggerFactory.getLogger(TrashBinService.class);

    /**
     * Constructs the TrashBinService.
     *
     * @param characterService service for Character lifecycle operations
     * @param campaignService service for Campaign lifecycle operations
     * @param gameSystemService service for Game System lifecycle operations
     * @param imageService service for Image lifecycle operations
     */
    public TrashBinService(CampaignService campaignService, GameSystemService gameSystemService,
            CharacterService characterService, ImageService imageService) {
        this.characterService = characterService;

        this.campaignService = campaignService;
        this.gameSystemService = gameSystemService;
        this.imageService = imageService;
    }

    // -------------------- Record Restoration -------------------- //

    /**
     * Restores a soft-deleted record.
     *
     * <p>
     * Delegates the operation to the appropriate module Service,
     * which verifies ownership and deleted status.
     * </p>
     *
     * @param recordType type of record being restored
     * @param recordId identifier of the record
     * @param username authenticated user's username
     * @return name of the restored record
     * @throws IllegalArgumentException if the record type is unsupported
     *         or the record cannot be restored
     * @throws SecurityException if authorization fails
     */
    public String restoreRecord(
            String recordType,
            Long recordId,
            String username) {

        return switch (recordType) {

            case "campaigns" -> campaignService.restoreCampaign(recordId, username);
            case "characters" -> characterService.restoreCharacter(recordId, username);
            case "systems" -> gameSystemService.restoreGameSystem(recordId, username);

            default ->
                throw new IllegalArgumentException(
                        "Unsupported record type: " + recordType);
        };
    }

    // -------------------- Record Purging -------------------- //

    /**
     * Permanently purges a deleted record through its module Service.
     *
     * <p>
     * For Game Systems, image cleanup is prepared within the
     * database transaction and performed after commit.
     * </p>
     *
     * @param recordType type of record to purge
     * @param recordId identifier of the deleted record
     * @param username authenticated username
     * @param confirmationPhrase required confirmation
     * @return name of the purged record
     */
    @Transactional
    public String purgeRecord(
            String recordType,
            Long recordId,
            String username,
            String confirmationPhrase) {

        return switch (recordType) {

            case "campaigns" ->
                campaignService.purgeCampaign(
                        recordId, username, confirmationPhrase);

            case "characters" ->
                characterService.purgeCharacter(
                        recordId, username, confirmationPhrase);

            case "systems" -> {

                // Validate before scheduling image cleanup.
                gameSystemService.getDeletedGameSystemById(
                        recordId, username);

                if (!"PERMANENTLY DELETE".equals(confirmationPhrase)) {
                    throw new IllegalArgumentException(
                            "Permanent deletion confirmation does not match.");
                }

                // Prepare image cleanup in the same transaction.
                Optional<Long> pendingImageId =
                        imageService.markGameSystemImageForCleanup(recordId);

                // Purge the Game System and its definitions.
                String systemName = gameSystemService.purgeGameSystem(
                        recordId, username, confirmationPhrase);

                // Delete the external asset only after successful commit.
                if (pendingImageId.isPresent()) {

                    Long imageId = pendingImageId.get();

                    TransactionSynchronizationManager.registerSynchronization(
                            new TransactionSynchronization() {

                                @Override
                                public void afterCommit() {

                                    try {
                                        imageService.deletePendingCloudinaryImage(
                                                imageId);

                                    } catch (RuntimeException exception) {

                                        logger.error(
                                                "Cloudinary cleanup failed after "
                                                + "purging Game System {}. "
                                                + "Pending image ID: {}",
                                                recordId,
                                                imageId,
                                                exception);
                                    }
                                }
                            });
                }

                yield systemName;
            }

            default ->
                throw new IllegalArgumentException(
                        "Unsupported record type: " + recordType);
        };
    }

}
