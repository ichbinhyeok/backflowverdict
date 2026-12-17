@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace
@param String practicePath
@param String practiceVisitFee
@param String sampleSignature
@param String sampleReportPath
@param String sampleInvoicePath
@param String portlandGuidePath

@template.layouts.product(page = page, workspace = workspace, documentPractice = true, content = @`
    <section class="bp-wrap bp-demo-heading">
        <div class="bp-intro">
            <h1>Make a backflow test report and invoice</h1>
            <p>Try a fictional visit in Portland, Oregon. Draw a signature and download both PDFs from the same inspection.</p>
        </div>
    </section>
    <div class="bp-wrap bp-demo-practice">
        @template.components.document-practice(workspace = workspace, practicePath = practicePath, practiceVisitFee = practiceVisitFee, sampleSignature = sampleSignature)
    </div>
    <section class="bp-wrap bp-demo-examples" aria-labelledby="demo-examples">
        <div>
            <h2 id="demo-examples">See the completed documents</h2>
            <p>Both practice PDFs use the same sample assembly. For a real report, follow the rules of the supplier on the test notice.</p>
            <a href="${portlandGuidePath}">See Portland’s official filing instructions and blank form</a>
        </div>
        <div class="bp-guide-files" aria-label="Completed practice documents">
            <a href="${sampleReportPath}" data-funnel-event="report_example_open" data-supplier="portland" target="_blank" rel="noopener">
                <div><strong>Signed PNWS-AWWA report</strong><span>Two readings and the tester’s signature</span></div>
                <span class="bp-guide-file-type" aria-hidden="true">PDF</span>
            </a>
            <a href="${sampleInvoicePath}" data-funnel-event="report_sample_invoice_example_open" data-supplier="portland" target="_blank" rel="noopener">
                <div><strong>Customer invoice</strong><span>The same service site and assembly</span></div>
                <span class="bp-guide-file-type" aria-hidden="true">PDF</span>
            </a>
        </div>
    </section>
    <section class="bp-wrap bp-last-call">
        <div>
            <h2>Explore a full workday</h2>
            <p>Follow scheduled stops through inspection, report approval and customer billing.</p>
        </div>
        <a class="button button--secondary" href="${workspace + "/#demo"}">Open the sample workspace</a>
    </section>
`)
