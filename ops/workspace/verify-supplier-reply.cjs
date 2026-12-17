const assert = require('node:assert/strict');
const { randomUUID } = require('node:crypto');
const { setTimeout: delay } = require('node:timers/promises');
const { devices, webkit } = require('playwright');

const supplier = 'Portland Water Bureau';
const reason = 'Synthetic verification only. The assembly serial for this sample should be DEMO-102-R1.';
const requestHeaders = { 'X-Desk-Request': 'field-desk' };

async function verify(browserType, app, opsToken, send) {
  const browser = await browserType.launch();
  try {
    const phone = await browser.newContext({
      ...devices['iPhone 13'],
      timezoneId: 'America/Los_Angeles',
      serviceWorkers: 'block',
    });
    async function api(path, data, headers = requestHeaders) {
      const url = app + 'api/' + path;
      const res = data === undefined ? await phone.request.get(url) :
        await phone.request.post(url, { headers, data, maxRedirects: 0 });
      assert(res.ok(), path.split('/')[0] + ' returned HTTP ' + res.status());
      return res.json();
    }
    const home = await api('sample', {});
    const visit = await api('visits/' + home.visits[0].id);
    const item = visit.items.find(({ asset }) => asset.serial === 'DEMO-102');
    assert.equal(visit.utility, supplier);
    await api('visits/' + visit.id + '/items/' + item.asset.id, {
      opId: randomUUID(), version: item.version, action: 'approve',
    });
    const group = (await api('filing-batches')).suppliers.find(({ name }) => name === supplier);
    const row = group.reports.find(({ serial }) => serial === 'DEMO-102');
    const batch = await api('filing-batches/record', {
      requestId: randomUUID(), supplier, recipient: 'utility@example.invalid', reports: [row.pick],
    });
    const route = 'ops/supplier-reply-verification/' + batch.id;
    const unauthenticated = await phone.request.post(app + 'api/' + route, {
      headers: requestHeaders, data: {},
    });
    assert.equal(unauthenticated.status(), 401);
    const { address } = await api(route, {}, { ...requestHeaders, Authorization: 'Bearer ' + opsToken });

    const page = await phone.newPage();
    const day = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'America/Los_Angeles', year: 'numeric', month: '2-digit', day: '2-digit',
    }).format(new Date());
    await page.goto(app + '#office/closeout/' + day);
    await page.getByRole('heading', { name: 'Day closeout', exact: true }).waitFor();
    await page.getByText('No supplier replies to review.', { exact: true }).waitFor();
    const subject = 'Synthetic supplier rejection ' + randomUUID();
    await send({ address, subject, text: reason });
    console.log('PASS: one synthetic reply was accepted for the controlled inbound address.');

    let reply;
    for (let check = 0; check < 36; check++) {
      const inbox = await api('supplier-replies');
      reply = inbox.replies.find((entry) => entry.subject === subject);
      if (reply) break;
      await delay(5000);
    }
    assert(reply, 'Timed out waiting for the supplier reply.');
    assert.equal(reply.reports.length, 1);
    assert.equal(reply.suggestedReport, row.pick.reportId);
    assert.equal(reply.body, reason);
    await page.getByRole('link', { name: /Alder Plaza · DEMO-102 · Revision/ }).tap({ timeout: 40000 });
    const note = page.getByLabel('Supplier’s rejection reason');
    await note.waitFor();
    assert.equal(await note.inputValue(), reason);
    await page.getByLabel('Rejection category').selectOption('Assembly identity');
    await page.getByRole('button', { name: 'Record rejection', exact: true }).tap();
    await page.getByRole('alert').filter({ hasText: reason }).waitFor();
    await page.getByRole('button', { name: 'Record a correction', exact: true }).tap();
    await page.getByLabel('Verified assembly serial').fill('DEMO-102-R1');
    await page.getByLabel('What changed before resubmission?').fill('Read the fictional assembly label.');
    await page.getByRole('button', { name: 'Issue corrected revision', exact: true }).tap();
    await page.getByText('Corrected revision issued.', { exact: true }).waitFor();

    const edited = await api('visits/' + visit.id);
    const current = edited.items.find(({ asset }) => asset.id === item.asset.id);
    const corrected = current.documents.at(-1);
    assert.notEqual(corrected.id, row.pick.reportId);
    assert.equal(current.asset.serial, 'DEMO-102-R1');
    assert.equal(current.filingProblems.at(-1).replyId, reply.id);
    assert.equal((await api('supplier-replies/' + reply.id)).reviewed, true);
    const pdf = await phone.request.get(app + 'api/reports/' + corrected.id + '.pdf');
    assert(pdf.ok());
    assert.equal((await pdf.body()).subarray(0, 5).toString(), '%PDF-');
    console.log('PASS: the inbound body linked to the exact report in mobile closeout, prefilled the reason, and the sample correction produced a new PDF.');
  } finally {
    await browser.close();
  }
}

async function verifyProduction() {
  const { APP_OPS_VERIFICATION_TOKEN, DESK_RESEND_API_KEY, DESK_RESEND_FROM,
    DESK_RESEND_REPLY_DOMAIN: domain } = process.env;
  assert(APP_OPS_VERIFICATION_TOKEN && DESK_RESEND_API_KEY && DESK_RESEND_FROM);
  assert.match(domain, /^[a-z0-9-]+\.resend\.app$/);
  await verify(webkit, 'https://backflowpath.com/workspace/', APP_OPS_VERIFICATION_TOKEN, async (mail) => {
    const parts = mail.address.split('@');
    assert.equal(parts.length, 2, 'The synthetic recipient must be one address.');
    assert.match(parts[0], /^report-[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/);
    assert(parts[1] === domain, 'The synthetic recipient must use the configured inbound domain.');
    const result = await fetch('https://api.resend.com/emails', {
      method: 'POST',
      redirect: 'error',
      headers: {
        Authorization: 'Bearer ' + DESK_RESEND_API_KEY,
        'Content-Type': 'application/json',
        'Idempotency-Key': 'backflowpath-inbound-check-' + randomUUID(),
      },
      body: JSON.stringify({ from: DESK_RESEND_FROM, to: [mail.address], subject: mail.subject, text: mail.text }),
      signal: AbortSignal.timeout(15000),
    });
    assert(result.ok, 'Resend rejected the synthetic reply with HTTP ' + result.status);
  });
}

module.exports = { verify };
if (require.main === module) verifyProduction().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
