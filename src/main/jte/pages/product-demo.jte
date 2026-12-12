@import owner.backflow.web.PageMeta
@import owner.backflow.web.OregonReportGuide
@param PageMeta page
@param String workspace
@param OregonReportGuide practiceGuide

@template.layouts.product(page = page, workspace = workspace, inspectionPractice = true, content = @`
    <section class="bp-wrap bp-page-intro bp-demo-intro">
        <div class="bp-intro">
            <h1>Try a sample backflow inspection</h1>
            <p>Start with a fictional Portland double check assembly. Enter two readings, use the sample signature, and see the report you’d produce in the field.</p>
        </div>
        <div class="bp-demo-promise">
            <strong>What you’ll get</strong>
            <p>A completed training PDF using the PNWS-AWWA form. The practice stays on this page and requires no account.</p>
        </div>
    </section>
    <div class="bp-wrap bp-demo-practice">
        @template.components.report-practice(guide = practiceGuide, workspace = workspace)
    </div>
    <section class="bp-wrap bp-last-call bp-demo-full">
        <div>
            <h2>Explore a full workday</h2>
            <p>The sample workspace shows scheduled stops, approved reports, and the customer and supplier queues you’ll use at closeout.</p>
        </div>
        <a class="button button--secondary" href="${workspace + "/#demo"}">Open the sample workspace</a>
    </section>
`)
