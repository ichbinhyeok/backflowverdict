@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String portlandGuidePath
@param String soloGuidePath
@param String retestGuidePath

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
                <h3>Portland backflow test report form and example</h3>
                <p>Try a signed report and customer invoice from the same visit, then see where to send the report.</p>
            </div>
            <span aria-hidden="true">→</span>
        </a>
        <a class="bp-guide-index-link" href="${soloGuidePath}">
            <div>
                <h3>Backflow testing software for solo testers</h3>
                <p>Compare monthly prices at 10 and 30 tests, then check where to file around Portland.</p>
            </div>
            <span aria-hidden="true">→</span>
        </a>
        <a class="bp-guide-index-link" href="${retestGuidePath}">
            <div>
                <h3>Backflow test tracking spreadsheet</h3>
                <p>Download an assembly register and use it to plan your next tests.</p>
            </div>
            <span aria-hidden="true">→</span>
        </a>
    </section>
`)
