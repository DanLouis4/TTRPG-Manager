package com.danlouis.ttrpgmanager.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.cloudinary.Cloudinary;
import com.danlouis.ttrpgmanager.service.ImageService;

/**
 * Handles shared image-management requests for RPGM Workbench.
 *
 * <p>The controller provides reusable Cloudinary support for application
 * modules that allow users to upload and crop images. Module-specific image
 * records are managed through the ImageService after the associated content
 * record has been created or updated.</p>
 *
 * @author Daniel Louis
 */
@Controller
@RequestMapping("/api/images")
public class ImageController {

    private final Cloudinary cloudinary;
    private final ImageService imageService;

    /**
     * Constructs the ImageController with the configured Cloudinary client.
     *
     * @param cloudinary configured Cloudinary client
     */
    public ImageController(Cloudinary cloudinary, ImageService imageService) {
        this.cloudinary = cloudinary;
        this.imageService = imageService;
    }

    /**
     * Generates a secure Cloudinary upload signature.
     *
     * <p>The Cloudinary Upload Widget sends the final upload parameters to
     * this endpoint immediately before an upload. This allows parameters
     * created by interactive cropping, including custom crop coordinates,
     * to be included in the signature without exposing the Cloudinary API
     * secret to the browser.</p>
     *
     * @param parameters upload parameters supplied by the Cloudinary widget
     * @return response containing the generated upload signature
     */
    @PostMapping("/signature")
    @ResponseBody
    public ResponseEntity<Map<String, String>> generateUploadSignature(
            @RequestBody Map<String, Object> parameters) {

        String signature = cloudinary.apiSignRequest(
                parameters,
                cloudinary.config.apiSecret,
                cloudinary.config.signatureVersion);

        Map<String, String> response = new HashMap<>();
        response.put("signature", signature);

        return ResponseEntity.ok(response);
    }

    /**
     * Returns the public Cloudinary configuration required by the
     * browser-based Upload Widget.
     *
     * <p>The Cloudinary cloud name and API key are safe to expose to the
     * client. The API secret remains exclusively on the server and is used
     * only when generating secure upload signatures.</p>
     *
     * @return public Cloudinary Upload Widget configuration
     */
    @GetMapping("/config")
    @ResponseBody
    public ResponseEntity<Map<String, String>> getCloudinaryConfig() {

        Map<String, String> response = new HashMap<>();

        response.put("cloudName", cloudinary.config.cloudName);

        response.put("apiKey", cloudinary.config.apiKey);

        return ResponseEntity.ok(response);
    }


    // -------------------- Game System Image Cropping -------------------- //

    /**
     * Represents crop coordinates submitted by the Image Manager.
     *
     * @param x crop starting X coordinate
     * @param y crop starting Y coordinate
     * @param width crop width
     * @param height crop height
     */
    public record CropRequest(
            Integer x,
            Integer y,
            Integer width,
            Integer height) {
    }

    /**
     * Updates the custom crop coordinates of a Game System image.
     *
     * <p>The original Cloudinary asset remains unchanged.
     * Game System management permissions are validated by
     * the ImageService before the crop is updated.</p>
     *
     * @param gameSystemId identifier of the Game System
     * @param request submitted crop coordinates
     * @param authentication current authenticated user
     * @return response indicating the operation result
     */
    @PostMapping("/systems/{gameSystemId}/crop")
    @ResponseBody
    public ResponseEntity<Map<String, String>> saveGameSystemImageCrop(
            @PathVariable Long gameSystemId,
            @RequestBody CropRequest request,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required."));
        }

        if (request == null
                || request.x() == null
                || request.y() == null
                || request.width() == null
                || request.height() == null) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Crop coordinates are required."));
        }

        try {

            imageService.updateGameSystemImageCrop(
                    gameSystemId,
                    authentication.getName(),
                    request.x(),
                    request.y(),
                    request.width(),
                    request.height());

            return ResponseEntity.ok(
                    Map.of("message", "Hero image crop saved successfully."));

        } catch (SecurityException exception) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied."));

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", exception.getMessage()));

        } catch (IllegalStateException exception) {

            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Unable to save image crop."));
        }
    }


    /** Saves a Campaign's 5:2 hero crop after checking record ownership. */
    @PostMapping("/campaigns/{campaignId}/crop")
    @ResponseBody
    public ResponseEntity<Map<String, String>> saveCampaignImageCrop(
            @PathVariable Long campaignId,
            @RequestBody CropRequest request,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required."));
        }
        if (request == null || request.x() == null || request.y() == null
                || request.width() == null || request.height() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Crop coordinates are required."));
        }
        try {
            imageService.updateCampaignImageCrop(campaignId, authentication.getName(),
                    request.x(), request.y(), request.width(), request.height());
            return ResponseEntity.ok(Map.of("message", "Campaign crop saved."));
        } catch (SecurityException exception) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied."));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", exception.getMessage()));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Unable to save image crop."));
        }
    }
    /** Saves a Character portrait's custom 3:4 crop after ownership checks. */
    @PostMapping("/characters/{characterId}/crop")
    @ResponseBody
    public ResponseEntity<Map<String, String>> saveCharacterImageCrop(
            @PathVariable Long characterId, @RequestBody CropRequest request,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required."));
        }
        if (request == null || request.x() == null || request.y() == null
                || request.width() == null || request.height() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Crop coordinates required."));
        }
        try {
            imageService.updateCharacterImageCrop(characterId, authentication.getName(),
                    request.x(), request.y(), request.width(), request.height());
            return ResponseEntity.ok(Map.of("message", "Portrait crop saved."));
        } catch (SecurityException exception) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Access denied."));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "Unable to save portrait crop."));
        }
    }

}