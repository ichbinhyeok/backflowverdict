@import owner.backflow.web.PageMeta
@param PageMeta page
@param String workspace

@template.layouts.product(page = page, workspace = workspace, content = @`
    <section class="bp-hero-band">
        <div class="bp-wrap bp-hero">
            <div class="bp-intro">
                <h1>Backflow testing software for small contractors</h1>
                <p>Enter readings once. Sign the inspection, prepare the water supplier’s report, and invoice your customer from your phone.</p>
                <div class="bp-actions">
                    <a class="button button--primary" href="/demo#sample-inspection" data-funnel-event="report_practice_open" data-supplier="portland">Try a sample inspection</a>
                    <a class="button button--secondary" href="${workspace + "/#signup"}" data-funnel-event="workspace_signup_click">Create a free workspace</a>
                </div>
                <p class="bp-note">Free during beta. No card required.</p>
            </div>
            <figure class="bp-hero-visual">
                <img class="bp-field-photo" src="/images/product/field-inspection.jpg" width="512" height="512" alt="Tester using a phone beside a backflow assembly" fetchpriority="high">
                <img class="bp-app-inset" src="/images/product/sample-inspection.png" width="390" height="844" alt="BackflowPath sample inspection showing two field readings">
            </figure>
        </div>
    </section>
    <section class="bp-wrap bp-workflow" id="workflow" aria-labelledby="workflow-title">
        <div class="bp-section-intro">
            <h2 id="workflow-title">One record from the first stop to the last invoice</h2>
            <p>Keep the customer, service address, and assembly together so the next step starts with the details you already entered.</p>
        </div>
        <div class="bp-story">
            <div class="bp-story-copy">
                <h3>Plan a day with fixed and flexible stops</h3>
                <p>Add an appointment when the customer needs to be there. Put anytime visits on the same route and see which tester is assigned.</p>
                <ul>
                    <li>Import existing sites and assemblies from CSV.</li>
                    <li>Save the assignment to your phone before going offline.</li>
                    <li>Use the same site record when the next annual test comes due.</li>
                </ul>
            </div>
            <figure class="bp-screen">
                <img src="/images/product/sample-schedule.png" width="1300" height="1044" alt="BackflowPath Day schedule showing work date, assigned visits and an open-time stop" loading="lazy">
                <figcaption>Day schedule in the sample workspace</figcaption>
            </figure>
        </div>
        <div class="bp-story bp-story-reverse">
            <div class="bp-story-copy">
                <h3>Sign at the property. Finish the day in one place.</h3>
                <p>Enter the test readings and draw the tester’s signature on the phone. Approve the report, then send eligible supplier emails and customer invoices from the day’s work.</p>
                <ul>
                    <li>Review the signed PDF before it goes out.</li>
                    <li>See delivery, delays and confirmed failures in Day closeout.</li>
                    <li>Record payments and keep open supplier confirmations in view.</li>
                </ul>
            </div>
            <figure class="bp-screen">
                <img src="/images/product/sample-closeout.png" width="1300" height="1044" alt="BackflowPath Day closeout with report approvals, supplier batches and customer invoices" loading="lazy">
                <figcaption>Day closeout in the sample workspace</figcaption>
            </figure>
        </div>
    </section>
    <section class="bp-utility-band">
        <div class="bp-wrap bp-coverage">
            <div>
                <h2>Start with the supplier you report to</h2>
                <p>In Portland, create the PNWS-AWWA PDF and email it to Portland Water Bureau from the workspace. Other suppliers publish their own submission routes.</p>
            </div>
            <div class="bp-coverage-links">
                <a href="/cities/oregon/portland/submit-backflow-report">Portland submission guide</a>
                <a href="/submit-backflow-report">Find another report route</a>
            </div>
        </div>
    </section>
    <section class="bp-wrap bp-last-call">
        <div><h2>See what the report looks like before signing up</h2><p>Use the fictional Alder Plaza inspection to generate a sample Portland PDF.</p></div>
        <a class="button button--primary" href="/demo#sample-inspection" data-funnel-event="report_practice_open" data-supplier="portland">Try a sample inspection</a>
    </section>
`)
