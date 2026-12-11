@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace

@template.layouts.product(page = page, workspace = workspace, content = @`
    <section class="bp-wrap bp-demo-page">
        <div class="bp-intro">
            <h1>Try a sample backflow inspection</h1>
            <p>Open Alder Plaza, a sample property with three assemblies. Use the sample data to see how a visit goes from reading to report.</p>
            <div class="bp-actions">
                <a class="button button--primary" href="${workspace + "/#demo"}">Preview the sample visit</a>
                <a class="button button--secondary" href="${workspace + "/#signup"}">Create a free workspace</a>
            </div>
            <p class="bp-note">The sample uses fictional records. No account or card required.</p>
            <ol class="bp-demo-steps">
                <li>Open <strong>Pump room</strong> to enter readings and sign a test.</li>
                <li>Choose <strong>Office view</strong> to review a signed report.</li>
                <li>Preview the supplier PDF and customer documents, then open <strong>Day closeout</strong> to see where submissions and invoices are tracked.</li>
            </ol>
        </div>
        <figure class="bp-demo-visual">
            <img src="/images/product/sample-inspection.png" width="390" height="844" alt="Field readings screen for the Alder Plaza sample visit">
        </figure>
    </section>
`)
