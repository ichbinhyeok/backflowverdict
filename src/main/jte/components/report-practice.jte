@import owner.backflow.web.OregonReportGuide
@param OregonReportGuide guide
@param String workspace
@param String signupPath = "/#signup"

<section class="bp-practice" id="sample-inspection" aria-labelledby="sample-inspection-title" data-inspection-practice>
    <div class="bp-practice-intro">
        <div>
            <p class="bp-practice-location">${guide.city()} <span>Practice workspace</span></p>
            <h2 id="sample-inspection-title">Complete a sample inspection</h2>
            <p>Record two readings and sign a practice report for ${guide.supplier()}. Use the prefilled readings or try your own.</p>
        </div>
        <dl class="bp-practice-device">
            <div><dt>Property</dt><dd>Alder Plaza</dd></div>
            <div><dt>Assembly</dt><dd>DCVA · DEMO-101</dd></div>
            <div><dt>Location</dt><dd>Pump room</dd></div>
        </dl>
    </div>
    <form class="bp-practice-form" method="get" action="${guide.samplePath()}" target="_blank" data-report-sample-form="${guide.slug()}">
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
            <label class="bp-practice-sign"><input type="checkbox" name="signed" value="true" required> Use the fictional tester's sample signature</label>
            <button class="button button--primary" type="submit">Create sample report</button>
        </fieldset>
        <p class="bp-practice-status" data-practice-status role="status"></p>
    </form>
    <div class="bp-practice-result" data-practice-result hidden tabindex="-1" aria-labelledby="practice-report-title">
        <div class="bp-report-preview">
            <div class="bp-paper-icon" aria-hidden="true">PDF</div>
            <div>
                <h3 id="practice-report-title">Sample report ready</h3>
                <p data-practice-readings></p>
                <p>PNWS-AWWA form with a practice signature and training watermark.</p>
                <a data-practice-pdf target="_blank" rel="noopener">View sample PDF</a>
            </div>
        </div>
        <div class="bp-practice-next">
            <h3>Run your first job</h3>
            <p>Use BackflowPath to save your sites, sign reports, and send the customer’s invoice.</p>
            <a class="button button--primary" href="${workspace + signupPath}" data-funnel-event="workspace_signup_click" data-supplier="${guide.slug()}">Create a free workspace</a>
            <p class="bp-practice-note">Free during beta. No card required.</p>
        </div>
    </div>
    <noscript><p class="bp-practice-note"><a href="${workspace + signupPath}">Create a free workspace</a> after opening the training PDF.</p></noscript>
</section>
