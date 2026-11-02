package com.danlouis.ttrpgmanager.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.cloudinary.Cloudinary;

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

    /**
     * Constructs the ImageController with the configured Cloudinary client.
     *
     * @param cloudinary configured Cloudinary client
     */
    public ImageController(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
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
}