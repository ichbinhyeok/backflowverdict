package owner.backflow.web;

import java.net.URI;
import java.time.LocalDate;

public record PageMeta(
        String title,
        String description,
        String canonicalUrl,
        boolean noindex,
        String structuredDataJson,
        String socialImageUrl,
        String openGraphType,
        String requestHelpPath,
        LocalDate dateModified,
        String socialImageAlt,
        boolean productAvailable
) {
    public PageMeta(String title, String description, String canonicalUrl, boolean noindex,
                    String structuredDataJson, String socialImageUrl, String openGraphType,
                    String requestHelpPath, LocalDate dateModified, String socialImageAlt) {
        this(title, description, canonicalUrl, noindex, structuredDataJson, socialImageUrl,
                openGraphType, requestHelpPath, dateModified, socialImageAlt, false);
    }

    public PageMeta(String title, String description, String canonicalUrl, boolean noindex) {
        this(title, description, canonicalUrl, noindex, null, null, null, null, null, null);
    }

    public PageMeta(String title, String description, String canonicalUrl, boolean noindex, String structuredDataJson) {
        this(title, description, canonicalUrl, noindex, structuredDataJson, null, null, null, null, null);
    }

    public PageMeta(
            String title,
            String description,
            String canonicalUrl,
            boolean noindex,
            String structuredDataJson,
            String socialImageUrl,
            String openGraphType
    ) {
        this(title, description, canonicalUrl, noindex, structuredDataJson, socialImageUrl, openGraphType, null, null, null);
    }

    public String robots() {
        return noindex ? "noindex,follow" : "index,follow,max-image-preview:large";
    }

    public String socialImageUrl() {
        if (socialImageUrl != null && !socialImageUrl.isBlank()) {
            return socialImageUrl;
        }
        if (canonicalUrl == null || canonicalUrl.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(canonicalUrl);
            if (uri.getScheme() == null || uri.getAuthority() == null) {
                return null;
            }
            return uri.getScheme() + "://" + uri.getAuthority() + "/images/design/home-hero-industrial.jpg";
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public String openGraphType() {
        return openGraphType == null || openGraphType.isBlank() ? "website" : openGraphType;
    }

    public String twitterCard() {
        return socialImageUrl() == null ? "summary" : "summary_large_image";
    }

    public String socialImageAltText() {
        if (socialImageAlt != null && !socialImageAlt.isBlank()) {
            return socialImageAlt;
        }
        return title == null || title.isBlank()
                ? "BackflowVerdict utility backflow compliance guide"
                : title;
    }

    public String requestHelpPathOrDefault() {
        return RequestHelpPaths.defaultPath(this);
    }

    public PageMeta withRequestHelpPath(String value) {
        return new PageMeta(
                title,
                description,
                canonicalUrl,
                noindex,
                structuredDataJson,
                socialImageUrl,
                openGraphType,
                value,
                dateModified,
                socialImageAlt, productAvailable
        );
    }

    public PageMeta withNoindex(boolean forcedNoindex) {
        return new PageMeta(
                title,
                description,
                canonicalUrl,
                forcedNoindex,
                structuredDataJson,
                socialImageUrl,
                openGraphType,
                requestHelpPath,
                dateModified,
                socialImageAlt, productAvailable
        );
    }

    public PageMeta withDateModified(LocalDate value) {
        return new PageMeta(
                title,
                description,
                canonicalUrl,
                noindex,
                structuredDataJson,
                socialImageUrl,
                openGraphType,
                requestHelpPath,
                value,
                socialImageAlt, productAvailable
        );
    }

    public PageMeta withProductAvailable() {
        return new PageMeta(title, description, canonicalUrl, noindex, structuredDataJson, socialImageUrl,
                openGraphType, requestHelpPath, dateModified, socialImageAlt, true);
    }
}
