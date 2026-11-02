package com.danlouis.ttrpgmanager.service;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.danlouis.ttrpgmanager.entity.GameSystem;
import com.danlouis.ttrpgmanager.entity.Image;
import com.danlouis.ttrpgmanager.entity.User;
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
            UserRepository userRepository,
            GameSystemService gameSystemService,
            Cloudinary cloudinary) {

        this.imageRepository = imageRepository;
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

        GameSystem gameSystem
                = gameSystemService.getGameSystemById(gameSystemId);

        return imageRepository.findByGameSystem(gameSystem);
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

        GameSystem sourceGameSystem
                = gameSystemService.getGameSystemById(
                        sourceGameSystemId);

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

        GameSystem gameSystem
                = gameSystemService.getManageableGameSystemById(
                        gameSystemId,
                        username);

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
    public String deleteGameSystemImage(
            Long gameSystemId,
            String username) {

        GameSystem gameSystem
                = gameSystemService.getManageableGameSystemById(
                        gameSystemId,
                        username);

        Image image = imageRepository
                .findByGameSystem(gameSystem)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Game System image unavailable."));

        String cloudinaryPublicId
                = image.getCloudinaryPublicId();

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
