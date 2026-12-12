@import owner.backflow.web.PageMeta
@import owner.backflow.web.AcquisitionDashboardController.FunnelRow
@import owner.backflow.web.AcquisitionDashboardController.SignupRow
@import owner.backflow.web.AcquisitionDashboardController.Totals
@param PageMeta page
@param int period
@param String source
@param String path
@param boolean available = true
@param Totals totals = null
@param java.util.List<FunnelRow> rows = java.util.List.of()
@param java.util.List<SignupRow> unlinked = java.util.List.of()

@template.layouts.app(page = page, extraStylesheet = "/admin-acquisition.css?v=20261212", content = @`
    <div class="container acq-dashboard">
        <a class="acq-back" href="/admin">Back to operations</a>
        <header class="acq-heading">
            <h1>Search acquisition</h1>
            <p>See which search landing pages lead to a sample, a free workspace, and repeat inspection work.</p>
        </header>

        <form class="acq-filters" method="get" action="/admin/acquisition" aria-label="Filter search acquisition">
            <label>Landing period
                <select name="days">
                    @for (int days : new int[]{7, 30, 90})
                        <option value="${days}" selected="${period == days}">Last ${days} days</option>
                    @endfor
                </select>
            </label>
            <label>Search engine
                <select name="source">
                    <option value="" selected="${source.isEmpty()}">All search engines</option>
                    <option value="google_search" selected="${source.equals("google_search")}">Google</option>
                    <option value="bing_search" selected="${source.equals("bing_search")}">Bing</option>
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
            <ol class="acq-milestones" aria-label="Search acquisition milestones" data-acquisition-ready>
                <li><span>Search landings</span><strong>${totals.visitors()}</strong><small>Tracked browsers</small></li>
                <li><span>Sample completed</span><strong>${totals.samples()}</strong><small>Practice PDF created</small></li>
                <li><span>Free signups</span><strong>${totals.signups()}</strong><small>${totals.sampleSignups()} after a sample</small></li>
                <li><span>First report</span><strong>${totals.firstReports()}</strong><small>Report issued</small></li>
                <li><span>Next inspection</span><strong>${totals.secondInspections()}</strong><small>${totals.returnedOnLaterDay()} on a later day</small></li>
            </ol>
            <section class="acq-results" aria-labelledby="acq-by-page">
                <h2 id="acq-by-page">By landing page</h2>
                @if (rows.isEmpty())
                    <div class="acq-message">
                        <p>No tracked search landings match these filters. New Google and Bing visits appear here when their source can be recognized.</p>
                    </div>
                @else
                    <div class="acq-table-wrap" tabindex="0" role="region" aria-labelledby="acq-by-page">
                        <table class="acq-table">
                            <thead>
                                <tr>
                                    <th scope="col">Landing page</th><th scope="col">Search engine</th>
                                    <th scope="col">Landings</th><th scope="col">Samples</th>
                                    <th scope="col">Signups</th><th scope="col">After sample</th>
                                    <th scope="col">First report</th><th scope="col">Next inspection</th>
                                    <th scope="col">Later day</th>
                                </tr>
                            </thead>
                            <tbody>
                                @for (var row : rows)
                                    <tr>
                                        <th scope="row"><a href="${row.landingPath()}">${row.landingPath()}</a></th>
                                        <td>${row.source().equals("google_search") ? "Google" : "Bing"}</td>
                                        <td>${row.visitors()}</td><td>${row.samples()}</td>
                                        <td>${row.signups()}</td><td>${row.sampleSignups()}</td>
                                        <td>${row.firstReports()}</td><td>${row.secondInspections()}</td>
                                        <td>${row.returnedOnLaterDay()}</td>
                                    </tr>
                                @endfor
                            </tbody>
                        </table>
                    </div>
                @endif
                <p class="acq-definition">The period starts at the first recorded search visit. A visitor can sign up with or without the sample. The next inspection requires an issued report on a different visit. Later-day returns use the Portland calendar.</p>
            </section>
            @if (!unlinked.isEmpty())
                <section class="acq-results" aria-labelledby="acq-older">
                    <h2 id="acq-older">Signups without a tracked landing</h2>
                    <p class="acq-definition">These workspaces have a known search page but lack a matching visit record. This includes signups collected before landing measurement started. The period applies to the signup date.</p>
                    <div class="acq-table-wrap" tabindex="0" role="region" aria-labelledby="acq-older">
                        <table class="acq-table">
                            <thead>
                                <tr>
                                    <th scope="col">Landing page</th><th scope="col">Search engine</th>
                                    <th scope="col">Signups</th><th scope="col">After sample</th>
                                    <th scope="col">First report</th><th scope="col">Next inspection</th>
                                    <th scope="col">Later day</th>
                                </tr>
                            </thead>
                            <tbody>
                                @for (var row : unlinked)
                                    <tr>
                                        <th scope="row"><a href="${row.landingPath()}">${row.landingPath()}</a></th>
                                        <td>${row.source().equals("google_search") ? "Google" : "Bing"}</td>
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
        @endif
    </div>
`)
