@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace

@template.layouts.product(page = page, workspace = workspace, content = @`
    <section class="bp-wrap bp-pricing-page">
        <div class="bp-intro">
            <h1>Free during beta</h1>
            <p>Set up a company workspace and run your inspections at no cost during the beta.</p>
            <div class="bp-actions">
                <a class="button button--primary" href="${workspace + "/#signup"}">Create a free workspace</a>
                <a class="button button--secondary" href="/demo">Try a sample inspection</a>
            </div>
            <p class="bp-note">No card required for signup.</p>
        </div>
        <section class="bp-price-details" aria-labelledby="price-includes">
            <p class="bp-price" aria-label="Zero dollars during beta">$0</p>
            <h2 id="price-includes">Included in the beta</h2>
            <ul>
                <li>Site, customer, and assembly import</li>
                <li>Scheduling, mobile readings, and signatures</li>
                <li>Approved report PDFs and supplier filing guidance</li>
                <li>Customer invoices and payment records</li>
                <li>Upcoming tests, retests, and annual due dates</li>
            </ul>
        </section>
    </section>
`)
