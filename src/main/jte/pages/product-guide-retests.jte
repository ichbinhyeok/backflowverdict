@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String sampleCsvPath

@template.layouts.product(page = page, workspace = workspace, darkHeader = true, content = @`
    <article>
        <header class="bp-guide-hero">
            <div class="bp-wrap bp-guide-opening">
                <a class="bp-guide-back" href="/blog">← All guides</a>
                <h1>Backflow test tracking spreadsheet</h1>
                <p>Start an assembly register with one row per device. See which tests are coming up and use the same assembly record when you return.</p>
                <div class="bp-actions">
                    <a class="button button--primary" href="${sampleCsvPath}" download="backflow-assembly-tracker-sample.csv" data-funnel-event="retest_csv_download">Download the sample CSV</a>
                    <a class="bp-guide-jump" href="#use-the-workspace">Import into BackflowPath</a>
                </div>
            </div>
        </header>
        <div class="bp-wrap bp-guide-reading">
            <nav class="bp-guide-toc" aria-label="On this page">
                <strong>On this page</strong>
                <a href="#track-your-assemblies">Assembly register</a>
                <a href="#use-the-workspace">Import and schedule</a>
                <a href="#after-the-test">After the test</a>
            </nav>
            <div class="bp-guide-copy">
                <section id="track-your-assemblies">
                    <h2>What to track for each assembly</h2>
                    <p>Keep each serial number on its own row, even when two devices serve the same property. Use the due date on the supplier’s notice or record.</p>
                    <table class="bp-guide-table" aria-label="Backflow assembly register columns">
                        <thead><tr><th scope="col">Columns</th><th scope="col">What to enter</th></tr></thead>
                        <tbody>
                            <tr><th scope="row">Customer, site and address</th><td>Who books or pays for the test and where the work takes place.</td></tr>
                            <tr><th scope="row">Utility</th><td>The water supplier for that service address. A city name alone can describe multiple suppliers.</td></tr>
                            <tr><th scope="row">Serial, type and location</th><td>The information you need to find the same assembly and pull up its record at the next visit.</td></tr>
                            <tr><th scope="row">Due date and frequency</th><td>Use YYYY-MM-DD for <code>due</code> and months for <code>frequency_months</code>. Verify the applicable schedule with the supplier.</td></tr>
                            <tr><th scope="row">Contact email</th><td>The person your business should contact when the test is coming due.</td></tr>
                        </tbody>
                    </table>
                    <p>The sample file contains three fictional assemblies and opens in Excel or Google Sheets. Replace the example rows with your own records before importing.</p>
                </section>
                <section id="use-the-workspace">
                    <h2>Bring upcoming tests into your schedule</h2>
                    <ol class="bp-guide-checklist">
                        <li>Open the Site book and import the CSV. Preview the customers, sites, and assemblies before saving.</li>
                        <li>Open Upcoming tests and filter the due dates you want to work next.</li>
                        <li>Schedule the selected assemblies or open Start a test and look up the existing serial number when you arrive.</li>
                    </ol>
                    <div class="bp-actions">
                        <a class="button button--primary" href="${workspace + "/#signup"}" data-funnel-event="workspace_signup_click">Create a free workspace</a>
                    </div>
                </section>
                <section id="after-the-test">
                    <h2>Keep the next visit tied to the same serial number</h2>
                    <p>When you approve a passing report, the assembly keeps its issued report and moves to its next test date. Use Upcoming tests to review the next round. Keep prior signed PDFs with the assembly when moving your records.</p>
                    <a href="/demo#sample-inspection" data-funnel-event="report_practice_open" data-supplier="portland">Try the report and invoice for one visit</a>
                </section>
            </div>
        </div>
    </article>
`)
