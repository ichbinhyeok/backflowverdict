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
  private static final ZoneId REPORT_DAY_ZONE = ZoneId.of("America/Los_Angeles");
  private static final Logger LOG = LoggerFactory.getLogger(AcquisitionTracking.class);
  private static final Set<String> SOURCES = Set.of("google_search", "bing_search", "resource");
  private static final Pattern PATH =
      Pattern.compile("/(?:(?:[a-z0-9][a-z0-9-]*/)*[a-z0-9][a-z0-9-]*/?)?");
  private final JdbcTemplate db;
  private final byte[] tokenHash;

  record Row(String landingPath, String source, long signups, long sampleSignups, long firstReports,
             long secondInspections, long returnedOnLaterDay) {}

  private record Landing(String path, String source) {}

  private static final class WorkspaceActivity {
    final Landing landing;
    final boolean practiceCompleted;
    final Set<LocalDate> reportDays = new HashSet<>();
    int inspections;

    WorkspaceActivity(Landing landing, boolean practiceCompleted) {
      this.landing = landing;
      this.practiceCompleted = practiceCompleted;
    }
  }

  private static final class Counts {
    long signups, sampleSignups, firstReports, secondInspections, returnedOnLaterDay;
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
    String email = user.email().toLowerCase(java.util.Locale.ROOT);
    if (email.endsWith(".invalid") || email.endsWith("@resend.dev")) return;

    var cookies = request.getCookies();
    if (cookies == null) return;
    boolean practiceCompleted = false;
    for (Cookie cookie : cookies) {
      if (PRACTICE_COOKIE.equals(cookie.getName()) && "portland".equals(cookie.getValue())) {
        practiceCompleted = true;
        break;
      }
    }
    for (Cookie cookie : cookies) {
      if (!COOKIE.equals(cookie.getName()) || cookie.getValue().length() > 800) continue;
      String[] landing;
      try {
        landing = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8).split("\\|", -1);
      } catch (IllegalArgumentException invalidCookie) {
        return;
      }
      if (landing.length != 2 || !SOURCES.contains(landing[0]) || landing[1].length() > 220
          || !PATH.matcher(landing[1]).matches()) return;
      try {
        db.update("""
            insert into desk_acquisition_signup(team_id, landing_path, source, signup_at, practice_completed)
            values (?, ?, ?, ?, ?)
            """, user.team(), landing[1], landing[0], System.currentTimeMillis(), practiceCompleted);
      } catch (DuplicateKeyException alreadyRecorded) {
        return;
      } catch (DataAccessException failure) {
        LOG.warn("Could not record the workspace acquisition signup.", failure);
      }
      return;
    }
  }

  @GetMapping("/api/ops/acquisition")
  ResponseEntity<List<Row>> summary(
      @RequestHeader(value = "Authorization", defaultValue = "") String authorization,
      @RequestParam(defaultValue = "30") int days) throws NoSuchAlgorithmException {
    if (tokenHash.length != 32 || !authorization.startsWith("Bearer ") || !MessageDigest.isEqual(
        tokenHash, MessageDigest.getInstance("SHA-256")
            .digest(authorization.substring("Bearer ".length()).getBytes(StandardCharsets.UTF_8)))) {
      return ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build();
    }

    if (days < 1 || days > 365) {
      return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();
    }
    long since = System.currentTimeMillis() - Duration.ofDays(days).toMillis();
    var activity = new HashMap<String, WorkspaceActivity>();
    db.query("""
        select s.team_id, s.landing_path, s.source, s.practice_completed, v.details
        from desk_acquisition_signup s
        left join desk_visit v on v.team_id = s.team_id
          and exists (select 1 from desk_report r where r.team_id = v.team_id and r.visit_id = v.id)
        where s.signup_at >= ?
        """, result -> {
          String team = result.getString("team_id");
          var landing = new Landing(result.getString("landing_path"), result.getString("source"));
          boolean practiced = result.getBoolean("practice_completed");
          var workspace = activity.computeIfAbsent(team, key -> new WorkspaceActivity(landing, practiced));
          String details = result.getString("details");
          if (details == null) return;
          workspace.inspections++;
          LocalDate firstIssueDay = firstIssueDay(Records.read(details, Records.Visit.class));
          if (firstIssueDay != null) workspace.reportDays.add(firstIssueDay);
        }, since);

    var groups = new HashMap<Landing, Counts>();
    for (WorkspaceActivity workspace : activity.values()) {
      Counts counts = groups.computeIfAbsent(workspace.landing, key -> new Counts());
      counts.signups++;
      if (workspace.practiceCompleted) counts.sampleSignups++;
      if (workspace.inspections > 0) counts.firstReports++;
      if (workspace.inspections > 1) counts.secondInspections++;
      if (workspace.reportDays.size() > 1) counts.returnedOnLaterDay++;
    }
    var rows = new ArrayList<Row>();
    groups.forEach((landing, counts) -> rows.add(new Row(landing.path(), landing.source(), counts.signups,
        counts.sampleSignups, counts.firstReports, counts.secondInspections, counts.returnedOnLaterDay)));
    rows.sort(Comparator.comparingLong(Row::signups).reversed()
        .thenComparing(Row::landingPath).thenComparing(Row::source));
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .header("X-Robots-Tag", "noindex").body(rows);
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
