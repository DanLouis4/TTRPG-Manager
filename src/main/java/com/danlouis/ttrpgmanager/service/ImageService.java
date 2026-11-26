package com.danlouis.ttrpgmanager.service;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.danlouis.ttrpgmanager.entity.Campaign;
import com.danlouis.ttrpgmanager.entity.Character;
import com.danlouis.ttrpgmanager.repository.CharacterRepository;
import com.danlouis.ttrpgmanager.entity.GameSystem;
import com.danlouis.ttrpgmanager.entity.Image;
import com.danlouis.ttrpgmanager.entity.User;
import com.danlouis.ttrpgmanager.repository.CampaignRepository;
import com.danlouis.ttrpgmanager.repository.ImageRepository;
import com.danlouis.ttrpgmanager.repository.UserRepository;

/**
 * Provides business logic for image management.
 *
 * <p>
 * The service manages image retrieval, persistence, replacement, ownership
 * validation, and Cloudinary asset metadata associated with RPGM Workbench
 * content records.</p>
 *
 * <p>
 * The Image Service is designed to provide reusable image management
 * functionality for Game Systems, Campaigns, and Characters. Module-specific
 * methods may be added as those application modules are implemented.</p>
 *
 * @author Daniel Louis
 */
@Service
public class ImageService {

    private final ImageRepository imageRepository;
    private final CampaignRepository campaignRepository;
    private final CharacterService characterService;
    private final CharacterRepository characterRepository;
    private final UserRepository userRepository;
    private final GameSystemService gameSystemService;
    private final Cloudinary cloudinary;

    /**
     * Constructs the ImageService with its required dependencies.
     *
     * @param imageRepository repository used to manage image records
     * @param userRepository repository used to retrieve application users
     * @param gameSystemService service used to retrieve and validate Game
     * Systems
     * @param cloudinary Cloudinary client used for image asset management
     */
    public ImageService(
            ImageRepository imageRepository,
            CampaignRepository campaignRepository,
            CharacterService characterService, CharacterRepository characterRepository,
            UserRepository userRepository,
            GameSystemService gameSystemService,
            Cloudinary cloudinary) {

        this.imageRepository = imageRepository;
        this.campaignRepository = campaignRepository;
        this.characterService = characterService;
        this.characterRepository = characterRepository;
        this.userRepository = userRepository;
        this.gameSystemService = gameSystemService;
        this.cloudinary = cloudinary;
    }

    // -------------------- Image Retrieval -------------------- //
    /**
     * Returns the image associated with the specified Game System.
     *
     * <p>
     * An empty Optional is returned when the Game System does not have an image
     * assigned.</p>
     *
     * @param gameSystemId identifier of the Game System
     * @return image associated with the Game System, if one exists
     */
    @Transactional(readOnly = true)
    public Optional<Image> getGameSystemImage(Long gameSystemId) {

        GameSystem gameSystem = gameSystemService.getGameSystemById(gameSystemId);

        return imageRepository.findByGameSystem(gameSystem);
    }

    /**
     * Returns the image associated with the specified Campaign.
     *
     * <p>
     * An empty Optional is returned when the Campaign does not have an image
     * assigned.</p>
     *
     * @param campaignId identifier of the Campaign
     * @return image associated with the Campaign, if one exists
     */
    @Transactional(readOnly = true)
    public Optional<Image> getImageForCampaign(Long campaignId) {

        Campaign campaign = new Campaign();
        campaign.setCampaignId(campaignId);

        return imageRepository.findByCampaignId(campaignId);
    }

