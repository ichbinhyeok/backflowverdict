@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String soloGuidePath
@param String retestGuidePath

@template.layouts.product(page = page, workspace = workspace, content = @`
    <section class="bp-wrap bp-pricing-page">
        <div class="bp-intro">
            <h1>Free during beta</h1>
            <p>Set up your company workspace and run a day of backflow work from your phone.</p>
            <div class="bp-actions">
                <a class="button button--primary" href="${workspace + "/#signup"}" data-funnel-event="workspace_signup_click">Create a free workspace</a>
                <a class="button button--secondary" href="/demo#sample-inspection">Try a sample inspection</a>
            </div>
            <p class="bp-note">No card required for signup.</p>
            <p class="bp-note"><a href="${soloGuidePath}">Compare prices for solo testers</a></p>
        </div>
        <section class="bp-price-details" aria-labelledby="price-includes">
            <p class="bp-price" aria-label="Zero dollars during beta">$0 <span>during beta</span></p>
            <h2 id="price-includes">Included in your workspace</h2>
            <dl class="bp-price-list">
                <div><dt>Schedule and inspect</dt><dd>Site import, daily stops, field readings, tester signatures.</dd></div>
                <div><dt>Prepare and send reports</dt><dd>Signed PDFs, supplier routes, and delivery status for direct sends.</dd></div>
                <div><dt>Bill and return</dt><dd>Customer invoices, payment records, and recurring test dates.</dd></div>
            </dl>
        </section>
    </section>
    <section class="bp-wrap bp-pricing-faq" aria-labelledby="pricing-faq">
        <h2 id="pricing-faq">Using the beta on real jobs</h2>
        <div class="bp-faq-list">
            <details><summary>Where can I file reports?</summary><p>Direct supplier email is available for Portland. The inspection’s submission screen shows the filing options for the selected water supplier.</p></details>
            <details><summary>Can I bring the sites I test today?</summary><p>Yes. Upload a CSV of your sites, customers, and assemblies. You can also export your workspace records.</p><a href="${retestGuidePath}">Get the sample assembly register</a></details>
            <details><summary>How many emails can I send?</summary><p>Each beta workspace can request up to 25 direct sends per day. You can download a draft when you want to send from your own email app.</p></details>
        </div>
    </section>
`)
