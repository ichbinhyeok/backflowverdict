package owner.backflow.desk;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@RestController
@DependsOnDatabaseInitialization
final class AcquisitionTracking implements WebMvcConfigurer {
  private static final String COOKIE = "bfp_acquisition";
  private static final String PRACTICE_COOKIE = "bfp_practice";
  private static final String VISITOR_COOKIE = "bfp_visitor";
  private static final Set<String> SEARCH_SOURCES = Set.of("google_search", "bing_search");
  private static final Pattern VISITOR_ID = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
  private static final ZoneId REPORT_DAY_ZONE = ZoneId.of("America/Los_Angeles");
  private static final Logger LOG = LoggerFactory.getLogger(AcquisitionTracking.class);
  private static final Set<String> SOURCES = Set.of("google_search", "bing_search", "resource");
  private static final Pattern PATH =
      Pattern.compile("/(?:(?:[a-z0-9][a-z0-9-]*/)*[a-z0-9][a-z0-9-]*/?)?");
  private final JdbcTemplate db;
  private final byte[] tokenHash;

  record Row(String landingPath, String source, long signups, long sampleSignups, long firstReports,
             long secondInspections, long returnedOnLaterDay) {}

  record FunnelRow(String landingPath, String source, long visitors, long samples, long signups,
                   long sampleSignups, long firstReports, long secondInspections, long returnedOnLaterDay) {}

  record Funnel(List<FunnelRow> rows, List<Row> unlinkedSignups) {}

  private record Landing(String path, String source) {}

  private record BrowserActivity(Landing landing, boolean practiceCompleted, List<WorkspaceActivity> workspaces) {}

  private static final class WorkspaceActivity {
    final Landing landing;
    final boolean practiceCompleted;
    final String visitorId;
    final Set<LocalDate> reportDays = new HashSet<>();
    int inspections;

    WorkspaceActivity(Landing landing, boolean practiceCompleted, String visitorId) {
      this.landing = landing;
      this.practiceCompleted = practiceCompleted;
      this.visitorId = visitorId;
    }
  }

  private static final class Counts {
    long visitors, samples, signups, sampleSignups, firstReports, secondInspections, returnedOnLaterDay;
  }

