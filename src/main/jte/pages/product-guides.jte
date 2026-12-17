@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String portlandGuidePath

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
                <p>Open a signed example, match the assembly sticker to the form, and check where to send the PDF.</p>
            </div>
            <span aria-hidden="true">→</span>
        </a>
    </section>
`)
