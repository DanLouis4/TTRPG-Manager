/**
 * RPGM Workbench - Custom Image Upload Manager.
 * Uses signed Cloudinary uploads; never places the API secret in the browser.
 * File selection/cropping is local. Upload begins only on confirmation.
 */
"use strict";

function createCropPreviewUrl(imageUrl) {
    if (!imageUrl || !imageUrl.includes("/upload/")) return imageUrl;
    return imageUrl.replace("/upload/", "/upload/c_crop,g_custom/c_limit,w_1200/");
}

async function initializeImageUploadPanel(panel) {
    const form = panel.closest("form");
    const uploadButton = panel.querySelector("[data-image-upload-button]");
    const removeButton = panel.querySelector("[data-image-remove-button]");
    const preview = panel.querySelector("[data-image-preview]");
    const placeholder = panel.querySelector("[data-image-placeholder]");
    const assetIdField = panel.querySelector("[data-image-asset-id]");
    const publicIdField = panel.querySelector("[data-image-public-id]");
    const imageUrlField = panel.querySelector("[data-image-url]");
    const removedField = panel.querySelector("[data-image-removed]");
    const dialog = document.getElementById("characterUploadDialog");
    if (!form || !uploadButton || !preview || !assetIdField ||
        !publicIdField || !imageUrlField || !dialog) return;

    const fileInput = dialog.querySelector("#characterUploadFile");
    const cropImage = dialog.querySelector("#characterUploadCropImage");
    const fileTab = dialog.querySelector("#characterUploadFileTab");
    const urlTab = dialog.querySelector("#characterUploadUrlTab");
    const filePanel = dialog.querySelector("#characterUploadFilePanel");
    const urlPanel = dialog.querySelector("#characterUploadUrlPanel");
    const urlInput = dialog.querySelector("#characterUploadUrl");
    const loadUrlButton = dialog.querySelector("#characterUploadLoadUrl");
    const empty = dialog.querySelector("#characterUploadEmpty");
    const errorBox = dialog.querySelector("#characterUploadError");
    const confirmButton = dialog.querySelector("#confirmCharacterUpload");
    const closeButton = dialog.querySelector("#closeCharacterUploadDialog");
    const cancelButton = dialog.querySelector("#cancelCharacterUploadDialog");
    const zoomIn = dialog.querySelector("#characterUploadZoomIn");
    const zoomOut = dialog.querySelector("#characterUploadZoomOut");
    const reset = dialog.querySelector("#characterUploadReset");
    const controls = [zoomIn, zoomOut, reset];
    let cropper = null;
    let temporaryUrl = null;
    let selectedFile = null;
    let selectedUrl = null;
    let loadingUrl = false;
    let uploading = false;

    function showImage() {
        const present = imageUrlField.value && removedField?.value !== "true";
        if (present) preview.src = createCropPreviewUrl(imageUrlField.value);
        else preview.removeAttribute("src");
        preview.classList.toggle("d-none", !present);
        placeholder?.classList.toggle("d-none", !!present);
        removeButton?.classList.toggle("d-none", !present);
    }
    showImage();

    function showError(message) {
        errorBox.textContent = message;
        errorBox.classList.remove("d-none");
    }
    function clearError() {
        errorBox.textContent = "";
        errorBox.classList.add("d-none");
    }
    function cleanImage(clearFileInput = true) {
        cropper?.destroy();
        cropper = null;
        cropImage.classList.add("d-none");
        cropImage.removeAttribute("src");
        if (temporaryUrl) URL.revokeObjectURL(temporaryUrl);
        temporaryUrl = null;
        selectedFile = null;
        selectedUrl = null;
        cropImage.onload = null;
        cropImage.onerror = null;
        if (clearFileInput) fileInput.value = "";
        empty.classList.remove("d-none");
        confirmButton.disabled = true;
        controls.forEach(button => button.disabled = true);
    }
    function closeDialog() {
        if (uploading) return;
        dialog.close();
    }
    function startCropper() {
        if (!dialog.open || (!selectedFile && !selectedUrl)) return;
        cropper?.destroy();
        cropper = new Cropper(cropImage, {
            aspectRatio: 3 / 4,
            // Allow the complete source image to remain visible while framing
            // a 3:4 portrait. The upload handler still validates crop bounds.
            viewMode: 0,
            dragMode: "move",
            autoCropArea: 0.7,
            movable: true,
            zoomable: true,
            cropBoxMovable: true,
            cropBoxResizable: true,
            rotatable: false,
            scalable: false,
            background: false,
            responsive: true,
            ready: function () {
                confirmButton.disabled = false;
                controls.forEach(button => button.disabled = false);
            }
        });
    }

    function setSourceTab(source) {
        cleanImage();
        clearError();
        const isFile = source === "file";
        filePanel.classList.toggle("d-none", !isFile);
        urlPanel.classList.toggle("d-none", isFile);
        fileTab.classList.toggle("active", isFile);
        urlTab.classList.toggle("active", !isFile);
        fileTab.setAttribute("aria-pressed", String(isFile));
        urlTab.setAttribute("aria-pressed", String(!isFile));
    }

    fileTab.addEventListener("click", () => setSourceTab("file"));
    urlTab.addEventListener("click", () => setSourceTab("url"));

    // Only load HTTP(S) image URLs explicitly requested by the user.
    // Browser CORS restrictions still apply to cross-origin image editing.
    async function loadWebImage() {
        if (loadingUrl || uploading) return;
        clearError();
        let parsed;
        try {
            parsed = new URL(urlInput.value.trim());
            if (parsed.protocol !== "https:" && parsed.protocol !== "http:") {
                throw new Error("Enter an HTTP or HTTPS image address.");
            }
        } catch (_) {
            showError("Enter a valid HTTP or HTTPS image address.");
            return;
        }
        cleanImage();
        loadingUrl = true;
        loadUrlButton.disabled = true;
        try {
            // Fetch as a readable Blob so Cropper.js can edit without a
            // tainted canvas. This works only when the host permits CORS.
            const response = await fetch(parsed.href, {
                mode: "cors", credentials: "omit", redirect: "follow"
            });
            if (!response.ok) throw new Error("The image could not be loaded (HTTP " + response.status + ").");
            const mime = (response.headers.get("content-type") || "").split(";")[0].trim().toLowerCase();
            if (!["image/jpeg", "image/png", "image/webp"].includes(mime)) {
                throw new Error("The web address must return a JPG, PNG, or WebP image.");
            }
            const bytes = await response.blob();
            if (bytes.size > 10000000) throw new Error("The image exceeds the 10 MB limit.");
            if (!bytes.size) throw new Error("The image is empty.");
            // Upload this same validated local Blob after user confirmation.
            selectedFile = new File([bytes], "web-image" + ({
                "image/jpeg": ".jpg", "image/png": ".png", "image/webp": ".webp"
            }[mime]), { type: mime });
            selectedUrl = parsed.href;
            temporaryUrl = URL.createObjectURL(selectedFile);
            cropImage.onload = startCropper;
            cropImage.onerror = () => showError("Could not decode the image.");
            cropImage.src = temporaryUrl;
            empty.classList.add("d-none");
            cropImage.classList.remove("d-none");
        } catch (error) {
            cleanImage();
            showError(error instanceof TypeError
                ? "That website does not permit images to be loaded for cropping. Save it locally and use My Files."
                : (error.message || "Unable to load web image."));
        } finally {
            loadingUrl = false;
            loadUrlButton.disabled = false;
        }
    }
    loadUrlButton.addEventListener("click", loadWebImage);
    urlInput.addEventListener("keydown", event => {
        if (event.key === "Enter") { event.preventDefault(); loadWebImage(); }
    });

    uploadButton.addEventListener("click", () => {
        if (typeof Cropper === "undefined") {
            window.alert("Image editor unavailable. Please refresh and try again.");
            return;
        }
        clearError();
        setSourceTab("file");
        dialog.showModal();
    });
    fileInput.addEventListener("change", () => {
        clearError();
        const file = fileInput.files?.[0];
        cleanImage(false); // Keep the chosen filename visible in the input.
        if (!file) return;
        if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) {
            showError("Choose a JPG, PNG, or WebP image.");
            return;
        }
        if (file.size > 10000000) {
            showError("Image exceeds the 10 MB limit.");
            return;
        }
        selectedFile = file;
        temporaryUrl = URL.createObjectURL(file);
        cropImage.onload = startCropper;
        cropImage.onerror = () => showError("Could not read the selected image.");
        cropImage.src = temporaryUrl;
        empty.classList.add("d-none");
        cropImage.classList.remove("d-none");
    });
    zoomIn.addEventListener("click", () => cropper?.zoom(0.1));
    zoomOut.addEventListener("click", () => cropper?.zoom(-0.1));
    reset.addEventListener("click", () => cropper?.reset());
    closeButton.addEventListener("click", closeDialog);
    cancelButton.addEventListener("click", closeDialog);
    dialog.addEventListener("cancel", event => {
        if (uploading) event.preventDefault();
    });
    dialog.addEventListener("close", () => { if (!uploading) cleanImage(); });

    removeButton?.addEventListener("click", () => {
        assetIdField.value = "";
        publicIdField.value = "";
        imageUrlField.value = "";
        if (removedField) removedField.value = "true";
        showImage();
    });

    confirmButton.addEventListener("click", async () => {
        if (!cropper || !selectedFile || uploading) return;
        clearError();
        const data = cropper.getData(true);
        const x = Math.round(data.x), y = Math.round(data.y);
        const width = Math.round(data.width), height = Math.round(data.height);
        const imageWidth = cropImage.naturalWidth, imageHeight = cropImage.naturalHeight;
        if (x < 0 || y < 0 || width <= 0 || height <= 0 ||
            x + width > imageWidth || y + height > imageHeight) {
            showError("Crop selection must remain inside the image.");
            return;
        }
        // Signed upload parameters must exactly match those sent to Cloudinary.
        const params = {
            timestamp: Math.floor(Date.now() / 1000),
            custom_coordinates: `${x},${y},${width},${height}`
        };
        uploading = true;
        confirmButton.disabled = true;
        confirmButton.textContent = "Uploading...";
        try {
            const csrfInput = form.querySelector('input[name="_csrf"]');
            const csrfMeta = document.querySelector('meta[name="_csrf"]');
            const csrfHeaderMeta = document.querySelector('meta[name="_csrf_header"]');
            const csrfToken = csrfInput?.value || csrfMeta?.content;
            if (!csrfToken) throw new Error("Missing CSRF token. Refresh the page.");
            const headerName = csrfHeaderMeta?.content || "X-CSRF-TOKEN";
            const configResponse = await fetch(panel.dataset.configUrl, {
                headers: { Accept: "application/json" }, credentials: "same-origin"
            });
            if (!configResponse.ok) throw new Error("Unable to load image configuration.");
            const config = await configResponse.json();
            const signatureResponse = await fetch(panel.dataset.signatureUrl, {
                method: "POST", credentials: "same-origin",
                headers: {
                    "Content-Type": "application/json", Accept: "application/json",
                    [headerName]: csrfToken
                },
                body: JSON.stringify(params)
            });
            if (!signatureResponse.ok) throw new Error("Unable to authorize image upload.");
            const { signature } = await signatureResponse.json();
            if (!signature) throw new Error("Image signature was empty.");
            const body = new FormData();
            body.append("file", selectedFile);
            body.append("api_key", config.apiKey);
            body.append("timestamp", String(params.timestamp));
            body.append("custom_coordinates", params.custom_coordinates);
            body.append("signature", signature);
            const uploadResponse = await fetch(
                `https://api.cloudinary.com/v1_1/${encodeURIComponent(config.cloudName)}/image/upload`,
                { method: "POST", body }
            );
            const result = await uploadResponse.json();
            if (!uploadResponse.ok || !result.asset_id || !result.public_id || !result.secure_url) {
                throw new Error(result.error?.message || "Cloudinary upload failed.");
            }
            assetIdField.value = result.asset_id;
            publicIdField.value = result.public_id;
            imageUrlField.value = result.secure_url;
            if (removedField) removedField.value = "false";
            showImage();
            dialog.close();
        } catch (error) {
            showError(error.message || "Image could not be uploaded.");
        } finally {
            uploading = false;
            confirmButton.innerHTML = '<i class="bi bi-upload me-1"></i>Upload Image';
            confirmButton.disabled = !cropper;
            if (!dialog.open) cleanImage();
        }
    });
}

function initializeImageUploads() {
    document.querySelectorAll("[data-rpgm-image-upload]")
        .forEach(panel => initializeImageUploadPanel(panel));
}
document.addEventListener("DOMContentLoaded", initializeImageUploads);
