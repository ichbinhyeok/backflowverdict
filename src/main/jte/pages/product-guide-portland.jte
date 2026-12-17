@import owner.backflow.web.OregonReportGuide
@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param OregonReportGuide guide
@param String practicePath
@param String practiceVisitFee
@param String soloGuidePath
@param String sampleSignature

@template.layouts.product(page = page, workspace = workspace, documentPractice = true, darkHeader = true, content = @`
    <article>
        <header class="bp-guide-hero">
            <div class="bp-wrap bp-guide-opening bp-guide-opening--files">
                <div>
                    <a class="bp-guide-back" href="/blog">← All guides</a>
                    <h1>Portland backflow test report form and example</h1>
                    <p>Get the blank PNWS-AWWA form or make a signed practice report and customer invoice without creating an account.</p>
                    <div class="bp-actions">
                        <a class="button button--primary" href="#sample-inspection" data-funnel-event="report_practice_open" data-supplier="portland">Try the report and invoice</a>
                        <a class="bp-guide-jump" href="${workspace + "/#signup/start-test"}" data-funnel-event="workspace_signup_click" data-supplier="portland">Start a real inspection</a>
                    </div>
                </div>
                <div class="bp-guide-files" aria-label="Report documents">
                    <a href="https://www.pnws-awwa.org/uploads/images/products/Pacific%20NW%20Section%20121347%20P1%20Backflow%20Report%20FORM.pdf" data-link-kind="official">
                        <div><strong>Blank PNWS-AWWA form</strong><span>Download the original from PNWS-AWWA</span></div>
                        <span class="bp-guide-file-type" aria-hidden="true">PDF ↗</span>
                    </a>
                    <a href="${guide.samplePath() + "?check1=2.1&check2=2.3&signed=true"}" target="_blank" rel="noopener" data-funnel-event="report_example_open" data-supplier="portland">
                        <div><strong>Signed report example</strong><span>Filled-in Portland practice report</span></div>
                        <span class="bp-guide-file-type" aria-hidden="true">PDF ↗</span>
                    </a>
                </div>
            </div>
        </header>

        <div class="bp-guide-facts">
            <dl class="bp-wrap">
                <div><dt>Water supplier</dt><dd>Portland Water Bureau</dd></div>
                <div><dt>Completed PDF by email</dt><dd><a href="${"mailto:" + guide.email()}">${guide.email()}</a></dd></div>
                <div><dt>Filing deadline</dt><dd>${guide.deadline()}</dd></div>
            </dl>
        </div>

        <div class="bp-wrap bp-guide-practice bp-document-practice-wrap">
            @template.components.document-practice(workspace = workspace, practicePath = practicePath, practiceVisitFee = practiceVisitFee, sampleSignature = sampleSignature)
        </div>

        <div class="bp-wrap bp-guide-reading">
            <nav class="bp-guide-toc" aria-label="On this page">
                <strong>On this page</strong>
                <a href="#fill-out-the-form">Fill out the form</a>
                <a href="#where-to-file">Send the report</a>
                <a href="#sample-inspection">Try a sample inspection</a>
            </nav>
            <div class="bp-guide-copy">
                <section id="fill-out-the-form">
                    <h2>Fill out the form</h2>
                    <p>The <a href="https://www.oregon.gov/oha/ph/HealthyEnvironments/DrinkingWater/CrossConnection/Certification/Pages/certification.aspx" data-link-kind="official">Oregon Health Authority</a> links to the PNWS-AWWA report in its tester resources.</p>
                    <dl class="bp-price-list bp-guide-field-list">
                        <div><dt>Property and service address</dt><dd>Use the property name from the notice. The address where the assembly sits goes in <strong>Preventer address</strong>.</dd></div>
                        <div><dt>Assembly serial number and location</dt><dd>Match the notice to the unit you tested. Record the serial number, location, manufacturer, model, size, and assembly type.</dd></div>
                        <div><dt>Test, gauge, and signature</dt><dd>Use the results column for the assembly type you tested. Enter the gauge details, last calibration date, and your tester certification details, then sign.</dd></div>
                    </dl>
                    <h3>Missing sticker or wrong serial number?</h3>
                    <p>Portland accepts the assembly details in place of a missing sticker. If the notice has an error, <a href="https://www.portland.gov/water/backflow-prevention/testing-requirements-and-reports#incorrect-stickers" data-link-kind="official">ask the Bureau to check its record</a> before filing.</p>
                </section>
                <section id="where-to-file">
                    <h2>Send the report</h2>
                    <p>Oregon-certified testers can send a completed PDF to the Portland Water Bureau email above. Check the supplier on the notice first. Routine tests for Tualatin Valley Water District use <a href="https://www.tvwd.org/1227/For-Certified-Testers" data-link-kind="official">FormLink</a>.</p>
                    <h3>Before you send the PDF</h3>
                    <ol class="bp-guide-checklist">
                        <li>Check the service address, assembly serial number, and test date against the job.</li>
                        <li>Open the completed PDF and check that the readings, tester certificate number, gauge information, and signature are visible.</li>
                        <li>Keep the signed PDF and the sent message so you can follow up with the same identifiers.</li>
                    </ol>
                    <h3>Sending a paper report?</h3>
                    <address>
                        ${guide.supplier()}<br>
                        @for (var line : guide.mailingAddress())
                            ${line}<br>
                        @endfor
                    </address>
                    <h3>Need to confirm it was recorded?</h3>
                    <p>Contact Portland Water Bureau at <a href="tel:+15038233256">503-823-3256</a> with the service address, assembly serial number, and test date. <a href="${guide.sourceUrl()}" data-link-kind="official">Read the official filing instructions.</a></p>
                    <p class="bp-note">Filing instructions checked <time datetime="2026-12-18">December 18, 2026</time>.</p>
                </section>
            </div>
        </div>

        <section class="bp-wrap bp-last-call">
            <div>
                <h2>Choosing software for your own route?</h2>
                <p>See which apps fit a solo shop and what each option can do when the utility requires its own submission portal.</p>
            </div>
            <a class="button button--secondary" href="${soloGuidePath}">Compare backflow software</a>
        </section>
    </article>
`)
