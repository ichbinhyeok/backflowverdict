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
    const minPointSpacing = 8;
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
        const xScale = canvas.width / 1000;
        const yScale = canvas.height / 1000;
        for (const stroke of strokes) {
            const [startX, startY] = stroke[0];
            context.moveTo(startX * xScale, startY * yScale);
            // Use the same midpoint curves as PracticeSignature in the PDF.
            for (let i = 1; i < stroke.length - 1; i++) {
                const [x, y] = stroke[i];
                const [nextX, nextY] = stroke[i + 1];
                context.quadraticCurveTo(x * xScale, y * yScale, (x + nextX) * xScale / 2, (y + nextY) * yScale / 2);
            }
            const [endX, endY] = stroke.at(-1);
            context.lineTo(endX * xScale, endY * yScale);
        }
        context.stroke();
        clear.disabled = strokes.length === 0;
        hint.hidden = strokes.some(stroke => stroke.length > 1);
    }

    function pointAt(event, bounds) {
        const normalize = value => Math.max(0, Math.min(1000, Math.round(value * 1000)));
        return [
            normalize((event.clientX - bounds.left) / bounds.width),
            normalize((event.clientY - bounds.top) / bounds.height)
        ];
    }

    function extendStroke(event) {
        if (!drawing || event.pointerId !== drawing.pointerId || drawing.pointCount >= maxPoints) return;
        const eventSamples = event.getCoalescedEvents?.() || [];
        const samples = eventSamples.length ? eventSamples : [event];
        const bounds = canvas.getBoundingClientRect();
        const initialCount = drawing.pointCount;
        const spacing = event.type === 'pointerup' ? 1 : minPointSpacing;
        for (const sample of samples) {
            if (drawing.pointCount >= maxPoints) break;
            const point = pointAt(sample, bounds);
            const last = drawing.stroke.at(-1);
            if (Math.hypot(3 * (point[0] - last[0]), point[1] - last[1]) < spacing) continue;
            drawing.stroke.push(point);
            drawing.pointCount++;
        }
        if (drawing.pointCount !== initialCount) redraw();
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
        const stroke = [pointAt(event, canvas.getBoundingClientRect())];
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
            [[110, 753], [128, 680], [160, 530], [197, 338], [224, 215], [244, 176], [257, 211],
                [265, 329], [259, 489], [254, 659], [269, 705], [294, 650], [313, 600]],
            [[130, 538], [163, 508], [203, 485], [249, 487], [283, 515]],
            [[321, 698], [325, 695]],
            [[350, 766], [378, 670], [412, 476], [450, 253], [471, 174], [480, 236], [471, 379],
                [445, 594], [427, 738], [436, 781], [460, 688], [481, 533], [505, 312], [531, 204],
                [552, 180], [574, 229], [581, 302], [568, 386], [541, 448], [511, 461], [481, 433],
                [490, 484], [525, 568], [557, 646], [586, 679], [611, 667], [638, 602], [653, 539],
                [671, 506], [684, 542], [678, 600], [650, 638], [634, 623], [646, 683], [670, 693],
                [694, 649], [711, 577], [724, 549], [736, 570], [729, 621], [709, 650], [731, 682],
                [752, 661], [776, 581], [800, 533], [819, 536], [828, 580], [807, 649], [784, 670],
                [772, 642], [790, 558], [826, 487], [854, 407], [879, 270], [894, 201], [905, 242],
                [890, 357], [862, 487], [838, 604], [840, 659], [861, 671], [887, 632], [925, 573]],
            [[480, 831], [545, 797], [620, 773], [709, 756], [813, 735], [888, 700], [937, 660]]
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
