@param String workspace
@param String practicePath
@param String practiceVisitFee
@param String sampleSignature

<section class="bp-practice bp-document-practice" id="sample-inspection" aria-labelledby="sample-inspection-title" data-document-practice>
    <div class="bp-practice-intro">
        <div>
            <h2 id="sample-inspection-title">Try a sample inspection</h2>
            <p>Enter two readings and draw the tester’s signature. Get a Portland report and a customer invoice without creating an account.</p>
        </div>
        <dl class="bp-practice-device">
            <div><dt>Sample site</dt><dd>Alder Plaza</dd></div>
            <div><dt>Assembly</dt><dd>DCVA · DEMO-101</dd></div>
            <div><dt>Visit fee</dt><dd>${practiceVisitFee}</dd></div>
        </dl>
    </div>
    <form class="bp-practice-form bp-document-form" method="post" action="${practicePath}" data-report-sample-form="portland">
        <fieldset>
            <legend>Field readings</legend>
            <div class="bp-practice-readings">
                <label for="practice-check1">Check valve 1 (psid)
                    <input id="practice-check1" name="check1" type="number" inputmode="decimal" min="0" max="99.9" step="0.1" value="2.1" required>
                </label>
                <label for="practice-check2">Check valve 2 (psid)
                    <input id="practice-check2" name="check2" type="number" inputmode="decimal" min="0" max="99.9" step="0.1" value="2.3" required>
                </label>
            </div>
            <div class="bp-practice-signature">
                <div class="bp-practice-signature-label">
                    <strong id="practice-signature-label">Tester signature</strong>
                    <button class="bp-practice-text-button" type="button" data-signature-clear disabled>Clear</button>
                </div>
                <div class="bp-practice-signature-pad">
                    <canvas width="900" height="300" aria-labelledby="practice-signature-label" aria-describedby="practice-signature-help" data-signature-canvas></canvas>
                    <span class="bp-practice-signature-hint" aria-hidden="true" data-signature-hint>Sign here</span>
                </div>
                <div class="bp-practice-signature-label">
                    <p id="practice-signature-help">Draw with your finger or mouse.</p>
                    <button class="bp-practice-text-button" type="button" data-signature-example data-signature-strokes="${sampleSignature}">Use a sample signature</button>
                </div>
            </div>
            <button class="button button--primary" type="submit" data-generate-documents disabled>Generate both PDFs</button>
        </fieldset>
        <p class="bp-practice-status" data-document-status role="status"></p>
    </form>
    <noscript><p class="bp-practice-note">Enable JavaScript to draw a signature and generate the PDFs.</p></noscript>

    <div class="bp-document-result" data-document-result hidden tabindex="-1" aria-labelledby="practice-documents-title">
        <h3 id="practice-documents-title">Your sample PDFs are ready</h3>
        <p data-document-readings></p>
        <div class="bp-document-downloads">
            <a data-document-report data-practice-download data-funnel-event="report_sample_report_download" data-supplier="portland" download="backflowpath-portland-sample-report.pdf"><strong>Download report PDF</strong><span>PNWS-AWWA form with your readings and signature</span></a>
            <a data-document-invoice data-practice-download data-funnel-event="report_sample_invoice_download" data-supplier="portland" download="backflowpath-sample-invoice.pdf"><strong>Download invoice PDF</strong><span>Customer invoice for the same visit</span></a>
        </div>
        <p class="bp-practice-note">Both PDFs contain fictional job details and are marked for practice.</p>
        <a class="button button--primary" href="${workspace + "/#signup/start-test"}" data-funnel-event="workspace_signup_click" data-supplier="portland">Start a real inspection</a>
    </div>
</section>
