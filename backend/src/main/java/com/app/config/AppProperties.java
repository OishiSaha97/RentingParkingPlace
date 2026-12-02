package com.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Upload upload = new Upload();
    private Booking booking = new Booking();
    private Scheduler scheduler = new Scheduler();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long accessMinutes = 15;
        private long refreshDays = 7;
    }

    @Getter
    @Setter
    public static class Cors {
        private String origin = "http://localhost:4200";
    }

    @Getter
    @Setter
    public static class Upload {
        private String dir = "./uploads";
        private int maxImagesPerLot = 5;
        private long maxFileSizeBytes = 5_242_880L;
    }

    @Getter
    @Setter
    public static class Booking {
        private long cancelCutoffMinutes = 30;
        private long checkInWindowMinutes = 15;
    }

    @Getter
    @Setter
    public static class Scheduler {
        private long intervalMs = 300_000L;
    }
}
