document.querySelectorAll('[data-inspection-practice]').forEach(function (practice) {
    'use strict';
    const form = practice.querySelector('form');
    const button = form.querySelector('button[type=submit]');
    const status = practice.querySelector('[data-practice-status]');
    const result = practice.querySelector('[data-practice-result]');
    const preview = result.querySelector('[data-practice-pdf]');
    const readings = result.querySelector('[data-practice-readings]');
    let objectUrl;

    function discardPreview() {
        if (objectUrl) URL.revokeObjectURL(objectUrl);
        objectUrl = undefined;
        preview.removeAttribute('href');
        result.hidden = true;
    }

    form.addEventListener('input', discardPreview);
    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        if (!form.reportValidity() || button.disabled) return;
        discardPreview();

        const inputs = new FormData(form);
        const check1 = Number(inputs.get('check1')).toFixed(1);
        const check2 = Number(inputs.get('check2')).toFixed(1);
        const url = new URL(form.action);
        url.search = new URLSearchParams({check1, check2, signed: 'true'}).toString();
        const fieldset = form.querySelector('fieldset');
        fieldset.disabled = true;
        status.textContent = 'Preparing your training PDF…';

        try {
            const response = await fetch(url, {headers: {Accept: 'application/pdf'}});
            const pdf = await response.blob();
            if (!response.ok || pdf.type !== 'application/pdf' || !pdf.size) throw new Error('PDF unavailable');

            objectUrl = URL.createObjectURL(pdf);
            preview.href = objectUrl;
            readings.textContent = 'Readings ' + check1 + ' and ' + check2 + ' psid';
            result.hidden = false;
            status.textContent = '';
            result.focus({preventScroll: true});
            result.scrollIntoView({block: 'start'});

            const supplier = form.dataset.reportSampleForm;
            document.cookie = 'bfp_practice=' + encodeURIComponent(supplier) +
                '; Path=/; Max-Age=2592000; SameSite=Lax' + (location.protocol === 'https:' ? '; Secure' : '');
            if (typeof window.gtag === 'function') {
                window.gtag('event', 'report_sample_completed', {supplier, page_path: location.pathname});
            }
        } catch (error) {
            status.textContent = 'The sample report could not load. Try again to prepare the PDF.';
        } finally {
            fieldset.disabled = false;
        }
    });
});
