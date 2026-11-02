/**
 * RPGM Workbench
 * Shared Cloudinary image-management functionality.
 */

"use strict";


/**
 * Initializes each RPGM Workbench image-upload control found on the page.
 */
function initializeImageUploads() {

        const imagePanels =
                document.querySelectorAll("[data-rpgm-image-upload]");

        imagePanels.forEach(function (panel) {
                initializeImageUploadPanel(panel);
        });
}


/**
 * Initializes a single Cloudinary image-upload panel.
 *
 * @param {HTMLElement} panel image-upload panel
 */
async function initializeImageUploadPanel(panel) {

        const uploadButton =
                panel.querySelector("[data-image-upload-button]");

        const removeButton =
                panel.querySelector("[data-image-remove-button]");

        const previewImage =
                panel.querySelector("[data-image-preview]");

        const placeholder =
                panel.querySelector("[data-image-placeholder]");

        const assetIdField =
                panel.querySelector("[data-image-asset-id]");

        const publicIdField =
                panel.querySelector("[data-image-public-id]");

        const imageUrlField =
                panel.querySelector("[data-image-url]");

        const imageRemovedField =
                panel.querySelector("[data-image-removed]");


        if (!uploadButton
                || !previewImage
                || !assetIdField
                || !publicIdField
                || !imageUrlField) {

                return;
        }

        /*
        * Restores an existing image using the custom crop coordinates
        * stored by Cloudinary during the original upload.
        */
        if (imageUrlField.value
                && (!imageRemovedField
                        || imageRemovedField.value !== "true")) {

                previewImage.src =
                        createCropPreviewUrl(
                                imageUrlField.value);

                previewImage.classList.remove(
                        "d-none");


                if (placeholder) {

                        placeholder.classList.add(
                                "d-none");
                }


                if (removeButton) {

                        removeButton.classList.remove(
                                "d-none");
                }
        }

        /*
         * Removes the currently selected image from the form.
         *
         * The database and Cloudinary records are not deleted immediately.
         * Instead, the imageRemoved field tells the backend to perform the
         * deletion when the user submits the form.
         */
        if (removeButton) {

                removeButton.addEventListener(
                        "click",
                        function () {

                                assetIdField.value = "";
                                publicIdField.value = "";
                                imageUrlField.value = "";


                                if (imageRemovedField) {

                                        imageRemovedField.value =
                                                "true";
                                }


                                previewImage.src = "";

                                previewImage.classList.add(
                                        "d-none");


                                if (placeholder) {

                                        placeholder.classList.remove(
                                                "d-none");
                                }


                                removeButton.classList.add(
                                        "d-none");
                        });
        }


        if (typeof cloudinary === "undefined") {

                console.error(
                        "Cloudinary Upload Widget is unavailable.");

                return;
        }


        const configUrl =
                panel.dataset.configUrl;

        const signatureUrl =
                panel.dataset.signatureUrl;

        const cropAspectRatio =
                Number.parseFloat(
                        panel.dataset.cropAspectRatio || "1");


        try {

                const cloudinaryConfig =
                        await loadCloudinaryConfig(configUrl);

                const widget =
                        cloudinary.createUploadWidget(
                                {
                                        cloudName:
                                                cloudinaryConfig.cloudName,

                                        apiKey:
                                                cloudinaryConfig.apiKey,

                                        uploadSignature:
                                                function (callback, paramsToSign) {

                                                        generateUploadSignature(
                                                                callback,
                                                                paramsToSign,
                                                                signatureUrl,
                                                                panel);
                                                },

                                        sources: [
                                                "local",
                                                "url"
                                        ],

                                        defaultSource: "local",

                                        resourceType: "image",

                                        clientAllowedFormats: [
                                                "jpg",
                                                "jpeg",
                                                "png",
                                                "webp"
                                        ],

                                        maxImageFileSize: 10000000,

                                        multiple: false,
                                        maxFiles: 1,

                                        cropping: true,

                                        croppingAspectRatio:
                                                cropAspectRatio,

                                        croppingDefaultSelectionRatio:
                                                0.9,

                                        croppingCoordinatesMode:
                                                "custom",

                                        croppingShowDimensions:
                                                true,

                                        croppingShowBackButton:
                                                true,

                                        showSkipCropButton:
                                                false,

                                        showUploadMoreButton:
                                                false,

                                        singleUploadAutoClose:
                                                true
                                },

                                function (error, result) {

                                        handleUploadResult(
                                                error,
                                                result,
                                                previewImage,
                                                placeholder,
                                                removeButton,
                                                assetIdField,
                                                publicIdField,
                                                imageUrlField,
                                                imageRemovedField);
                                }
                        );


                uploadButton.addEventListener(
                        "click",
                        function () {

                                widget.open();
                        });

        } catch (error) {

                console.error(
                        "Unable to initialize image upload.",
                        error);
        }
}


