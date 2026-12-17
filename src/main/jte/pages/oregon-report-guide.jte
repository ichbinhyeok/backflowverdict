@import owner.backflow.web.OregonReportGuide
@import owner.backflow.web.PageMeta
@param PageMeta page
@param OregonReportGuide guide
@param String workspace
@param String portlandPracticeUrl = ""

!{ var portlandPractice = guide.slug().equals("portland") && !workspace.isBlank(); }
@template.layouts.verdict(page = page, inspectionPractice = portlandPractice, content = @`
    <section class="bv-submit-hero">
        <div class="bv-shell bv-submit-hero__grid">
            <div>
                <a href="/submit-backflow-report">All report submission routes</a>
                <h1>${guide.heading()}</h1>
                <p class="bv-lede">An Oregon-certified tester sends the completed report to ${guide.supplier()} by email or mail.</p>
                @if (portlandPractice)
                    <div class="bp-guide-entry">
                        <a href="#filing-methods">Email and mail instructions</a>
                        <div>
                            <a class="bv-button" href="${workspace + "/#signup/start-test"}" data-funnel-event="workspace_signup_click" data-supplier="portland">Start a real inspection</a>
                            <p>Free during beta. No card required.</p>
                        </div>
                        <a href="${portlandPracticeUrl}" data-funnel-event="report_practice_open" data-supplier="portland">Make a signed Portland report and invoice</a>
                    </div>
                @endif
            </div>
            <aside class="bv-submit-rule" aria-label="Filing deadline">
                <span>Filing deadline</span>
                <p>${guide.deadline()}.</p>
            </aside>
        </div>
    </section>
    <section class="bv-shell" aria-labelledby="filing-methods">
        <div class="bv-route">
            <div><h2 id="filing-methods">Where to send the report</h2></div>
            <div>
                <h3>Email</h3>
                <p>${guide.emailInstructions()} <a href="${"mailto:" + guide.email()}">${guide.email()}</a></p>
                <h3>Mail</h3>
                <address>
                    ${guide.supplier()}<br>
                    @for (var line : guide.mailingAddress())
                        ${line}<br>
                    @endfor
                </address>
                <p>${guide.preparation()}</p>
                <p>Keep a copy of the report and your submission record. Contact the water supplier if you need to verify that they recorded it.</p>
                <a href="${guide.sourceUrl()}">Read the official ${guide.city()} instructions</a>
            </div>
        </div>
        @if (portlandPractice)
            <div class="bp-guide-practice">@template.components.report-practice(guide = guide, workspace = workspace)</div>
        @elseif (!workspace.isBlank())
            <aside class="bv-route" aria-labelledby="tester-software">
                <div><h2 id="tester-software">For backflow testing companies</h2></div>
                <div>
                    <p>Enter test readings on your phone, sign, and prepare the supplier report and customer invoice in BackflowPath.</p>
                    <div class="bv-route__actions">
                        <a href="${workspace + "/#demo"}">Try a sample inspection</a>
                        <a href="${workspace + "/#signup"}">Create a free workspace</a>
                    </div>
                    <p><small>Free during beta. No card required.</small></p>
                </div>
            </aside>
        @endif
    </section>
`)
