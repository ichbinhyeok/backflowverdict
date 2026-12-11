@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace

@template.layouts.product(page = page, workspace = workspace, content = @`
    <section class="bp-wrap bp-hero">
        <div class="bp-intro">
            <h1>Backflow testing software for small contractors</h1>
            <p>Enter readings once. Sign the inspection, prepare the water supplier’s report, and invoice your customer from your phone.</p>
            <div class="bp-actions">
                <a class="button button--primary" href="${workspace + "/#signup"}">Create a free workspace</a>
                <a class="button button--secondary" href="/demo">Try a sample inspection</a>
            </div>
            <p class="bp-note">Free during beta. No card required.</p>
        </div>
        <div class="bp-hero-visual">
            <img class="bp-field-photo" src="/images/product/field-inspection.jpg" width="512" height="512" alt="Tester using a phone beside a backflow assembly" fetchpriority="high">
            <img class="bp-app-inset" src="/images/product/sample-inspection.png" width="390" height="844" alt="Sample backflow inspection open on a phone">
        </div>
    </section>
    <section class="bp-workflow">
        <div class="bp-wrap">
            <h2>Run a full day of backflow testing</h2>
            <ol class="bp-steps">
                <li><h3>Set up the visit</h3><p>Bring in your site list and group timed appointments and drop-in stops into one day.</p></li>
                <li><h3>Test and sign</h3><p>Open the right assembly, enter readings, and save your work on prepared visits when you’re offline.</p></li>
                <li><h3>Close out and come back</h3><p>Prepare supplier reports and customer invoices in batches. Track payment, open submissions, and which assemblies are due for another test.</p></li>
            </ol>
        </div>
    </section>
    <section class="bp-wrap bp-coverage">
        <div><h2>Start with your water supplier</h2><p>The beta includes report workflows for supported Oregon suppliers. <a href="https://www.portland.gov/water/backflow-prevention/testing-requirements-and-reports#submitting-test-reports">Portland Water Bureau accepts completed PDF reports by email.</a></p></div>
        <a class="button button--secondary" href="/submit-backflow-report">Find a report submission route</a>
    </section>
`)
