
package com.danlouis.ttrpgmanager.form;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Represents user-submitted form data used to create or update a
 * Campaign Section.
 *
 * <p>
 * The form contains only values that may be modified through the
 * browser interface. The parent Campaign relationship and Section
 * identifier are managed by the application.
 * </p>
 *
 * <p>
 * Each Campaign Section contains a title, optional descriptive content,
 * a privacy setting, and a display order used to determine its position
 * within the Campaign Profile navigation.
 * </p>
 *
 * @author Daniel Louis
 */
public class CampaignSectionForm {

    @NotBlank(message = "Campaign Section title is required.")
    @Size(max = 150, message = "Campaign Section title cannot exceed 150 characters.")
    private String sectionTitle;

    private String content;

    private boolean isPrivate = false;

    @NotNull(message = "A display order is required.")
    @Min(value = 0, message = "Display order cannot be negative.")
    private Integer displayOrder = 0;

    // -------------------- Constructors -------------------- //

    /**
     * Constructs an empty CampaignSectionForm for Spring form binding.
     */
    public CampaignSectionForm() {
    }

    // -------------------- Getters and Setters -------------------- //

    /**
     * Returns the Campaign Section title.
     *
     * @return the Section title
     */
    public String getSectionTitle() {
        return sectionTitle;
    }

    public void setSectionTitle(String sectionTitle) {
        this.sectionTitle = sectionTitle;
    }

    /**
     * Returns the Campaign Section content.
     *
     * @return the Section content
     */
    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    /**
     * Indicates whether the Campaign Section is private.
     *
     * @return true when private; otherwise false
     */
    public boolean getIsPrivate() {
        return isPrivate;
    }

    public void setIsPrivate(boolean isPrivate) {
        this.isPrivate = isPrivate;
    }

    /**
     * Returns the Section's configured display order.
     *
     * @return the Section display order
     */
    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}
