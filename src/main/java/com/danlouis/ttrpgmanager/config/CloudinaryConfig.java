package com.danlouis.ttrpgmanager.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.cloudinary.Cloudinary;

/**
 * Configures the Cloudinary client used by RPGM Workbench
 * for image management.
 *
 * @author Daniel Louis
 */
@Configuration
public class CloudinaryConfig {

    /**
     * Creates the shared Cloudinary client using the configured
     * Cloudinary connection URL.
     *
     * @param cloudinaryUrl the Cloudinary connection URL
     * @return configured Cloudinary client
     */
    @Bean
    public Cloudinary cloudinary(
            @Value("${cloudinary.url}") String cloudinaryUrl) {

        Cloudinary cloudinary = new Cloudinary(cloudinaryUrl);
        cloudinary.config.secure = true;

        return cloudinary;
    }
}