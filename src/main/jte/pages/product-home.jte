@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace

@template.layouts.product(page = page, workspace = workspace, content = @`
    <section class="bp-home-hero" aria-labelledby="product-hero-title">
        <div class="bp-wrap bp-home-hero-inner">
            <h1 id="product-hero-title">Backflow reports <span>built in the field.</span></h1>
            <p>Record a test, sign it, and get the report and invoice ready to send.</p>
            <div class="bp-actions">
                <a class="button button--primary" href="/demo#sample-inspection" aria-describedby="bp-sample-note">Make a sample report and invoice</a>
            </div>
            <div class="bp-home-choices">
                <p id="bp-sample-note" class="bp-note">No account needed for the sample.</p>
                <a href="${workspace + "/#signup"}">Start a real inspection</a>
            </div>
        </div>
        <div class="bp-home-image">
            <img src="/images/product/onsite-inspection.webp" width="2172" height="724"
                 alt="A backflow technician testing an assembly outside a commercial building"
                 fetchpriority="high">
        </div>
    </section>
`)