/**
 * Retrieves the public Cloudinary configuration from the application.
 *
 * @param {string} configUrl Cloudinary configuration endpoint
 * @returns {Promise<Object>} public Cloudinary configuration
 */
async function loadCloudinaryConfig(configUrl) {

        const response =
                await fetch(
                        configUrl,
                        {
                                headers: {
                                        "Accept": "application/json"
                                }
                        });


        if (!response.ok) {

                throw new Error(
                        "Unable to retrieve Cloudinary configuration.");
        }


        return response.json();
}


/**
 * Requests a signed Cloudinary upload signature from the backend.
 *
 * @param {Function} callback Cloudinary signature callback
 * @param {Object} paramsToSign parameters supplied by Cloudinary
 * @param {string} signatureUrl signature endpoint
 * @param {HTMLElement} panel image-upload panel
 */
async function generateUploadSignature(
        callback,
        paramsToSign,
        signatureUrl,
        panel) {

        try {

                const form =
                        panel.closest("form");

                const csrfToken =
                        form?.querySelector(
                                'input[name="_csrf"]');


                const headers = {
                        "Content-Type": "application/json",
                        "Accept": "application/json"
                };


                if (csrfToken) {

                        headers["X-CSRF-TOKEN"] =
                                csrfToken.value;
                }


                const response =
                        await fetch(
                                signatureUrl,
                                {
                                        method: "POST",
                                        headers: headers,
                                        body: JSON.stringify(
                                                paramsToSign)
                                });


                if (!response.ok) {

                        throw new Error(
                                "Unable to generate upload signature.");
                }


                const result =
                        await response.json();


                callback(
                        result.signature);

        } catch (error) {

                console.error(
                        "Cloudinary signature generation failed.",
                        error);

                callback(null);
        }
}


/**
 * Handles Cloudinary upload events and updates the associated form fields.
 *
 * @param {Object} error Cloudinary upload error
 * @param {Object} result Cloudinary upload result
 * @param {HTMLImageElement} previewImage preview image
 * @param {HTMLElement} placeholder image placeholder
 * @param {HTMLElement} removeButton remove-image button
 * @param {HTMLInputElement} assetIdField asset ID field
 * @param {HTMLInputElement} publicIdField public ID field
 * @param {HTMLInputElement} imageUrlField image URL field
 * @param {HTMLInputElement} imageRemovedField image-removal state field
 */
function handleUploadResult(
        error,
        result,
        previewImage,
        placeholder,
        removeButton,
        assetIdField,
        publicIdField,
        imageUrlField,
        imageRemovedField) {

        if (error) {

                console.error(
                        "Cloudinary upload failed.",
                        error);

                return;
        }


        if (!result
                || result.event !== "success") {

                return;
        }


        const imageInfo =
                result.info;


        assetIdField.value =
                imageInfo.asset_id || "";

        publicIdField.value =
                imageInfo.public_id || "";

        imageUrlField.value =
                imageInfo.secure_url || "";


        /*
         * A successful upload means the form now contains a replacement
         * image, so any previous removal request must be cancelled.
         */
        if (imageRemovedField) {

                imageRemovedField.value =
                        "false";
        }


        previewImage.src =
                createCropPreviewUrl(
                        imageInfo.secure_url);

        previewImage.classList.remove(
                "d-none");


        if (placeholder) {

                placeholder.classList.add(
                        "d-none");
        }


        if (removeButton) {

                removeButton.classList.remove(
                        "d-none");
        }
}


/**
 * Creates a delivery URL that displays the exact crop area selected
 * through the Cloudinary Upload Widget.
 *
 * @param {string} imageUrl original Cloudinary delivery URL
 * @returns {string} cropped preview URL
 */
function createCropPreviewUrl(imageUrl) {

        if (!imageUrl
                || !imageUrl.includes("/upload/")) {

                return imageUrl;
        }


        return imageUrl.replace(
                "/upload/",
                "/upload/c_crop,g_custom/c_limit,w_1200/");
}


/* Image-management initialization */
document.addEventListener(
        "DOMContentLoaded",
        initializeImageUploads);