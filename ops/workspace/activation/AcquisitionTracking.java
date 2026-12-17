package owner.backflow.desk;

import com.fasterxml.jackson.annotation.JsonInclude;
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
import java.util.UUID;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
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
  private static final String DOWNLOAD_COOKIE = "bfp_practice_download";
  private static final String VISITOR_COOKIE = "bfp_visitor";
  private static final String QA_COOKIE = "bfp_acquisition_qa";
  private static final long QA_SECONDS = Duration.ofHours(4).toSeconds();
  private static final Set<String> TRACKED_SOURCES = Set.of("google_search", "bing_search", "direct", "ai_referral");
  private static final Pattern VISITOR_ID = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
  private static final ZoneId REPORT_DAY_ZONE = ZoneId.of("America/Los_Angeles");
  private static final Logger LOG = LoggerFactory.getLogger(AcquisitionTracking.class);
  private static final Pattern PATH =
      Pattern.compile("/(?:(?:[a-z0-9][a-z0-9-]*/)*[a-z0-9][a-z0-9-]*/?)?");
  private final JdbcTemplate db;
  private final byte[] tokenHash;
  private final String qaDomain;

  record Row(String landingPath, String source, long signups, long sampleSignups, long firstReports,
             long secondInspections, long returnedOnLaterDay) {}

  record FunnelRow(String landingPath, String source, long visitors, long samples, long signups,
                   long sampleSignups, long firstReports, long secondInspections, long returnedOnLaterDay,
                   @JsonInclude(JsonInclude.Include.NON_NULL) Long sampleDownloads) {}

  record Funnel(List<FunnelRow> rows, List<Row> unlinkedSignups) {}

  record FunnelWithQa(List<FunnelRow> rows, List<Row> unlinkedSignups,
                      List<FunnelRow> qaRows, List<Row> qaUnlinkedSignups) {}

  record QaSession(String marker, long seconds) {}

  private record Landing(String path, String source) {}

  private record BrowserActivity(Landing landing, boolean practiceCompleted, boolean practiceDownloaded, boolean qa,
                                 List<WorkspaceActivity> workspaces) {}

  private static final class WorkspaceActivity {
    final Landing landing;
    final boolean practiceCompleted;
    final String visitorId;
    final boolean qa;
    final Set<LocalDate> reportDays = new HashSet<>();
    int inspections;

    WorkspaceActivity(Landing landing, boolean practiceCompleted, String visitorId, boolean qa) {
      this.landing = landing;
      this.practiceCompleted = practiceCompleted;
      this.visitorId = visitorId;
      this.qa = qa;
    }
  }

  private static final class Counts {
    long visitors, samples, sampleDownloads, signups, sampleSignups, firstReports, secondInspections, returnedOnLaterDay;
  }

  AcquisitionTracking(JdbcTemplate db, @Value("${desk.acquisition.token-sha256:}") String tokenHash,
                      @Value("${desk.mail.resend.reply-domain:}") String qaDomain) {
    this.db = db;
    this.tokenHash = HexFormat.of().parseHex(tokenHash.strip());
    this.qaDomain = qaDomain.strip().toLowerCase(Locale.ROOT);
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
    db.execute("alter table desk_acquisition_visitor add column if not exists is_qa boolean not null default false");
    db.execute("alter table desk_acquisition_visitor add column if not exists practice_downloaded boolean not null default false");
    db.execute("alter table desk_acquisition_signup add column if not exists is_qa boolean not null default false");
    if (this.qaDomain.matches("[a-z0-9-]+(?:\\.[a-z0-9-]+)+")) {
      db.update("""
          update desk_acquisition_signup s set is_qa = true where not s.is_qa and exists (
            select 1 from desk_team t join desk_person p on p.team_id = t.id and p.id = t.owner_id
            where t.id = s.team_id and (lower(p.email) like ? or lower(p.email) like ?)
          )
          """, "portland-onboarding-qa-%@" + this.qaDomain, "portland-release-qa-%@" + this.qaDomain);
      db.update("""
          update desk_acquisition_visitor v set is_qa = true where not v.is_qa and exists (
            select 1 from desk_acquisition_signup s where s.visitor_id = v.visitor_id and s.is_qa
          )
          """);
    }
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
    Landing landing = landingCookie(request);
    if (landing == null) return;
    String visitorId = visitorId(request, landing);
    boolean practiced = visitorId == null ? "portland".equals(cookie(request, PRACTICE_COOKIE))
        : visitorPracticed(request, visitorId);
    try {
      boolean qa = hasQaMarker(request) || email.endsWith(".invalid") || email.endsWith("@resend.dev")
          || (!qaDomain.isEmpty() && email.endsWith("@" + qaDomain)
              && (email.startsWith("portland-onboarding-qa-") || email.startsWith("portland-release-qa-")));
      if (!qa && visitorId != null) {
        qa = Boolean.TRUE.equals(db.queryForObject("""
            select exists(select 1 from desk_acquisition_visitor
                          where visitor_id = ? and landing_path = ? and source = ? and is_qa)
            """, Boolean.class, visitorId, landing.path(), landing.source()));
      }
      if (visitorId != null) saveVisitor(visitorId, landing, practiced, practiced && visitorDownloaded(request, visitorId), qa);
      db.update("""
          insert into desk_acquisition_signup(team_id, landing_path, source, signup_at, practice_completed, visitor_id, is_qa)
          values (?, ?, ?, ?, ?, ?, ?)
          """, user.team(), landing.path(), landing.source(), System.currentTimeMillis(), practiced, visitorId, qa);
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
      boolean practiced = visitorPracticed(request, visitorId);
      saveVisitor(visitorId, landing, practiced, practiced && visitorDownloaded(request, visitorId), hasQaMarker(request));
    }
    return ResponseEntity.noContent().build();
  }

  private void saveVisitor(String visitorId, Landing landing, boolean practiced, boolean downloaded, boolean qa) {
    try {
      db.update("""
          insert into desk_acquisition_visitor(visitor_id, landing_path, source, landed_at, practice_completed, practice_downloaded, is_qa)
          select ?, ?, ?, ?, ?, ?, ?
          where not exists (select 1 from desk_acquisition_visitor where visitor_id = ?)
          """, visitorId, landing.path(), landing.source(), System.currentTimeMillis(), practiced, downloaded, qa, visitorId);
    } catch (DuplicateKeyException concurrentVisit) {
      // Another request recorded the same browser during navigation.
    }
    if (practiced || qa) {
      db.update("""
          update desk_acquisition_visitor set practice_completed = practice_completed or ?,
            practice_downloaded = practice_downloaded or ?, is_qa = is_qa or ?
          where visitor_id = ? and landing_path = ? and source = ?
          """, practiced, downloaded, qa, visitorId, landing.path(), landing.source());
    }
  }

  private static String visitorId(HttpServletRequest request, Landing landing) {
    if (landing == null || !TRACKED_SOURCES.contains(landing.source())) return null;
    String id = cookie(request, VISITOR_COOKIE);
    return VISITOR_ID.matcher(id).matches() ? id : null;
  }

  private static boolean visitorPracticed(HttpServletRequest request, String visitorId) {
    return ("portland." + visitorId).equals(cookie(request, PRACTICE_COOKIE));
  }

  private static boolean visitorDownloaded(HttpServletRequest request, String visitorId) {
    return visitorId.equals(cookie(request, DOWNLOAD_COOKIE));
  }

  private static Landing landingCookie(HttpServletRequest request) {
    String value = cookie(request, COOKIE);
    if (value.length() > 800) return null;
    try {
      String[] landing = URLDecoder.decode(value, StandardCharsets.UTF_8).split("\\|", -1);
      if (landing.length == 2 && (TRACKED_SOURCES.contains(landing[0]) || "resource".equals(landing[0])) && landing[1].length() <= 220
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

  @PostMapping("/api/ops/acquisition/qa")
  ResponseEntity<QaSession> startQa(
      @RequestHeader(value = "Authorization", defaultValue = "") String authorization)
      throws NoSuchAlgorithmException {
    if (!authorized(authorization)) return ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build();
    String payload = Instant.now().plusSeconds(QA_SECONDS).getEpochSecond() + "." + UUID.randomUUID();
    String marker = payload + "." + HexFormat.of().formatHex(qaSignature(payload));
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new QaSession(marker, QA_SECONDS));
  }

  private boolean hasQaMarker(HttpServletRequest request) {
    if (tokenHash.length != 32) return false;
    String marker = cookie(request, QA_COOKIE);
    if (marker.length() > 120) return false;
    String[] parts = marker.split("\\.", -1);
    if (parts.length != 3 || !parts[0].matches("[0-9]{1,12}") || !VISITOR_ID.matcher(parts[1]).matches()
        || !parts[2].matches("[a-f0-9]{64}") || Long.parseLong(parts[0]) <= Instant.now().getEpochSecond())
      return false;
    return MessageDigest.isEqual(qaSignature(parts[0] + "." + parts[1]), HexFormat.of().parseHex(parts[2]));
  }

  private byte[] qaSignature(String payload) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(tokenHash, "HmacSHA256"));
      return mac.doFinal(("backflow-acquisition-qa:" + payload).getBytes(StandardCharsets.UTF_8));
    } catch (java.security.GeneralSecurityException error) {
      throw new IllegalStateException("Unable to sign QA session.", error);
    }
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
      if (!workspace.qa) countWorkspace(groups, workspace);
    }
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .header("X-Robots-Tag", "noindex").body(signupRows(groups));
  }

  @GetMapping("/api/ops/acquisition/funnel")
  ResponseEntity<?> funnel(
      @RequestHeader(value = "Authorization", defaultValue = "") String authorization,
      @RequestParam(defaultValue = "30") int days,
      @RequestParam(defaultValue = "false") boolean includeQa,
      @RequestParam(defaultValue = "false") boolean includeDownloads) throws NoSuchAlgorithmException {
    if (!authorized(authorization)) return ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build();
    if (days < 1 || days > 90) return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();

    long since = since(days);
    var browsers = new HashMap<String, BrowserActivity>();
    db.query("""
        select visitor_id, landing_path, source, practice_completed, practice_downloaded, is_qa
        from desk_acquisition_visitor where landed_at >= ?
        """, row -> {
          browsers.put(row.getString("visitor_id"), new BrowserActivity(
              new Landing(row.getString("landing_path"), row.getString("source")),
              row.getBoolean("practice_completed"), row.getBoolean("practice_downloaded"),
              row.getBoolean("is_qa"), new ArrayList<>()));
        }, since);

    var unlinked = new HashMap<Landing, Counts>();
    var qaUnlinked = new HashMap<Landing, Counts>();
    for (WorkspaceActivity workspace : activitySince(since).values()) {
      if (!workspace.qa && !TRACKED_SOURCES.contains(workspace.landing.source())) continue;
      BrowserActivity browser = browsers.get(workspace.visitorId);
      if (browser != null && browser.landing().equals(workspace.landing)) {
        browser.workspaces().add(workspace);
      } else if (workspace.visitorId == null) {
        countWorkspace(workspace.qa ? qaUnlinked : unlinked, workspace);
      }
    }

    var groups = new HashMap<Landing, Counts>();
    var qaGroups = new HashMap<Landing, Counts>();
    for (BrowserActivity browser : browsers.values()) {
      var cohort = browser.qa() ? qaGroups : groups;
      Counts counts = cohort.computeIfAbsent(browser.landing(), key -> new Counts());
      List<WorkspaceActivity> workspaces = browser.workspaces();
      counts.visitors++;
      if (browser.practiceCompleted()) counts.samples++;
      if (browser.practiceDownloaded()) counts.sampleDownloads++;
      if (!workspaces.isEmpty()) counts.signups++;
      if (workspaces.stream().anyMatch(workspace -> workspace.practiceCompleted)) counts.sampleSignups++;
      if (workspaces.stream().anyMatch(workspace -> workspace.inspections > 0)) counts.firstReports++;
      if (workspaces.stream().anyMatch(workspace -> workspace.inspections > 1)) counts.secondInspections++;
      if (workspaces.stream().anyMatch(workspace -> workspace.reportDays.size() > 1)) counts.returnedOnLaterDay++;
    }
    var rows = funnelRows(groups, includeDownloads);
    var signups = signupRows(unlinked);
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Robots-Tag", "noindex")
        .body(includeQa ? new FunnelWithQa(rows, signups, funnelRows(qaGroups, includeDownloads), signupRows(qaUnlinked))
                        : new Funnel(rows, signups));
  }

  private static List<FunnelRow> funnelRows(Map<Landing, Counts> groups, boolean includeDownloads) {
    var rows = new ArrayList<FunnelRow>();
    groups.forEach((landing, counts) -> rows.add(new FunnelRow(landing.path(), landing.source(),
        counts.visitors, counts.samples, counts.signups, counts.sampleSignups, counts.firstReports,
        counts.secondInspections, counts.returnedOnLaterDay, includeDownloads ? counts.sampleDownloads : null)));
    rows.sort(Comparator.comparingLong(FunnelRow::visitors).reversed()
        .thenComparing(FunnelRow::landingPath).thenComparing(FunnelRow::source));
    return rows;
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
        select s.team_id, s.landing_path, s.source, s.practice_completed, s.visitor_id, s.is_qa, v.details
        from desk_acquisition_signup s
        left join desk_visit v on v.team_id = s.team_id
          and exists (select 1 from desk_report r where r.team_id = v.team_id and r.visit_id = v.id)
        where s.signup_at >= ?
        """, result -> {
          String team = result.getString("team_id");
          var landing = new Landing(result.getString("landing_path"), result.getString("source"));
          boolean practiced = result.getBoolean("practice_completed");
          String visitorId = result.getString("visitor_id");
          boolean qa = result.getBoolean("is_qa");
          var workspace = activity.computeIfAbsent(team, key -> new WorkspaceActivity(landing, practiced, visitorId, qa));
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
