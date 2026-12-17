document.querySelectorAll('[data-document-practice]').forEach(function (practice) {
    'use strict';

    const form = practice.querySelector('form');
    const fieldset = form.querySelector('fieldset');
    const submit = form.querySelector('[data-generate-documents]');
    const canvas = form.querySelector('[data-signature-canvas]');
    const clear = form.querySelector('[data-signature-clear]');
    const example = form.querySelector('[data-signature-example]');
    const hint = practice.querySelector('[data-signature-hint]');
    const status = practice.querySelector('[data-document-status]');
    const result = practice.querySelector('[data-document-result]');
    const report = result.querySelector('[data-document-report]');
    const invoice = result.querySelector('[data-document-invoice]');
    const context = canvas.getContext('2d');
    const maxPoints = 800;
    const maxStrokes = 24;
    let strokes = [];
    let drawing = null;
    let urls = [];

    function discardDocuments() {
        urls.forEach(url => URL.revokeObjectURL(url));
        urls = [];
        report.removeAttribute('href');
        invoice.removeAttribute('href');
        result.hidden = true;
        status.textContent = '';
    }

    function redraw() {
        context.clearRect(0, 0, canvas.width, canvas.height);
        context.beginPath();
        context.strokeStyle = '#302235';
        context.lineWidth = 5;
        context.lineCap = 'round';
        context.lineJoin = 'round';
        for (const stroke of strokes) {
            const [x, y] = stroke[0];
            context.moveTo(x * canvas.width / 1000, y * canvas.height / 1000);
            for (let i = 1; i < stroke.length; i++) {
                context.lineTo(stroke[i][0] * canvas.width / 1000, stroke[i][1] * canvas.height / 1000);
            }
        }
        context.stroke();
        clear.disabled = strokes.length === 0;
        hint.hidden = strokes.some(stroke => stroke.length > 1);
    }

    function pointAt(event) {
        const bounds = canvas.getBoundingClientRect();
        const normalize = value => Math.max(0, Math.min(1000, Math.round(value * 1000)));
        return [
            normalize((event.clientX - bounds.left) / bounds.width),
            normalize((event.clientY - bounds.top) / bounds.height)
        ];
    }

    function extendStroke(event) {
        if (!drawing || event.pointerId !== drawing.pointerId || drawing.pointCount >= maxPoints) return;
        const point = pointAt(event);
        const last = drawing.stroke.at(-1);
        if (point[0] === last[0] && point[1] === last[1]) return;
        drawing.stroke.push(point);
        drawing.pointCount++;
        redraw();
    }

    function finishStroke(event) {
        if (!drawing || event.pointerId !== drawing.pointerId) return;
        if (drawing.stroke.length === 1) strokes.pop();
        drawing = null;
        redraw();
    }

    function toPdf(encoded) {
        const bytes = atob(encoded);
        if (!bytes.startsWith('%PDF-')) throw new Error('PDF unavailable');
        return new Blob([Uint8Array.from(bytes, character => character.charCodeAt(0))], {type: 'application/pdf'});
    }

    canvas.addEventListener('pointerdown', event => {
        if (event.button !== 0 || drawing || fieldset.disabled) return;
        const pointCount = strokes.reduce((sum, stroke) => sum + stroke.length, 0);
        if (strokes.length >= maxStrokes || pointCount + 2 > maxPoints) {
            status.textContent = 'Clear the pad to draw a new signature.';
            return;
        }
        const stroke = [pointAt(event)];
        discardDocuments();
        strokes.push(stroke);
        drawing = {pointerId: event.pointerId, stroke, pointCount: pointCount + 1};
        canvas.setPointerCapture(event.pointerId);
    });
    canvas.addEventListener('pointermove', extendStroke);
    canvas.addEventListener('pointerup', event => {
        extendStroke(event);
        finishStroke(event);
    });
    canvas.addEventListener('pointercancel', finishStroke);
    canvas.addEventListener('lostpointercapture', finishStroke);
    clear.addEventListener('click', () => {
        strokes = [];
        drawing = null;
        discardDocuments();
        redraw();
    });
    example.addEventListener('click', () => {
        strokes = [
            [[100, 750], [205, 270], [240, 700], [300, 520], [390, 720], [460, 440],
                [515, 640], [585, 330], [560, 660], [655, 540], [718, 610], [815, 470]],
            [[146, 620], [250, 505], [340, 495]]
        ];
        drawing = null;
        discardDocuments();
        redraw();
    });

    form.addEventListener('input', discardDocuments);
    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (fieldset.disabled || drawing || !form.reportValidity()) return;
        if (!strokes.length) {
            status.textContent = 'Draw a signature or use the sample signature.';
            return;
        }
        discardDocuments();
        const fields = new FormData(form);
        const check1 = Number(fields.get('check1')).toFixed(1);
        const check2 = Number(fields.get('check2')).toFixed(1);
        const body = new URLSearchParams({check1, check2, signature: JSON.stringify(strokes)});
        fieldset.disabled = true;
        status.textContent = 'Preparing your report and invoice…';
        try {
            const response = await fetch(form.action, {method: 'POST', body, headers: {Accept: 'application/json'}});
            if (!response.ok) throw new Error('Practice documents unavailable');
            const documents = await response.json();
            const pdfs = [toPdf(documents.reportPdf), toPdf(documents.invoicePdf)];
            urls = pdfs.map(pdf => URL.createObjectURL(pdf));
            [report.href, invoice.href] = urls;
            result.querySelector('[data-document-readings]').textContent = 'Readings ' + check1 + ' and ' + check2 + ' psid';
            status.textContent = '';
            result.hidden = false;
            result.focus({preventScroll: true});
            result.scrollIntoView({block: 'start'});
            document.dispatchEvent(new Event('backflow:practice-complete'));
            if (typeof window.gtag === 'function') {
                window.gtag('event', 'report_sample_completed', {supplier: 'portland', page_path: location.pathname, invoice_included: true});
            }
        } catch (error) {
            status.textContent = 'The PDFs could not be prepared. Check the readings and signature, then try again.';
        } finally {
            fieldset.disabled = false;
        }
    });
    submit.disabled = false;
});
