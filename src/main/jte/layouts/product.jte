@import gg.jte.Content
@import java.net.URI
@import owner.backflow.config.SiteRuntimeConfig
@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param Content content
@param boolean inspectionPractice = false
@param boolean documentPractice = false
@param boolean darkHeader = false
!{var currentPath = URI.create(page.canonicalUrl()).getPath(); var guidePage = currentPath.equals("/blog") || currentPath.startsWith("/blog/");}

<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${page.title()}</title>
    <meta name="description" content="${page.description()}">
    <meta name="robots" content="${page.robots()}">
    <link rel="canonical" href="${page.canonicalUrl()}">
    <meta property="og:site_name" content="BackflowPath">
    <meta property="og:title" content="${page.title()}">
    <meta property="og:description" content="${page.description()}">
    <meta property="og:url" content="${page.canonicalUrl()}">
    <meta property="og:type" content="${page.openGraphType()}">
    @if (page.dateModified() != null)
        <meta property="article:modified_time" content="${page.dateModified().toString()}">
    @endif
    <meta property="og:image" content="${page.socialImageUrl()}">
    <meta property="og:image:alt" content="${page.socialImageAltText()}">
    <meta name="twitter:card" content="${page.twitterCard()}">
    <link rel="icon" href="/favicon.svg" type="image/svg+xml">
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&amp;display=swap">
    <link rel="stylesheet" href="/app.css?v=20260712">
    <link rel="stylesheet" href="/product.css?v=20261218-tester-guides">
    @if (!page.noindex())
        <meta name="backflow-acquisition" content="/workspace/api/acquisition/visit">
    @endif
    <script defer src="/analytics.js?v=20261218-guide-acquisition"></script>
    @if(inspectionPractice || documentPractice)
        <link rel="stylesheet" href="/report-practice.css?v=20261218-practice-documents">
    @endif
    @if(inspectionPractice)
        <script defer src="/report-practice.js?v=20261212-acquisition"></script>
    @endif
    @if(documentPractice)
        <script defer src="/document-practice.js?v=20261218-guide-launch"></script>
    @endif
    @if(!page.noindex() && SiteRuntimeConfig.googleAnalyticsMeasurementId() != null && !SiteRuntimeConfig.googleAnalyticsMeasurementId().isBlank())
        <script async src="https://www.googletagmanager.com/gtag/js?id=${SiteRuntimeConfig.googleAnalyticsMeasurementId()}"></script>
        <script>
            window.dataLayer = window.dataLayer || [];
            function gtag(){dataLayer.push(arguments);}
            gtag('js', new Date());
            gtag('config', '${SiteRuntimeConfig.googleAnalyticsMeasurementId()}', {page_location: location.origin + location.pathname, page_referrer: document.referrer.split('?')[0].split('#')[0]});
        </script>
    @endif
</head>
<body class="${currentPath.equals("/") ? "bp-page bp-home" : darkHeader ? "bp-page bp-dark-header" : "bp-page"}">
    <a class="bp-skip" href="#main">Skip to main content</a>
    <header class="bp-header">
        <div class="bp-wrap bp-nav">
            <a class="bp-brand" href="/"><img src="/favicon.svg" width="31" height="31" alt="">BackflowPath</a>
            <nav aria-label="Primary" class="bp-nav-links">
                <a href="/demo" aria-current="${currentPath.equals("/demo") ? "page" : null}">Sample</a>
                <a href="/blog" aria-current="${guidePage ? (currentPath.equals("/blog") ? "page" : "true") : null}">Guides</a>
                <a href="/pricing" aria-current="${currentPath.equals("/pricing") ? "page" : null}">Pricing</a>
            </nav>
            <div class="bp-account-links">
                <a class="bp-signin" href="${workspace + "/#dashboard"}">Sign in</a>
                @if (!currentPath.equals("/"))
                    <a class="button button--primary bp-header-cta" href="${workspace + "/#signup"}">Start free</a>
                @endif
            </div>
        </div>
    </header>
    <main id="main">${content}</main>
    <footer class="bp-footer">
        <div class="bp-wrap bp-footer-grid">
            <div class="bp-footer-brand">
                <a class="bp-brand" href="/"><img src="/favicon.svg" width="28" height="28" alt="">BackflowPath</a>
                <p>Field software for backflow testing companies.</p>
            </div>
            <nav aria-label="Product" class="bp-footer-links">
                <strong>Product</strong>
                <a href="/demo">Sample inspection</a>
                <a href="/blog">Guides</a>
                <a href="/pricing">Pricing</a>
                <a href="${workspace + "/#dashboard"}">Sign in</a>
                <a href="${workspace + "/#signup"}">Start free</a>
            </nav>
            <nav aria-label="Company" class="bp-footer-links">
                <strong>Company</strong>
                <a href="/contact">Contact</a>
                <a href="/privacy">Privacy</a>
            </nav>
        </div>
    </footer>
</body>
</html>
