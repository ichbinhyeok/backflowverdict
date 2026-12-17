@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String portlandGuidePath
@param String soloGuidePath

@template.layouts.product(page = page, workspace = workspace, darkHeader = true, content = @`
    <section class="bp-guide-hero">
        <div class="bp-wrap bp-guide-opening">
            <h1>Field guides for backflow testers</h1>
            <p>Get the paperwork right and finish each job from the field.</p>
        </div>
    </section>
    <section class="bp-wrap bp-guide-index" aria-labelledby="published-guides">
        <h2 id="published-guides">Reports and filing</h2>
        <a class="bp-guide-index-link" href="${portlandGuidePath}">
            <div>
                <h3>How to fill out a Portland backflow test report</h3>
                <p>Try a signed report and customer invoice from the same visit, then see where to send the report.</p>
            </div>
            <span aria-hidden="true">→</span>
        </a>
        <a class="bp-guide-index-link" href="${soloGuidePath}">
            <div>
                <h3>Backflow testing software for solo testers</h3>
                <p>Compare filing, invoices, and pricing for a one-person testing business.</p>
            </div>
            <span aria-hidden="true">→</span>
        </a>
    </section>
`)
