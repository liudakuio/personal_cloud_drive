package com.ouwen.cloudrive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

/** drive.* 配置项（见 application.yml）。 */
@Data
@Component
@ConfigurationProperties(prefix = "drive")
public class DriveProperties {

    private String jwtSecret;
    private long jwtExpireHours = 168;
    private Admin admin = new Admin();
    private Storage storage = new Storage();
    private long totalBytes = 161061273600L;
    private int trashRetentionDays = 30;

    @Data
    public static class Admin {
        private String username = "admin";
        private String password = "admin123";
    }

    @Data
    public static class Storage {
        private String localDir = "./data/files";
    }
}