  AcquisitionTracking(JdbcTemplate db, @Value("${desk.acquisition.token-sha256:}") String tokenHash) {
    this.db = db;
    this.tokenHash = HexFormat.of().parseHex(tokenHash.strip());
    db.execute("""
        create table if not exists desk_acquisition_signup (
          team_id varchar(36) primary key references desk_team(id) on delete cascade,
          landing_path varchar(220) not null,
          source varchar(20) not null,
          signup_at bigint not null
        )
        """);
    db.execute("""
        alter table desk_acquisition_signup
        add column if not exists practice_completed boolean not null default false
        """);
    db.execute("""
        alter table desk_acquisition_signup add column if not exists visitor_id varchar(36)
        """);
    db.execute("""
        create table if not exists desk_acquisition_visitor (
          visitor_id varchar(36) primary key,
          landing_path varchar(220) not null,
          source varchar(20) not null,
          landed_at bigint not null,
          practice_completed boolean not null default false
        )
        """);
    db.execute("create index if not exists desk_acquisition_visitor_landed on desk_acquisition_visitor(landed_at)");
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(new HandlerInterceptor() {
      @Override
      public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                  Object handler, Exception error) {
        if (error == null && response.getStatus() >= 200 && response.getStatus() < 300
            && "POST".equals(request.getMethod())) {
          recordNewWorkspace(request);
        }
      }
    }).addPathPatterns("/api/register", "/api/auth/workspace");
  }

  private void recordNewWorkspace(HttpServletRequest request) {
    var session = request.getSession(false);
    if (session == null || !(session.getAttribute("user") instanceof Records.User user)
        || user.demo() || !user.owner()) return;
    String email = user.email().toLowerCase(Locale.ROOT);
    if (email.endsWith(".invalid") || email.endsWith("@resend.dev")) return;

    Landing landing = landingCookie(request);
    if (landing == null) return;
    String visitorId = visitorId(request, landing);
    boolean practiced = visitorId == null ? "portland".equals(cookie(request, PRACTICE_COOKIE))
        : visitorPracticed(request, visitorId);
    try {
      if (visitorId != null) saveVisitor(visitorId, landing, practiced);
      db.update("""
          insert into desk_acquisition_signup(team_id, landing_path, source, signup_at, practice_completed, visitor_id)
          values (?, ?, ?, ?, ?, ?)
          """, user.team(), landing.path(), landing.source(), System.currentTimeMillis(), practiced, visitorId);
    } catch (DuplicateKeyException alreadyRecorded) {
      return;
    } catch (DataAccessException failure) {
      LOG.warn("Could not record the workspace acquisition signup.", failure);
    }
  }

  @PostMapping("/api/acquisition/visit")
  ResponseEntity<Void> recordVisit(HttpServletRequest request) {
    String fetchSite = request.getHeader("Sec-Fetch-Site");
    if (fetchSite != null && !"same-origin".equals(fetchSite)) {
      return ResponseEntity.status(403).build();
    }
    Landing landing = landingCookie(request);
    String visitorId = visitorId(request, landing);
    if (tokenHash.length == 32 && visitorId != null) {
      saveVisitor(visitorId, landing, visitorPracticed(request, visitorId));
    }
    return ResponseEntity.noContent().build();
  }

  private void saveVisitor(String visitorId, Landing landing, boolean practiced) {
    try {
      db.update("""
          insert into desk_acquisition_visitor(visitor_id, landing_path, source, landed_at, practice_completed)
          select ?, ?, ?, ?, ?
          where not exists (select 1 from desk_acquisition_visitor where visitor_id = ?)
          """, visitorId, landing.path(), landing.source(), System.currentTimeMillis(), practiced, visitorId);
    } catch (DuplicateKeyException concurrentVisit) {
      // Another request recorded the same browser during navigation.
    }
    if (practiced) {
      db.update("""
          update desk_acquisition_visitor set practice_completed = true
          where visitor_id = ? and landing_path = ? and source = ? and practice_completed = false
          """, visitorId, landing.path(), landing.source());
    }
  }

  private static String visitorId(HttpServletRequest request, Landing landing) {
    if (landing == null || !SEARCH_SOURCES.contains(landing.source())) return null;
    String id = cookie(request, VISITOR_COOKIE);
    return VISITOR_ID.matcher(id).matches() ? id : null;
  }

  private static boolean visitorPracticed(HttpServletRequest request, String visitorId) {
    return ("portland." + visitorId).equals(cookie(request, PRACTICE_COOKIE));
  }

  private static Landing landingCookie(HttpServletRequest request) {
    String value = cookie(request, COOKIE);
    if (value.length() > 800) return null;
    try {
      String[] landing = URLDecoder.decode(value, StandardCharsets.UTF_8).split("\\|", -1);
      if (landing.length == 2 && SOURCES.contains(landing[0]) && landing[1].length() <= 220
          && PATH.matcher(landing[1]).matches()) return new Landing(landing[1], landing[0]);
    } catch (IllegalArgumentException invalidCookie) {
      return null;
    }
    return null;
  }

  private static String cookie(HttpServletRequest request, String name) {
    Cookie[] cookies = request.getCookies();
    if (cookies != null) {
      for (Cookie cookie : cookies) {
        if (name.equals(cookie.getName())) return cookie.getValue();
      }
    }
    return "";
  }

  @GetMapping("/api/ops/acquisition")
  ResponseEntity<List<Row>> summary(
      @RequestHeader(value = "Authorization", defaultValue = "") String authorization,
      @RequestParam(defaultValue = "30") int days) throws NoSuchAlgorithmException {
    if (!authorized(authorization)) {
      return ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build();
    }

    if (days < 1 || days > 365) {
      return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();
    }
    var groups = new HashMap<Landing, Counts>();
    for (WorkspaceActivity workspace : activitySince(since(days)).values()) {
      countWorkspace(groups, workspace);
    }
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .header("X-Robots-Tag", "noindex").body(signupRows(groups));
  }

  @GetMapping("/api/ops/acquisition/funnel")
  ResponseEntity<Funnel> funnel(
      @RequestHeader(value = "Authorization", defaultValue = "") String authorization,
      @RequestParam(defaultValue = "30") int days) throws NoSuchAlgorithmException {
    if (!authorized(authorization)) return ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build();
    if (days < 1 || days > 90) return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();

    long since = since(days);
    var browsers = new HashMap<String, BrowserActivity>();
    db.query("""
        select visitor_id, landing_path, source, practice_completed
        from desk_acquisition_visitor where landed_at >= ?
        """, row -> {
          browsers.put(row.getString("visitor_id"), new BrowserActivity(
              new Landing(row.getString("landing_path"), row.getString("source")),
              row.getBoolean("practice_completed"), new ArrayList<>()));
        }, since);

    var unlinked = new HashMap<Landing, Counts>();
    for (WorkspaceActivity workspace : activitySince(since).values()) {
      if (!SEARCH_SOURCES.contains(workspace.landing.source())) continue;
      BrowserActivity browser = browsers.get(workspace.visitorId);
      if (browser != null && browser.landing().equals(workspace.landing)) {
        browser.workspaces().add(workspace);
      } else if (workspace.visitorId == null) {
        countWorkspace(unlinked, workspace);
      }
    }

    var groups = new HashMap<Landing, Counts>();
    for (BrowserActivity browser : browsers.values()) {
      Counts counts = groups.computeIfAbsent(browser.landing(), key -> new Counts());
      List<WorkspaceActivity> workspaces = browser.workspaces();
      counts.visitors++;
      if (browser.practiceCompleted()) counts.samples++;
      if (!workspaces.isEmpty()) counts.signups++;
      if (workspaces.stream().anyMatch(workspace -> workspace.practiceCompleted)) counts.sampleSignups++;
      if (workspaces.stream().anyMatch(workspace -> workspace.inspections > 0)) counts.firstReports++;
      if (workspaces.stream().anyMatch(workspace -> workspace.inspections > 1)) counts.secondInspections++;
      if (workspaces.stream().anyMatch(workspace -> workspace.reportDays.size() > 1)) counts.returnedOnLaterDay++;
    }
    var rows = new ArrayList<FunnelRow>();
    groups.forEach((landing, counts) -> rows.add(new FunnelRow(landing.path(), landing.source(),
        counts.visitors, counts.samples, counts.signups, counts.sampleSignups, counts.firstReports,
        counts.secondInspections, counts.returnedOnLaterDay)));
    rows.sort(Comparator.comparingLong(FunnelRow::visitors).reversed()
        .thenComparing(FunnelRow::landingPath).thenComparing(FunnelRow::source));
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .header("X-Robots-Tag", "noindex").body(new Funnel(rows, signupRows(unlinked)));
  }

  private boolean authorized(String authorization) throws NoSuchAlgorithmException {
    return tokenHash.length == 32 && authorization.startsWith("Bearer ") && MessageDigest.isEqual(
        tokenHash, MessageDigest.getInstance("SHA-256")
            .digest(authorization.substring("Bearer ".length()).getBytes(StandardCharsets.UTF_8)));
  }

  private static long since(int days) {
    return System.currentTimeMillis() - Duration.ofDays(days).toMillis();
  }

  private Map<String, WorkspaceActivity> activitySince(long since) {
    var activity = new HashMap<String, WorkspaceActivity>();
    db.query("""
        select s.team_id, s.landing_path, s.source, s.practice_completed, s.visitor_id, v.details
        from desk_acquisition_signup s
        left join desk_visit v on v.team_id = s.team_id
          and exists (select 1 from desk_report r where r.team_id = v.team_id and r.visit_id = v.id)
        where s.signup_at >= ?
        """, result -> {
          String team = result.getString("team_id");
          var landing = new Landing(result.getString("landing_path"), result.getString("source"));
          boolean practiced = result.getBoolean("practice_completed");
          String visitorId = result.getString("visitor_id");
          var workspace = activity.computeIfAbsent(team, key -> new WorkspaceActivity(landing, practiced, visitorId));
          String details = result.getString("details");
          if (details == null) return;
          workspace.inspections++;
          LocalDate firstIssueDay = firstIssueDay(Records.read(details, Records.Visit.class));
          if (firstIssueDay != null) workspace.reportDays.add(firstIssueDay);
        }, since);

    return activity;
  }

  private static void countWorkspace(Map<Landing, Counts> groups, WorkspaceActivity workspace) {
    Counts counts = groups.computeIfAbsent(workspace.landing, key -> new Counts());
    counts.signups++;
    if (workspace.practiceCompleted) counts.sampleSignups++;
    if (workspace.inspections > 0) counts.firstReports++;
    if (workspace.inspections > 1) counts.secondInspections++;
    if (workspace.reportDays.size() > 1) counts.returnedOnLaterDay++;
  }

  private static List<Row> signupRows(Map<Landing, Counts> groups) {
    var rows = new ArrayList<Row>();
    groups.forEach((landing, counts) -> rows.add(new Row(landing.path(), landing.source(), counts.signups,
        counts.sampleSignups, counts.firstReports, counts.secondInspections, counts.returnedOnLaterDay)));
    rows.sort(Comparator.comparingLong(Row::signups).reversed()
        .thenComparing(Row::landingPath).thenComparing(Row::source));
    return rows;
  }

  private static LocalDate firstIssueDay(Records.Visit visit) {
    Instant earliest = null;
    for (Records.Item item : visit.items) {
      for (Records.Document document : item.documents) {
        try {
          Instant issued = Instant.parse(document.created);
          if (earliest == null || issued.isBefore(earliest)) earliest = issued;
        } catch (DateTimeParseException legacyRecord) {
          // The issued PDF still counts toward inspections if its date is unavailable.
        }
      }
    }
    return earliest == null ? null : earliest.atZone(REPORT_DAY_ZONE).toLocalDate();
  }
}
