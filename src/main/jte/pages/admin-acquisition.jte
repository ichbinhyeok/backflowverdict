@import owner.backflow.web.PageMeta
@import owner.backflow.web.AcquisitionDashboardController
@import owner.backflow.web.AcquisitionDashboardController.FunnelRow
@import owner.backflow.web.AcquisitionDashboardController.SignupRow
@import owner.backflow.web.AcquisitionDashboardController.Totals
@param PageMeta page
@param int period
@param String source
@param String path
@param String csrfToken
@param boolean qaActive = false
@param boolean available = true
@param Totals totals = null
@param java.util.List<FunnelRow> rows = java.util.List.of()
@param java.util.List<SignupRow> unlinked = java.util.List.of()
@param java.util.List<FunnelRow> qaRows = java.util.List.of()
@param java.util.List<SignupRow> qaUnlinked = java.util.List.of()

@template.layouts.app(page = page, extraStylesheet = "/admin-acquisition.css?v=20261218", content = @`
    <div class="container acq-dashboard">
        <a class="acq-back" href="/admin">Back to operations</a>
        <header class="acq-heading">
            <h1>Acquisition</h1>
            <p>Follow landing pages through a sample, free signup, and the first issued report.</p>
        </header>

        <form class="acq-filters" method="get" action="/admin/acquisition" aria-label="Filter acquisition">
            <label>Landing period
                <select name="days">
                    @for (int days : new int[]{7, 30, 90})
                        <option value="${days}" selected="${period == days}">Last ${days} days</option>
                    @endfor
                </select>
            </label>
            <label>Traffic source
                <select name="source">
                    <option value="" selected="${source.isEmpty()}">All sources</option>
                    <option value="direct" selected="${source.equals("direct")}">Direct</option>
                    <option value="google_search" selected="${source.equals("google_search")}">Google</option>
                    <option value="bing_search" selected="${source.equals("bing_search")}">Bing</option>
                    <option value="ai_referral" selected="${source.equals("ai_referral")}">AI referral</option>
                </select>
            </label>
            <label>Landing path
                <input name="pagePath" type="search" value="${path}" maxlength="220" placeholder="/cities/oregon/portland/">
            </label>
            <button class="button button--primary" type="submit">Apply filters</button>
        </form>

        @if (!available)
            <section class="acq-message" role="status">
                <h2>Acquisition data is temporarily unavailable</h2>
                <p>Refresh this page in a moment to reload workspace activity.</p>
            </section>
        @else
            <ol class="acq-milestones" aria-label="Visitor acquisition milestones" data-acquisition-ready>
                <li><span>Landings</span><strong>${totals.visitors()}</strong><small>Tracked browsers</small></li>
                <li><span>Sample completed</span><strong>${totals.samples()}</strong><small>Practice PDF created</small></li>
                <li><span>PDF downloads</span><strong>${totals.sampleDownloads()}</strong><small>Browsers that clicked a download</small></li>
                <li><span>Free signups</span><strong>${totals.signups()}</strong><small>${totals.sampleSignups()} after a sample</small></li>
                <li><span>First report</span><strong>${totals.firstReports()}</strong><small>Report issued</small></li>
                <li><span>Next inspection</span><strong>${totals.secondInspections()}</strong><small>${totals.returnedOnLaterDay()} on a later day</small></li>
            </ol>
            <p class="acq-definition">The period starts at the first recorded landing. AI referrals use recognized assistant referrers. PDF downloads count browsers that clicked a download after making a sample. The next inspection requires a report on a different visit. Later-day returns use the Portland calendar.</p>

            @for (var internal : java.util.List.of(false, true))
                !{ var landingHeading = internal ? "acq-qa" : "acq-by-page";
                   var signupHeading = internal ? "acq-qa-older" : "acq-older";
                   var visibleRows = internal ? qaRows : rows;
                   var visibleUnlinked = internal ? qaUnlinked : unlinked; }
                <section class="acq-results" aria-labelledby="${landingHeading}">
                    <h2 id="${landingHeading}">${internal ? "Internal QA" : "By landing page"}</h2>
                    @if (internal)
                        <form method="post" action="/admin/acquisition/qa">
                            <input type="hidden" name="_csrf" value="${csrfToken}">
                            @if (qaActive)
                                <button class="button button--secondary" name="stop" value="true" type="submit">End QA session</button>
                            @else
                                <button class="button button--secondary" type="submit">Start Portland QA</button>
                            @endif
                        </form>
                    @endif
                @if (visibleRows.isEmpty())
                    <div class="acq-message">
                        <p>${internal ? "No QA visits match these filters." : "No tracked visitor landings match these filters."}</p>
                    </div>
                @else
                    <div class="acq-table-wrap" tabindex="0" role="region" aria-labelledby="${landingHeading}">
                        <table class="acq-table">
                            <thead>
                                <tr>
                                    <th scope="col">Landing page</th><th scope="col">Source</th>
                                    <th scope="col">Landings</th><th scope="col">Samples</th><th scope="col">PDF downloads</th>
                                    <th scope="col">Signups</th><th scope="col">After sample</th>
                                    <th scope="col">First report</th><th scope="col">Next inspection</th>
                                    <th scope="col">Later day</th>
                                </tr>
                            </thead>
                            <tbody>
                                @for (var row : visibleRows)
                                    <tr>
                                        <th scope="row"><a href="${row.landingPath()}">${row.landingPath()}</a></th>
                                        <td>${AcquisitionDashboardController.sourceLabel(row.source())}</td>
                                        <td>${row.visitors()}</td><td>${row.samples()}</td><td>${row.sampleDownloads()}</td>
                                        <td>${row.signups()}</td><td>${row.sampleSignups()}</td>
                                        <td>${row.firstReports()}</td><td>${row.secondInspections()}</td>
                                        <td>${row.returnedOnLaterDay()}</td>
                                    </tr>
                                @endfor
                            </tbody>
                        </table>
                    </div>
                @endif
                </section>
                @if (!visibleUnlinked.isEmpty())
                <section class="acq-results" aria-labelledby="${signupHeading}">
                    <h2 id="${signupHeading}">${internal ? "QA signups without a tracked landing" : "Signups without a tracked landing"}</h2>
                    <p class="acq-definition">The period applies to the signup date. These records have a known landing page without a saved visit.</p>
                    <div class="acq-table-wrap" tabindex="0" role="region" aria-labelledby="${signupHeading}">
                        <table class="acq-table">
                            <thead>
                                <tr>
                                    <th scope="col">Landing page</th><th scope="col">Source</th>
                                    <th scope="col">Signups</th><th scope="col">After sample</th>
                                    <th scope="col">First report</th><th scope="col">Next inspection</th>
                                    <th scope="col">Later day</th>
                                </tr>
                            </thead>
                            <tbody>
                                @for (var row : visibleUnlinked)
                                    <tr>
                                        <th scope="row"><a href="${row.landingPath()}">${row.landingPath()}</a></th>
                                        <td>${AcquisitionDashboardController.sourceLabel(row.source())}</td>
                                        <td>${row.signups()}</td><td>${row.sampleSignups()}</td>
                                        <td>${row.firstReports()}</td><td>${row.secondInspections()}</td>
                                        <td>${row.returnedOnLaterDay()}</td>
                                    </tr>
                                @endfor
                            </tbody>
                        </table>
                    </div>
                </section>
                @endif
            @endfor
        @endif
    </div>
`)
