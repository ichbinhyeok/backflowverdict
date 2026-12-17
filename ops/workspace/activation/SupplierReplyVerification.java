package owner.backflow.desk;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpServletRequest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SupplierReplyVerification {
  private final Accounts accounts;
  private final JdbcTemplate db;
  private final SupplierReplies replies;
  private final AcquisitionTracking operations;

  SupplierReplyVerification(Accounts accounts, JdbcTemplate db, SupplierReplies replies,
      AcquisitionTracking operations) {
    this.accounts = accounts;
    this.db = db;
    this.replies = replies;
    this.operations = operations;
  }

  record Recipient(String address) {}

  // The operations check can route an email to a sample batch that was recorded without sending.
  @Transactional
  @PostMapping("/api/ops/supplier-reply-verification/{id}")
  ResponseEntity<Recipient> recipient(@PathVariable UUID id, HttpServletRequest request,
      @RequestHeader(name = "Authorization", defaultValue = "") String authorization)
      throws NoSuchAlgorithmException {
    if (!operations.authorized(authorization)) return ResponseEntity.status(401).build();
    var user = accounts.user(request);
    user.office();
    if (!user.demo() || !replies.list(user).enabled()) return ResponseEntity.notFound().build();
    db.queryForObject("select id from desk_team where id=? for update", String.class, user.team());
    String batchId = id.toString();
    var match = db.query("select details from desk_filing_batch where team_id=? and id=?",
        (rs, row) -> Records.read(rs.getString(1), FilingBatches.Batch.class), user.team(), batchId);
    if (match.isEmpty()) return ResponseEntity.notFound().build();
    var batch = match.getFirst();
    if (!"Email".equals(batch.channel()) || !"utility@example.invalid".equals(batch.recipient())
        || !"Portland Water Bureau".equals(batch.supplier()) || batch.reports().size() != 1)
      return ResponseEntity.notFound().build();
    var address = db.query("select reply_address from desk_supplier_email where team_id=? and id=?",
        (rs, row) -> rs.getString(1), user.team(), batchId);
    if (!address.isEmpty()) {
      if (address.getFirst() == null) return ResponseEntity.notFound().build();
      return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Recipient(address.getFirst()));
    }
    var attempt = new FilingBatches.Attempt(batch, List.of(), "");
    db.update("insert into desk_supplier_email(team_id,id,state,updated_at,details) values(?,?,?,?,?)",
        user.team(), batchId, "Recorded", Records.now(), Records.json(attempt));
    replies.register(user, batchId, new MimeMessage(Session.getInstance(new Properties())));
    String recipient = db.queryForObject("select reply_address from desk_supplier_email where team_id=? and id=?",
        String.class, user.team(), batchId);
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Recipient(recipient));
  }
}
