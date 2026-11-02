package com.danlouis.ttrpgmanager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Represents a tabletop roleplaying game campaign managed within the
 * RPGM Workbench application.
 *
 * <p>A campaign is an ongoing story or series of adventures set within a
 * specific game system. It is owned by one user who acts as the Game Master
 * and can have multiple players participating.</p>
 * 
 * @author Dan Louis
 */
@Entity
@Table(name = "campaigns")
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "campaign_id", nullable = false, updatable = false)
    private Long campaign_id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private User owner;


    /** 
     * Default constructor for the Campaign class.
     */
    public Campaign() {
    }

    /**
     * Gets the unique identifier of the campaign.
     *
     * @return the campaign ID
     */
    public Long getCampaign_id() {
        return campaign_id;
    }

    /**
     * Sets the unique identifier of the campaign.
     *
     * @param campaign_id the campaign ID to set
     */
    public void setCampaign_id(Long campaign_id) {
        this.campaign_id = campaign_id;
    }

    /**
     * Gets the owner of the campaign.
     *
     * @return the user who owns the campaign
     */
    public User getOwner() {
        return owner;
    }

    /**
     * Sets the owner of the campaign.
     *
     * @param owner the user who will own the campaign
     */
    public void setOwner(User owner) {
        this.owner = owner;
    }   

}

