@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String portlandGuidePath
@param String sampleReportPath
@param String sampleInvoicePath

@template.layouts.product(page = page, workspace = workspace, darkHeader = true, content = @`
    <article>
        <header class="bp-guide-hero">
            <div class="bp-wrap bp-guide-opening">
                <a class="bp-guide-back" href="/blog">← All guides</a>
                <h1>Backflow testing software for solo testers</h1>
                <p>Compare how three apps handle a field report, customer invoice, and the water supplier’s filing route.</p>
                <div class="bp-actions">
                    <a class="button button--primary" href="${portlandGuidePath + "#sample-inspection"}">Make a sample report and invoice</a>
                </div>
            </div>
        </header>

        <div class="bp-wrap bp-guide-reading">
            <nav class="bp-guide-toc" aria-label="On this page">
                <strong>On this page</strong>
                <a href="#compare-apps">Compare apps</a>
                <a href="#portland-area-filing">Portland-area filing</a>
                <a href="#try-a-visit">Try a visit</a>
            </nav>
            <div class="bp-guide-copy">
                <section id="compare-apps">
                    <h2>Compare apps for a one-person shop</h2>
                    <p>Start with the suppliers on your route. Check which ones accept an emailed PDF, which require a portal, and how you’ll invoice the customer after the test.</p>
                    <p class="bp-note">Published by BackflowPath. Vendor prices and filing sources checked December 18, 2026.</p>
                    <dl class="bp-price-list bp-guide-field-list">
                        <div>
                            <dt>BackflowPath</dt>
                            <dd>Record and sign the inspection, prepare the report and invoice, and reuse assembly details next time. Direct supplier email is available for Portland. <strong>Free during beta.</strong> <a href="/pricing">Beta price and filing coverage</a>.</dd>
                        </div>
                        <div>
                            <dt>Syncta</dt>
                            <dd>Offers electronic submission for supported suppliers, routing, invoicing, and a customer portal. Its Per Test plan has a <strong>$25 monthly minimum</strong> that includes five tests, then charges $4.95 per additional test. <a href="https://help.syncta.com/en/articles/2842141-syncta-s-plans">Syncta’s published plans</a>.</dd>
                        </div>
                        <div>
                            <dt>Backflow Base</dt>
                            <dd>Combines booking, billing, and recurring customer reminders. It describes email submission for districts that accept email and shows which portal to use elsewhere. <strong>$50 a month or $500 a year per company</strong> after its trial. <a href="https://backflowbase.com/">Backflow Base features and pricing</a>.</dd>
                        </div>
                    </dl>
                </section>

                <section id="portland-area-filing">
                    <h2>How filing works around Portland</h2>
                    <dl class="bp-price-list bp-guide-field-list">
                        <div>
                            <dt>Portland Water Bureau</dt>
                            <dd>A certified tester can email the completed PDF within 10 business days. BackflowPath supports preparing the report and sending it by email after you confirm the supplier. Contact the bureau to verify that the test was recorded. <a href="https://www.portland.gov/water/backflow-prevention/testing-requirements-and-reports#Submitting-test-reports">Portland’s filing instructions</a>.</dd>
                        </div>
                        <div>
                            <dt>City of Lake Oswego</dt>
                            <dd>The city accepts test reports by email or mail. Prepare and download your report in BackflowPath and file it through the city’s listed channel. <a href="https://www.ci.oswego.or.us/publicworks/backflow-and-cross-connection-control-program">Lake Oswego’s filing instructions</a>.</dd>
                        </div>
                        <div>
                            <dt>Tualatin Valley Water District</dt>
                            <dd>File routine tests in FormLink. BackflowPath can hold the job record and customer invoice, and you enter the required results in FormLink separately. TVWD publishes a separate email step for new assemblies. <a href="https://www.tvwd.org/1227/For-Certified-Testers">TVWD’s tester instructions</a>.</dd>
                        </div>
                    </dl>
                </section>

                <section id="try-a-visit">
                    <h2>Try the paperwork for one visit</h2>
                    <p>Use the fictional Portland job to enter two readings and draw a signature. Download the signed PNWS-AWWA report and customer invoice from the same inspection, then use the free beta for your first real job.</p>
                    <ul class="bp-guide-toc bp-guide-example-links" aria-label="Practice PDF examples">
                        <li><a href="${sampleReportPath}" target="_blank" rel="noopener">Open the sample report PDF</a></li>
                        <li><a href="${sampleInvoicePath}" target="_blank" rel="noopener">Open the sample invoice PDF</a></li>
                    </ul>
                    <div class="bp-actions">
                        <a class="button button--primary" href="${portlandGuidePath + "#sample-inspection"}">Try one visit without signing up</a>
                        <a class="button button--secondary" href="${workspace + "/#signup/start-test"}" data-funnel-event="workspace_signup_click">Start a real inspection</a>
                    </div>
                </section>
            </div>
        </div>
    </article>
`)