    // -------------------- Creation and Modification -------------------- //
    /**
     * Creates an independent copy of a Game System image for a cloned Game
     * System.
     *
     * <p>
     * The source image is copied using its saved custom crop so that the cloned
     * Game System retains the same visible composition. The cloned image
     * receives its own Cloudinary asset and database record.</p>
     *
     * @param sourceGameSystemId identifier of the source Game System
     * @param clonedGameSystemId identifier of the cloned Game System
     * @param username username of the authenticated cloning user
     * @return the cloned image record, or null when the source has no image
     * @throws SecurityException if the cloned Game System does not belong to
     * the authenticated user
     * @throws IllegalStateException if Cloudinary cannot clone the image
     */
    @Transactional
    public Image cloneGameSystemImage(
            Long sourceGameSystemId,
            Long clonedGameSystemId,
            String username) {

        GameSystem sourceGameSystem = gameSystemService.getGameSystemById(sourceGameSystemId);

        Image sourceImage
                = imageRepository
                        .findByGameSystem(sourceGameSystem)
                        .orElse(null);

        // The source Game System does not have an image to clone.
        if (sourceImage == null) {
            return null;
        }


        /*
        * Deliver the exact custom crop selected for the source image.
        * This becomes the physical image used for the cloned asset.
         */
        String croppedSourceUrl
                = sourceImage
                        .getImageUrl()
                        .replace(
                                "/upload/",
                                "/upload/c_crop,g_custom/");

        try {

            Map<?, ?> uploadResult
                    = cloudinary
                            .uploader()
                            .upload(
                                    croppedSourceUrl,
                                    ObjectUtils.asMap(
                                            "resource_type",
                                            "image",
                                            "type",
                                            "upload",
                                            "overwrite",
                                            false));

            String assetId
                    = uploadResult
                            .get("asset_id")
                            .toString();

            String publicId
                    = uploadResult
                            .get("public_id")
                            .toString();

            String imageUrl
                    = uploadResult
                            .get("secure_url")
                            .toString();

            int width
                    = ((Number) uploadResult
                            .get("width"))
                            .intValue();

            int height
                    = ((Number) uploadResult
                            .get("height"))
                            .intValue();


            /*
                * The cloned asset is already the selected crop. Mark its entire
                * area as the new custom crop so c_crop,g_custom continues to work
                * consistently in the form, cards, and profile banner.
             */
            cloudinary
                    .uploader()
                    .explicit(
                            publicId,
                            ObjectUtils.asMap(
                                    "type",
                                    "upload",
                                    "custom_coordinates",
                                    "0,0,"
                                    + width
                                    + ","
                                    + height));

            return saveGameSystemImage(
                    clonedGameSystemId,
                    username,
                    assetId,
                    publicId,
                    imageUrl);

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to clone the Game System image.",
                    exception);
        }
    }

    /**
     * Creates or replaces the image associated with a Game System.
     *
     * <p>
     * The Game System must belong to the authenticated user. If an image record
     * already exists for the Game System, its Cloudinary metadata is replaced
     * with the newly uploaded asset information.</p>
     *
     * @param gameSystemId identifier of the Game System
     * @param username username of the authenticated user
     * @param cloudinaryAssetId immutable Cloudinary asset identifier
     * @param cloudinaryPublicId Cloudinary public identifier
     * @param imageUrl secure Cloudinary delivery URL
     * @return persisted image record
     * @throws IllegalArgumentException if required image data is missing
     * @throws SecurityException if the user does not own the Game System
     */
    @Transactional
    public Image saveGameSystemImage(
            Long gameSystemId,
            String username,
            String cloudinaryAssetId,
            String cloudinaryPublicId,
            String imageUrl) {

        GameSystem gameSystem = gameSystemService.getManageableGameSystemById(gameSystemId, username);

        User uploadedBy = getUserByUsername(username);

        String normalizedAssetId
                = normalizeRequiredValue(
                        cloudinaryAssetId,
                        "Cloudinary asset ID");

        String normalizedPublicId
                = normalizeRequiredValue(
                        cloudinaryPublicId,
                        "Cloudinary public ID");

        String normalizedImageUrl
                = normalizeRequiredValue(
                        imageUrl,
                        "Image URL");

        Image image = imageRepository
                .findByGameSystem(gameSystem)
                .orElseGet(() -> new Image(
                        gameSystem,
                        null,
                        null,
                        normalizedAssetId,
                        normalizedPublicId,
                        normalizedImageUrl,
                        uploadedBy));

        image.setGameSystem(gameSystem);
        image.setCampaignId(null);
        image.setCharacterId(null);
        image.setCloudinaryAssetId(normalizedAssetId);
        image.setCloudinaryPublicId(normalizedPublicId);
        image.setImageUrl(normalizedImageUrl);
        image.setUploadedBy(uploadedBy);

        return imageRepository.save(image);
    }

    /**
     * Updates the custom crop of an existing Game System image in Cloudinary.
     *
     * <p>The underlying image asset and its database record are preserved.
     * Only the custom crop coordinates used by {@code c_crop,g_custom}
     * are changed. The CDN is asked to invalidate cached derived images.</p>
     *
     * @param gameSystemId identifier of the Game System
     * @param username authenticated username
     * @param x left edge of the crop in original-image pixels
     * @param y top edge of the crop in original-image pixels
     * @param width crop width in original-image pixels
     * @param height crop height in original-image pixels
     * @throws IllegalArgumentException if the crop is invalid or no image exists
     * @throws SecurityException if the user cannot manage the Game System
     * @throws IllegalStateException if Cloudinary rejects the update
     */
    public void updateGameSystemImageCrop(
            Long gameSystemId,
            String username,
            int x,
            int y,
            int width,
            int height) {

        GameSystem gameSystem = gameSystemService
                .getManageableGameSystemById(gameSystemId, username);

        if (gameSystem.isDeleted()) {
            throw new IllegalArgumentException(
                    "Cannot edit an image belonging to a deleted Game System.");
        }

        Image image = imageRepository.findByGameSystem(gameSystem)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Game System image unavailable."));

        // A 5:2 crop is required for the shared desktop hero.
        // Allow minor deviations caused by integer pixel rounding.
        if (x < 0 || y < 0 || width <= 0 || height <= 0
                || (long) x + width > Integer.MAX_VALUE
                || (long) y + height > Integer.MAX_VALUE
                || Math.abs((double) width / height - 2.5) > 0.03) {
            throw new IllegalArgumentException(
                    "Invalid hero image crop coordinates.");
        }

        String coordinates = x + "," + y + "," + width + "," + height;

        try {
            // Check the actual dimensions of the original Cloudinary asset.
            // The browser's dimensions are not trusted for server-side validation.
            Map<?, ?> asset = cloudinary.api().resource(
                    image.getCloudinaryPublicId(),
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "type", "upload"));

            Object assetWidthValue = asset.get("width");
            Object assetHeightValue = asset.get("height");

            if (!(assetWidthValue instanceof Number)
                    || !(assetHeightValue instanceof Number)) {
                throw new IllegalStateException(
                        "Cloudinary did not return the original image dimensions.");
            }

            long assetWidth = ((Number) assetWidthValue).longValue();
            long assetHeight = ((Number) assetHeightValue).longValue();

            if (assetWidth <= 0 || assetHeight <= 0
                    || (long) x + width > assetWidth
                    || (long) y + height > assetHeight) {
                throw new IllegalArgumentException(
                        "Crop rectangle must remain inside the original image.");
            }

            cloudinary.uploader().explicit(
                    image.getCloudinaryPublicId(),
                    ObjectUtils.asMap(
                            "type", "upload",
                            "resource_type", "image",
                            "custom_coordinates", coordinates,
                                "invalidate", true));
        } catch (Exception exception) {
                throw new IllegalStateException(
                        "Unable to update Game System image crop.",
                        exception);
        }
    }

    /** Validates Campaign image management without introducing a service cycle. */
    private Campaign getManageableImageCampaign(Long campaignId, String username) {
        User user = getUserByUsername(username);
        String role = user.getRole().getRoleName();
        if (!"GAME_MASTER".equals(role) && !"GAME_DESIGNER".equals(role)
                && !"ADMINISTRATOR".equals(role)) {
            throw new SecurityException("Campaign management permissions are required.");
        }
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign unavailable."));
        if (!campaign.getOwner().getUserId().equals(user.getUserId())) {
            throw new SecurityException("You cannot manage this Campaign image.");
        }
        return campaign;
    }


    // -------------------- Character Portrait Management -------------------- //

    /** Retrieves the Cloudinary metadata for a Character portrait. */
    @Transactional(readOnly = true)
    public Optional<Image> getImageForCharacter(Long characterId) {
        return imageRepository.findByCharacterId(characterId);
    }

    /** Saves an uploaded portrait after verifying Character ownership. */
    @Transactional
    public Image saveCharacterImage(Long characterId, String username,
            String cloudinaryAssetId, String cloudinaryPublicId, String imageUrl) {
        Character character = characterService.getManageableCharacterById(characterId, username);
        User uploadedBy = getUserByUsername(username);
        String assetId = normalizeRequiredValue(cloudinaryAssetId, "Cloudinary asset ID");
        String publicId = normalizeRequiredValue(cloudinaryPublicId, "Cloudinary public ID");
        String url = normalizeRequiredValue(imageUrl, "Image URL");
        Image image = imageRepository.findByCharacterId(characterId)
                .orElseGet(() -> new Image(null, null, characterId,
                        assetId, publicId, url, uploadedBy));
        image.setGameSystem(null);
        image.setCampaignId(null);
        image.setCharacterId(characterId);
        image.setCloudinaryAssetId(assetId);
        image.setCloudinaryPublicId(publicId);
        image.setImageUrl(url);
        image.setUploadedBy(uploadedBy);
        image.setCleanupPending(false);
        character.setImageUrl(url);
        characterRepository.save(character);
        return imageRepository.save(image);
    }

    /** Removes a Character portrait after checking record ownership. */
    @Transactional
    public void deleteCharacterImage(Long characterId, String username) {
        Character character = characterService.getManageableCharacterById(characterId, username);
        Image image = imageRepository.findByCharacterId(characterId).orElse(null);
        if (image != null) {
            try {
                cloudinary.uploader().destroy(image.getCloudinaryPublicId(),
                        ObjectUtils.asMap("invalidate", true));
            } catch (IOException exception) {
                throw new IllegalStateException("Unable to remove Character portrait.", exception);
            }
            imageRepository.delete(image);
        }
        character.setImageUrl(null);
        characterRepository.save(character);
    }

    /** Applies a portrait crop constrained to a 3:4 aspect ratio. */
    public void updateCharacterImageCrop(Long characterId, String username,
            int x, int y, int width, int height) {
        characterService.getManageableCharacterById(characterId, username);
        Image image = imageRepository.findByCharacterId(characterId)
                .orElseThrow(() -> new IllegalArgumentException("Character portrait unavailable."));
        if (x < 0 || y < 0 || width <= 0 || height <= 0
                || Math.abs((double) width / height - 0.75) > 0.03) {
            throw new IllegalArgumentException("Invalid portrait crop coordinates.");
        }
        try {
            Map<?, ?> resource = cloudinary.api().resource(image.getCloudinaryPublicId(),
                    ObjectUtils.asMap("resource_type", "image", "type", "upload"));
            Object rawWidth = resource.get("width");
            Object rawHeight = resource.get("height");
            if (!(rawWidth instanceof Number) || !(rawHeight instanceof Number)
                    || (long) x + width > ((Number) rawWidth).longValue()
                    || (long) y + height > ((Number) rawHeight).longValue()) {
                throw new IllegalArgumentException("Crop exceeds portrait bounds.");
            }
            cloudinary.uploader().explicit(image.getCloudinaryPublicId(),
                    ObjectUtils.asMap("type", "upload", "resource_type", "image",
                            "custom_coordinates", x + "," + y + "," + width + "," + height,
                            "invalidate", true));
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to save Character portrait crop.", exception);
        }
    }

    // -------------------- Campaign Image Management -------------------- //

    /**
     * Associates a Cloudinary asset with an existing Campaign. Only the
     * Campaign's record owner with management permission may update it.
     *
     * @param campaignId Campaign identifier
     * @param username authenticated username
     * @param cloudinaryAssetId Cloudinary asset ID
     * @param cloudinaryPublicId Cloudinary public ID
     * @param imageUrl original secure Cloudinary URL
     * @return saved image record
     */
    @Transactional
    public Image saveCampaignImage(
            Long campaignId, String username,
            String cloudinaryAssetId, String cloudinaryPublicId, String imageUrl) {

        Campaign campaign = getManageableImageCampaign(campaignId, username);
        if (campaign.isDeleted()) {
            throw new IllegalArgumentException("Cannot update a deleted Campaign's image.");
        }
        User uploadedBy = getUserByUsername(username);
        String assetId = normalizeRequiredValue(cloudinaryAssetId, "Cloudinary asset ID");
        String publicId = normalizeRequiredValue(cloudinaryPublicId, "Cloudinary public ID");
        String url = normalizeRequiredValue(imageUrl, "Image URL");

        Image image = imageRepository.findByCampaignId(campaignId)
                .orElseGet(() -> new Image(null, campaignId, null,
                        assetId, publicId, url, uploadedBy));
        image.setGameSystem(null);
        image.setCampaignId(campaignId);
        image.setCharacterId(null);
        image.setCloudinaryAssetId(assetId);
        image.setCloudinaryPublicId(publicId);
        image.setImageUrl(url);
        image.setUploadedBy(uploadedBy);
        image.setCleanupPending(false);
        return imageRepository.save(image);
    }

    /** Removes a Campaign's image after validating the current record owner. */
    @Transactional
    public void deleteCampaignImage(Long campaignId, String username) {
        Campaign campaign = getManageableImageCampaign(campaignId, username);
        if (campaign.isDeleted()) {
            throw new IllegalArgumentException("Cannot update a deleted Campaign's image.");
        }
        Image image = imageRepository.findByCampaignId(campaignId)
                .orElse(null);
        if (image == null) return;
        try {
            cloudinary.uploader().destroy(image.getCloudinaryPublicId(),
                    ObjectUtils.asMap("invalidate", true));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to remove Campaign image.", exception);
        }
        imageRepository.delete(image);
    }

    /**
     * Updates an existing Campaign image's Cloudinary custom crop using
     * server-validated original image bounds and the fixed 5:2 hero ratio.
     */
    public void updateCampaignImageCrop(
            Long campaignId, String username, int x, int y, int width, int height) {

        Campaign campaign = getManageableImageCampaign(campaignId, username);
        if (campaign.isDeleted()) {
            throw new IllegalArgumentException("Cannot crop an image of a deleted Campaign.");
        }
        Image image = imageRepository.findByCampaignId(campaignId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign image unavailable."));
        if (x < 0 || y < 0 || width <= 0 || height <= 0
                || Math.abs((double) width / height - 2.5) > 0.03) {
            throw new IllegalArgumentException("Invalid hero crop coordinates.");
        }
        try {
            Map<?, ?> resource = cloudinary.api().resource(
                    image.getCloudinaryPublicId(),
                    ObjectUtils.asMap("resource_type", "image", "type", "upload"));
            Object rawWidth = resource.get("width");
            Object rawHeight = resource.get("height");
            if (!(rawWidth instanceof Number) || !(rawHeight instanceof Number)) {
                throw new IllegalStateException("Original image dimensions are unavailable.");
            }
            long originalWidth = ((Number) rawWidth).longValue();
            long originalHeight = ((Number) rawHeight).longValue();
            if ((long) x + width > originalWidth || (long) y + height > originalHeight) {
                throw new IllegalArgumentException("Crop must remain inside the original image.");
            }
            cloudinary.uploader().explicit(image.getCloudinaryPublicId(),
                    ObjectUtils.asMap("type", "upload", "resource_type", "image",
                            "custom_coordinates", x + "," + y + "," + width + "," + height,
                            "invalidate", true));
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to update Campaign crop.", exception);
        }
    }

    // -------------------- Deletion -------------------- //
    /**
     * Removes the image associated with the specified Game System from
     * Cloudinary and the application database.
     *
     * @param gameSystemId identifier of the Game System
     * @param username username of the authenticated user
     * @return public identifier of the removed Cloudinary asset
     * @throws IllegalArgumentException if no image exists
     * @throws SecurityException if the user does not own the Game System
     * @throws IllegalStateException if Cloudinary cannot remove the asset
     */
    @Transactional
    public String deleteGameSystemImage(Long gameSystemId, String username) {

        GameSystem gameSystem = gameSystemService.getManageableGameSystemById(gameSystemId, username);

        Image image = imageRepository
                .findByGameSystem(gameSystem)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Game System image unavailable."));

        String cloudinaryPublicId = image.getCloudinaryPublicId();

        try {

            cloudinary.uploader().destroy(
                    cloudinaryPublicId,
                    ObjectUtils.asMap(
                            "invalidate",
                            true));

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to remove the Game System image from Cloudinary.",
                    exception);
        }

        imageRepository.delete(image);

        return cloudinaryPublicId;
    }

    /**
     * Marks a Game System image for Cloudinary cleanup.
     *
     * <p>
     * The image record is retained with its Cloudinary identifiers. Once the
     * Game System is purged, its association becomes NULL through the database
     * foreign-key constraint.
     * </p>
     *
     * @param gameSystemId identifier of the Game System being purged
     * @return image database ID, or empty if no image exists
     * @throws IllegalStateException if the image is shared
     */
    @Transactional
    public Optional<Long> markGameSystemImageForCleanup(
            Long gameSystemId) {

        GameSystem gameSystem = gameSystemService.getGameSystemById(gameSystemId);

        Optional<Image> optionalImage = imageRepository.findByGameSystem(gameSystem);

        if (optionalImage.isEmpty()) {
            return Optional.empty();
        }

        Image image = optionalImage.get();

        // Prevent deletion of an image associated with other records.
        if (image.getCampaignId() != null
                || image.getCharacterId() != null) {
            throw new IllegalStateException(
                    "Cannot purge a shared image asset.");
        }

        // Mark this image for cleanup after the Game System
        // has been successfully purged.
        image.setCleanupPending(true);

        // Detach the image from the Game System before deletion.
        // This avoids retaining an entity relationship to a
        // Game System being removed from the persistence context.
        image.setGameSystem(null);

        imageRepository.save(image);

        return Optional.of(image.getImageId());
    }

    /**
     * Marks a Campaign's associated image for Cloudinary cleanup.
     *
     * <p>
     * This method participates in the calling database transaction. It marks
     * the image as pending cleanup before the associated Campaign is
     * permanently deleted. The image's Cloudinary identifiers remain stored in
     * the database.
     * </p>
     *
     * <p>
     * After the Campaign deletion commits, its foreign-key association is set
     * to NULL. The image record is retained until Cloudinary deletion succeeds,
     * allowing failed cleanup attempts to be retried.
     * </p>
     *
     * @param campaignId identifier of the Campaign being purged
     * @return Image ID as a Long, if an image exists
     * @throws IllegalStateException if the image is shared with another record
     */
    @Transactional
    public Optional<Long> markCampaignImageForCleanup(Long campaignId) {

        Optional<Image> optionalImage = imageRepository.findByCampaignId(campaignId);

        if (optionalImage.isEmpty()) {
            return Optional.empty();
        }

        Image image = optionalImage.get();

        // Do not schedule an image still used by another record.
        if (image.getGameSystem() != null
                || image.getCharacterId() != null) {
            throw new IllegalStateException(
                    "Cannot purge a shared image asset.");
        }

        // Mark this image for cleanup after the Campaign
        // has been successfully purged.
        image.setCleanupPending(true);

        // Detach the image from the Campaign before deletion.
        // This avoids retaining an entity relationship to a
        // Campaign being removed from the persistence context.
        image.setCampaignId(null);

        imageRepository.save(image);

        return Optional.of(image.getImageId());
    }

    /**
     * Permanently deletes a pending image from Cloudinary and removes its
     * database record after successful cleanup.
     *
     * <p>
     * Only images explicitly marked for cleanup and no longer associated with a
     * Game System, Campaign, or Character are eligible for deletion.
     * </p>
     *
     * <p>
     * If Cloudinary deletion fails, the image record remains available for a
     * future administrative cleanup attempt. A Cloudinary "not found" response
     * is treated as success because the external asset no longer exists.
     * </p>
     *
     * @param imageId database identifier of the pending image
     * @throws IllegalStateException if cleanup is not permitted
     */
    public void deletePendingCloudinaryImage(Long imageId) {

        // Retrieve the pending image.
        Image image = imageRepository.findById(imageId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Image record not found: " + imageId));

        // Verify the image is scheduled for cleanup.
        if (!image.isCleanupPending()) {
            throw new IllegalStateException(
                    "Image is not marked for cleanup.");
        }

        // Prevent deletion of an associated image.
        if (image.getGameSystem() != null
                || image.getCampaignId() != null
                || image.getCharacterId() != null) {

            throw new IllegalStateException(
                    "Image is still associated with a record.");
        }

        String publicId = image.getCloudinaryPublicId();

        Map<?, ?> result;

        try {

            // Request permanent deletion from Cloudinary.
            result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.emptyMap());

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Cloudinary deletion request failed: " + publicId,
                    exception);
        }

        // Examine Cloudinary's response.
        String status = String.valueOf(result.get("result"));

        // Only remove the database record when
        // the Cloudinary asset is confirmed absent.
        if ("ok".equals(status)
                || "not found".equals(status)) {

            imageRepository.deleteById(imageId);

        } else {

            throw new IllegalStateException(
                    "Cloudinary deletion failed for "
                    + publicId + ": " + status);
        }

    }

    // -------------------- Validation Helpers -------------------- //
    /**
     * Returns the application user associated with the specified username.
     *
     * @param username username of the application user
     * @return matching user
     * @throws IllegalArgumentException if the user does not exist
     */
    private User getUserByUsername(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "User information is required.");
        }

        return userRepository
                .findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User account unavailable."));
    }

    /**
     * Normalizes and validates a required Cloudinary image value.
     *
     * @param value value being normalized
     * @param fieldName display name of the required field
     * @return normalized value
     * @throws IllegalArgumentException if the value is null or blank
     */
    private String normalizeRequiredValue(
            String value,
            String fieldName) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required.");
        }

        return value.trim();
    }
}
