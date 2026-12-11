package owner.backflow.desk;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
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
  private static final Logger LOG = LoggerFactory.getLogger(AcquisitionTracking.class);
  private static final Set<String> SOURCES = Set.of("google_search", "bing_search", "resource");
  private static final Pattern PATH =
      Pattern.compile("/(?:[a-z0-9][a-z0-9-]*/)*[a-z0-9][a-z0-9-]*/?");
  private final JdbcTemplate db;
  private final byte[] tokenHash;

  record Row(String landingPath, String source, long signups, long firstReports) {}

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

    var cookies = request.getCookies();
    if (cookies == null) return;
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
            insert into desk_acquisition_signup(team_id, landing_path, source, signup_at)
            values (?, ?, ?, ?)
            """, user.team(), landing[1], landing[0], System.currentTimeMillis());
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
    List<Row> rows = db.query("""
        select s.landing_path, s.source, count(*) as signups,
            sum(case when exists
                (select 1 from desk_report r where r.team_id = s.team_id)
                then 1 else 0 end) as first_reports
        from desk_acquisition_signup s
        where s.signup_at >= ?
        group by s.landing_path, s.source
        order by signups desc, s.landing_path, s.source
        """, (row, index) -> new Row(row.getString("landing_path"), row.getString("source"),
            row.getLong("signups"), row.getLong("first_reports")), since);
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .header("X-Robots-Tag", "noindex").body(rows);
  }
}
