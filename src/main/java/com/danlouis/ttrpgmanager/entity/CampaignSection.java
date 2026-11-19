
package com.danlouis.ttrpgmanager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Represents a content section belonging to a tabletop roleplaying game
 * Campaign within the RPGM Workbench application.
 *
 * <p>
 * A Campaign Section provides a way to organize Campaign information into
 * individually titled sections. Each section belongs to one Campaign and
 * contains descriptive content that may be publicly accessible or restricted
 * according to its privacy setting.
 * </p>
 *
 * <p>
 * Sections may be arranged in a specified display order to determine their
 * presentation within the Campaign profile.
 * </p>
 *
 * @author Dan Louis
 */
@Entity
@Table(name = "campaign_sections")
public class CampaignSection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "campaign_section_id", nullable = false, updatable = false)
    private Long campaignSectionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private Campaign campaign;

    @Column(name = "section_title", nullable = false, length = 150)
    private String sectionTitle;

    @Column(name = "is_private", nullable = false)
    private boolean isPrivate = false;

    @Lob
    @Column(name = "content", columnDefinition = "LONGTEXT")
    private String content;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    // -------------------- Constructors -------------------- //

    /**
     * Constructs an empty CampaignSection instance for JPA.
     */
    public CampaignSection() {
    }

    /**
     * Constructs a Campaign Section with its required relationship,
     * descriptive information, privacy setting, and display order.
     *
     * @param campaign the Campaign to which this section belongs
     * @param sectionTitle the title of the section
     * @param content the descriptive content of the section
     * @param isPrivate whether the section is restricted from public viewing
     * @param displayOrder the position of the section within the Campaign
     */
    public CampaignSection(
            Campaign campaign,
            String sectionTitle,
            String content,
            boolean isPrivate,
            int displayOrder) {

        this.campaign = campaign;
        this.sectionTitle = sectionTitle;
        this.content = content;
        this.isPrivate = isPrivate;
        this.displayOrder = displayOrder;
    }

    // -------------------- Getters and Setters -------------------- //

    /**
     * Returns the section's unique identifier.
     *
     * @return the Campaign Section ID
     */
    public Long getCampaignSectionId() {
        return campaignSectionId;
    }

    public void setCampaignSectionId(Long campaignSectionId) {
        this.campaignSectionId = campaignSectionId;
    }

    /**
     * Returns the Campaign associated with this section.
     *
     * @return the parent Campaign
     */
    public Campaign getCampaign() {
        return campaign;
    }

    public void setCampaign(Campaign campaign) {
        this.campaign = campaign;
    }

    /**
     * Returns the section's title.
     *
     * @return the section title
     */
    public String getSectionTitle() {
        return sectionTitle;
    }

    public void setSectionTitle(String sectionTitle) {
        this.sectionTitle = sectionTitle;
    }

    /**
     * Returns the section's descriptive content.
     *
     * @return the section content
     */
    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    /**
     * Indicates whether the section is private.
     *
     * @return true if the section is private; otherwise false
     */
    public boolean isPrivate() {
        return isPrivate;
    }

    public void setPrivate(boolean isPrivate) {
        this.isPrivate = isPrivate;
    }

    /**
     * Returns the section's position within the Campaign.
     *
     * @return the section display order
     */
    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}
