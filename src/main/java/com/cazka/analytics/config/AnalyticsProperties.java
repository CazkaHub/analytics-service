package com.cazka.analytics.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cazka")
public class AnalyticsProperties {

    private Security security = new Security();
    private Analytics analytics = new Analytics();

    public Security getSecurity() {
        return security;
    }

    public void setSecurity(Security security) {
        this.security = security;
    }

    public Analytics getAnalytics() {
        return analytics;
    }

    public void setAnalytics(Analytics analytics) {
        this.analytics = analytics;
    }

    public static class Security {

        private Jwt jwt = new Jwt();

        public Jwt getJwt() {
            return jwt;
        }

        public void setJwt(Jwt jwt) {
            this.jwt = jwt;
        }
    }

    public static class Jwt {

        private String publicKey;
        private String issuer = "cazka-auth-service";

        public String getPublicKey() {
            return publicKey;
        }

        public void setPublicKey(String publicKey) {
            this.publicKey = publicKey;
        }

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }
    }

    public static class Analytics {

        private String defaultTimezone = "Asia/Jakarta";

        public String getDefaultTimezone() {
            return defaultTimezone;
        }

        public void setDefaultTimezone(String defaultTimezone) {
            this.defaultTimezone = defaultTimezone;
        }
    }
}
