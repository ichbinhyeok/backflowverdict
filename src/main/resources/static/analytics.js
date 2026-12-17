(function () {
    'use strict';
    var path = window.location.pathname;
    var productGuide = /^\/blog(?:\/|$)/.test(path);

    var acquisitionEndpoint = document.querySelector('meta[name="backflow-acquisition"]');
    var visitorCookie = 'bfp_visitor';
    var cookieOptions = '; Path=/; Max-Age=2592000; SameSite=Lax' +
        (window.location.protocol === 'https:' ? '; Secure' : '');

    function cookie(name) {
        var prefix = name + '=';
        var entry = document.cookie.split(';').map(function (part) { return part.trim(); })
            .find(function (part) { return part.indexOf(prefix) === 0; });
        return entry ? entry.substring(prefix.length) : '';
    }

    function recordVisit() {
        return fetch(acquisitionEndpoint.content, {
            method: 'POST',
            credentials: 'same-origin',
            headers: {'X-Desk-Request': 'field-desk'},
            keepalive: true
        }).catch(function () { /* Tracking must never interrupt the visitor. */ });
    }

    function rememberAcquisitionLanding() {
        var cookieName = 'bfp_acquisition';
        var robots = document.querySelector('meta[name="robots"]');
        if (!robots || robots.content.indexOf('noindex') !== -1 ||
            path.length > 220 || (path !== '/' && !/^\/(?:[a-z0-9][a-z0-9-]*\/)*[a-z0-9][a-z0-9-]*\/?$/.test(path)) ||
            /^\/(?:admin|ops|workspace|contact|privacy|about|claim-listing|get-help|leads|partners)(?:\/|$)/.test(path) ||
            cookie(cookieName)) return;

        var params = new URL(window.location.href).searchParams;
        if (['gclid', 'dclid', 'gbraid', 'wbraid', 'msclkid'].some(function (key) { return params.has(key); }) ||
            /^(?:paid|cpc|ppc|cpm|display|affiliate)/i.test(params.get('utm_medium') || '')) return;
        var referrer = document.referrer ? new URL(document.referrer) : null;
        if (referrer && referrer.origin === window.location.origin) return;

        var source = 'resource';
        if (!referrer && (productGuide || /^\/(?:demo|submit-backflow-report|cities\/oregon\/(?:portland|lake-oswego)\/submit-backflow-report)\/?$/.test(path))) source = 'direct';
        if (referrer && /^(?:www\.)?google\.(?:com|[a-z]{2}|(?:co|com)\.[a-z]{2})$/.test(referrer.hostname)) source = 'google_search';
        if (referrer && /^(?:www\.)?bing\.com$/.test(referrer.hostname)) source = 'bing_search';
        if (referrer && /^(?:(?:www\.)?(?:chatgpt\.com|perplexity\.ai|claude\.ai|you\.com)|chat\.openai\.com|copilot\.microsoft\.com|gemini\.google\.com)$/.test(referrer.hostname)) source = 'ai_referral';

        var productPage = path === '/' || /^\/(?:demo|pricing|resources)\/?$/.test(path);
        if (source === 'resource' && productPage) return;

        document.cookie = cookieName + '=' + encodeURIComponent(source + '|' + path) + cookieOptions;
        if (source !== 'resource' && acquisitionEndpoint && window.crypto && typeof window.crypto.randomUUID === 'function') {
            document.cookie = visitorCookie + '=' + window.crypto.randomUUID() + cookieOptions;
            if (cookie(cookieName) && cookie(visitorCookie)) recordVisit();
        }
    }

    rememberAcquisitionLanding();
    document.addEventListener('backflow:practice-complete', function () {
        var browserId = acquisitionEndpoint ? cookie(visitorCookie) : '';
        document.cookie = 'bfp_practice=portland' + (browserId ? '.' + browserId : '') + cookieOptions;
        if (browserId) recordVisit();
    });
    var guide = document.querySelector('[data-guide-slug]');
    var model = document.querySelector('[data-model-guide]');
    var referral = new URL(window.location.href).searchParams.get('ref');
    referral = referral && /^[a-z0-9-]{1,48}$/i.test(referral) ? referral : undefined;
    var group = productGuide ? 'product_guides' : guide ? 'decision_guides' : model ? 'model_guides' : path === '/backflow-preventer-repair-kits/' ? 'repair_kit_finder' : /^\/utilities\//.test(path) ? 'utility_records' : /^\/cities\//.test(path) ? 'city_pages' : /^\/states\//.test(path) ? 'state_pages' : /^\/providers\//.test(path) ? 'provider_directory' : /submit-backflow-report|notice-finder/.test(path) ? 'submission_routes' : path === '/' ? 'home' : 'support';
    function track(name, params) {
        if (typeof window.gtag !== 'function') return;
        window.gtag('event', name, Object.assign({content_group: group, page_path: path, referral_code: referral, transport_type: 'beacon'}, params || {}));
    }
    function destination(raw) {
        try {
            var url = new URL(raw, window.location.origin);
            if (!/^https?:$/.test(url.protocol)) return null;
            return {destination_host: url.hostname, destination_path: url.pathname};
        } catch (error) { return null; }
    }
    track('page_context', {guide_slug: guide ? guide.dataset.guideSlug : undefined, guide_type: guide ? guide.dataset.guideType : undefined, model_slug: model ? model.dataset.modelGuide : undefined});
    document.addEventListener('click', function (event) {
        var anchor = event.target.closest('a[href]');
        if (!anchor) {
            var custom = event.target.closest('[data-funnel-event]');
            if (custom && custom.tagName === 'BUTTON') track(custom.dataset.funnelEvent);
            return;
        }
        if (anchor.hasAttribute('data-practice-download') && anchor.protocol === 'blob:' && acquisitionEndpoint) {
            var browserId = cookie(visitorCookie);
            if (browserId && cookie('bfp_practice') === 'portland.' + browserId && cookie('bfp_practice_download') !== browserId) {
                document.cookie = 'bfp_practice_download=' + browserId + cookieOptions;
                recordVisit();
            }
        }
        if (anchor.dataset.funnelEvent) {
            track(anchor.dataset.funnelEvent, {role: anchor.dataset.shareRole, supplier: anchor.dataset.supplier});
            return;
        }
        var url;
        try { url = new URL(anchor.href, window.location.origin); } catch (error) { return; }
        var params = destination(url.href);
        if (!params) return;
        var internal = url.origin === window.location.origin;
        var kind = anchor.dataset.linkKind;
        if (kind === 'merchant') {
            track('merchant_outbound_click', Object.assign(params, {part_number: anchor.dataset.partNumber}));
        } else if (kind === 'manufacturer' || (!internal && /(^|\.)(watts\.com|zurn\.com)$/.test(url.hostname))) {
            track('manufacturer_source_click', params);
        } else if (kind === 'official' || (!internal && (/(^|\.)epa\.gov$/.test(url.hostname) || anchor.classList.contains('resource-item') || anchor.closest('.bv-evidence, .bv-source-ledger, .source-block') || /official/i.test(anchor.textContent)))) {
            track('official_source_click', params);
        } else if (internal && url.pathname === '/r/cta') {
            var target = destination(url.searchParams.get('next'));
            var ctaType = url.searchParams.get('ctaType');
            if (target) track(ctaType === 'authority-source' ? 'official_source_click' : ctaType === 'provider-website' ? 'provider_website_click' : 'reference_outbound_click', target);
        } else if (kind === 'provider') {
            track('provider_website_click', params);
        } else if (internal && /^\/(get-help\/?|leads\/new)$/.test(url.pathname)) {
            track('request_help_click', params);
        } else if (internal && /approved.*tester|official.*tester|find-a-tester/.test(url.pathname)) {
            track('tester_route_click', Object.assign(params, {route_type: /approved|official/.test(url.pathname) ? 'official' : 'directory'}));
        } else if (internal && /submit-backflow-report/.test(url.pathname)) {
            track('report_submission_route_click', params);
        } else if (internal && /^\/(utilities\/|notice-finder)/.test(url.pathname)) {
            track('official_route_click', params);
        } else if (!internal) {
            track('reference_outbound_click', params);
        }
    });
    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!(form instanceof HTMLFormElement)) return;
        var action = new URL(form.action, window.location.origin).pathname;
        if (action === '/leads') track('lead_form_attempt');
        if (action === '/notice-finder') track('notice_finder_search');
        if (form.dataset.reportSampleForm) track('report_sample_preview', {supplier: form.dataset.reportSampleForm});
    });
    // The server sets this one-request flash flag only after the record is saved.
    if (document.querySelector('[data-lead-saved="true"]')) track('lead_form_success');
}());
