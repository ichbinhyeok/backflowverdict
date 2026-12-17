@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String portlandGuidePath
@param String sampleReportPath
@param String sampleInvoicePath
@param String retestGuidePath

@template.layouts.product(page = page, workspace = workspace, darkHeader = true, content = @`
    <article>
        <header class="bp-guide-hero">
            <div class="bp-wrap bp-guide-opening">
                <a class="bp-guide-back" href="/blog">← All guides</a>
                <h1>Backflow testing software for solo testers</h1>
                <p>See what a one-person shop pays at 10 and 30 tests a month and how to get the report to each water supplier.</p>
                <div class="bp-actions">
                    <a class="button button--primary" href="/demo#sample-inspection" data-funnel-event="report_practice_open" data-supplier="portland">Make a sample report and invoice</a>
                    <a class="bp-guide-jump" href="#monthly-cost">See monthly costs</a>
                </div>
            </div>
        </header>

        <div class="bp-wrap bp-guide-reading">
            <nav class="bp-guide-toc" aria-label="On this page">
                <strong>On this page</strong>
                <a href="#monthly-cost">Monthly cost</a>
                <a href="#compare-apps">How each app fits</a>
                <a href="#portland-area-filing">Portland-area filing</a>
                <a href="#try-a-visit">Try a visit</a>
            </nav>
            <div class="bp-guide-copy">
                <section id="monthly-cost">
                    <h2>What 10 or 30 tests cost per month</h2>
                    <p>Monthly software cost in US dollars for one tester, before taxes or any separate filing and payment fees.</p>
                    <table class="bp-guide-table bp-guide-cost-table" aria-label="Monthly software cost by test volume">
                        <thead>
                            <tr><th scope="col">App and plan</th><th scope="col">10 tests</th><th scope="col">30 tests</th></tr>
                        </thead>
                        <tbody>
                            <tr><th scope="row">BackflowPath beta</th><td>$0</td><td>$0</td></tr>
                            <tr><th scope="row">Syncta Per Test</th><td>$49.75</td><td>$148.75</td></tr>
                            <tr><th scope="row">Syncta Per Tester</th><td>$99</td><td>$99</td></tr>
                            <tr><th scope="row">Backflow Base monthly</th><td>$50</td><td>$50</td></tr>
                        </tbody>
                    </table>
                    <p class="bp-note">Syncta Per Test charges a $25 minimum plus $4.95 for each test after the first five. The vendor lists Per Tester at $99 per month with annual billing and offers a monthly option. Backflow Base also offers a $500 annual plan. <a href="https://help.syncta.com/en/articles/2842141-syncta-s-plans">Syncta plans</a> · <a href="https://backflowbase.com/">Backflow Base pricing</a> · <a href="/pricing">BackflowPath beta</a></p>
                    <p class="bp-note">Published by BackflowPath. Prices and water supplier instructions checked <time datetime="2026-12-18">December 18, 2026</time>.</p>
                </section>

                <section id="compare-apps">
                    <h2>Which app fits the way you file?</h2>
                    <dl class="bp-price-list bp-guide-field-list">
                        <div>
                            <dt>BackflowPath</dt>
                            <dd>Enter the readings once to prepare a signed report and a customer invoice. Reuse the assembly record for the next visit. In Portland, you can send the report by email after checking the supplier.</dd>
                        </div>
                        <div>
                            <dt>Syncta</dt>
                            <dd>Offers electronic submission for supported suppliers, routing, invoicing, and a customer portal. Check your supplier’s submission setup if you depend on its portal. <a href="https://help.syncta.com/en/articles/3715728-testing-backflow-assemblies-in-the-submission-portal">How Syncta’s supplier portal works</a></dd>
                        </div>
                        <div>
                            <dt>Backflow Base</dt>
                            <dd>Combines booking, billing, and recurring customer reminders. The vendor says it emails reports to suppliers that accept email and points testers to the supplier’s portal elsewhere. <a href="https://backflowbase.com/">Backflow Base features</a></dd>
                        </div>
                    </dl>
                </section>

                <section id="portland-area-filing">
                    <h2>Where to file around Portland, Oregon</h2>
                    <p>Use the water supplier shown on the test notice. One route can have both email and portal jobs.</p>
                    <table class="bp-guide-table" aria-label="Portland-area backflow report filing routes">
                        <thead><tr><th scope="col">Water supplier</th><th scope="col">Routine report route</th></tr></thead>
                        <tbody>
                            <tr>
                                <th scope="row">Portland Water Bureau</th>
                                <td>Email a completed PDF or mail a paper report within 10 business days. Use BackflowPath’s email option or download the PDF. <a href="https://www.portland.gov/water/backflow-prevention/testing-requirements-and-reports#Submitting-test-reports" data-link-kind="official">Bureau instructions</a></td>
                            </tr>
                            <tr>
                                <th scope="row">City of Lake Oswego</th>
                                <td>Email or mail the completed report. Download the report from BackflowPath and use the city’s filing channel. <a href="https://www.ci.oswego.or.us/publicworks/backflow-and-cross-connection-control-program" data-link-kind="official">City instructions</a></td>
                            </tr>
                            <tr>
                                <th scope="row">Tualatin Valley Water District</th>
                                <td>File routine tests in FormLink within 10 business days. TVWD gives a separate email instruction for a newly installed assembly. <a href="https://www.tvwd.org/1227/For-Certified-Testers" data-link-kind="official">TVWD tester instructions</a></td>
                            </tr>
                            <tr>
                                <th scope="row">Oregon City Public Works</th>
                                <td>File reports for existing assemblies in EcosConnect. Use the city’s instructions for new assemblies. <a href="https://www.orcity.org/DocumentCenter/View/5682/Information-for-Testers-PDF" data-link-kind="official">Oregon City tester instructions</a></td>
                            </tr>
                        </tbody>
                    </table>
                    <p>For portal jobs, you can keep the inspection and customer invoice in BackflowPath and file through the required portal separately.</p>
                </section>

                <section id="try-a-visit">
                    <h2>Check the files from one visit</h2>
                    <p>The two files below come from the same fictional double check assembly at Alder Plaza, serial DEMO-101. The signed report carries readings of 2.1 and 2.3 psid. The invoice carries the same site and assembly. Change the readings and draw your own signature in the practice.</p>
                    <ul class="bp-guide-toc bp-guide-example-links" aria-label="Practice PDF examples">
                        <li><a href="${sampleReportPath}" target="_blank" rel="noopener">Open the sample report PDF</a></li>
                        <li><a href="${sampleInvoicePath}" target="_blank" rel="noopener">Open the sample invoice PDF</a></li>
                    </ul>
                    <div class="bp-actions">
                        <a class="button button--primary" href="/demo#sample-inspection" data-funnel-event="report_practice_open" data-supplier="portland">Try one visit without signing up</a>
                        <a class="button button--secondary" href="${workspace + "/#signup/start-test"}" data-funnel-event="workspace_signup_click">Start a real inspection</a>
                    </div>
                    <p><a href="${portlandGuidePath}">Read the Portland form and filing guide</a></p>
                    <p><a href="${retestGuidePath}">Download the annual test tracking spreadsheet</a></p>
                </section>
            </div>
        </div>
    </article>
`)
