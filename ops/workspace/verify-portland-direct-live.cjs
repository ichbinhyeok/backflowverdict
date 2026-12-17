const assert = require('node:assert/strict');
const { randomUUID } = require('node:crypto');
const { setTimeout: delay } = require('node:timers/promises');
const { devices, webkit } = require('playwright');

const host = 'https://backflowpath.com';
const workspace = host + '/workspace';
const guide = '/cities/oregon/portland/submit-backflow-report';
const adminPath = '/admin/acquisition?days=7&pagePath=' + encodeURIComponent(guide);
const timezoneId = 'America/Los_Angeles';
const phone = { ...devices['iPhone 13'], timezoneId, reducedMotion: 'reduce', serviceWorkers: 'block' };
const fields = ['visitors', 'samples', 'signups', 'sampleSignups', 'firstReports', 'secondInspections', 'returnedOnLaterDay'];
const allowed = new Set([
  '/admin/login', '/admin/acquisition/qa', '/workspace/api/acquisition/visit',
  '/workspace/api/auth/email/send', '/workspace/api/auth/email/verify', '/workspace/api/auth/workspace',
  '/workspace/api/start-test', '/workspace/api/invoices',
]);
const suffix = randomUUID().slice(0, 10);
const company = 'Internal QA Portland ' + suffix;
const serial = 'QA-PDX-' + suffix;
const street = '17 Fictional QA Lane, Portland, OR';
const day = (date) => new Intl.DateTimeFormat('en-CA', {
  timeZone: timezoneId, year: 'numeric', month: '2-digit', day: '2-digit',
}).format(date);

function cells(row) {
  return fields.map((key) => row?.[key] || 0);
}

async function counts() {
  const result = await fetch(workspace + '/api/ops/acquisition/funnel?includeQa=true&days=7', {
    headers: { Authorization: 'Bearer ' + process.env.APP_OPS_VERIFICATION_TOKEN },
    signal: AbortSignal.timeout(10000),
  });
  assert(result.ok, 'Acquisition API HTTP ' + result.status);
  const data = await result.json();
  const direct = (rows) => rows.find((row) => row.source === 'direct' && row.landingPath === guide);
  return { qa: cells(direct(data.qaRows)), real: cells(direct(data.rows)) };
}

function difference(after, before) {
  return after.map((n, index) => n - before[index]);
}

async function expectQa(before, target) {
  for (let attempt = 0; attempt < 16; attempt++) {
    const after = await counts();
    const diff = difference(after.qa, before.qa);
    if (diff.every((value, index) => value === target[index])) return after;
    if (diff.some((value, index) => value > target[index])) {
      throw Error('Unexpected QA movement ' + JSON.stringify(diff));
    }
    await delay(900);
  }
  throw Error('Expected QA milestones did not appear');
}

async function receiveCode(address) {
  async function inbox(path) {
    const response = await fetch('https://api.resend.com/emails/receiving' + path, {
      headers: { Authorization: 'Bearer ' + process.env.DESK_RESEND_RECEIVING_KEY },
      redirect: 'error', signal: AbortSignal.timeout(10000),
    });
    assert(response.ok, 'Test inbox HTTP ' + response.status);
    return response.json();
  }
  for (let attempt = 0; attempt < 18; attempt++) {
    const list = await inbox('?limit=10&to=' + encodeURIComponent(address));
    const found = list.data.find((message) => message.subject === 'Your BackflowPath sign-in code' &&
      message.to.includes(address));
    if (found) {
      assert.match(found.id, /^[a-z0-9-]{36}$/);
      const message = await inbox('/' + found.id);
      const code = /code is\s+(\d{6})/i.exec(message.text)?.[1];
      assert.match(code, /^\d{6}$/);
      return code;
    }
    await delay(5000);
  }
  throw Error('Internal email sign-in code did not arrive');
}

function role(page, kind, name) {
  return page.getByRole(kind, { name, exact: typeof name === 'string' });
}

function tap(page, kind, name) {
  return role(page, kind, name).tap();
}

function field(page, name) {
  return page.getByLabel(name, { exact: true });
}

async function fill(page, values) {
  for (const [name, value] of Object.entries(values)) await field(page, name).fill(value);
}

async function inspect(page, calibration, values) {
  await fill(page, { 'Check 1 · psid': values[0], 'Check 2 · psid': values[1] });
  for (const [name, value] of Object.entries({
    'Check 1 condition': 'Tight', 'Check 2 condition': 'Tight',
    'Recorded result': 'Passed', 'Water service restored?': 'Yes',
  })) await field(page, name).selectOption(value);
  await tap(page, 'button', 'Continue to sign-off');
  await fill(page, { 'Certification number': 'INTERNAL-QA-CERT', 'Test kit model': 'Synthetic gauge',
    'Kit serial number': 'INTERNAL-QA-GAUGE', 'Kit calibration date': calibration });
  await tap(page, 'button', 'Draw tester signature');
  const pad = role(page, 'img', 'Draw your signature');
  await pad.scrollIntoViewIfNeeded();
  const bounds = await pad.boundingBox();
  assert(bounds && bounds.width > 145 && bounds.height > 95);
  await page.mouse.move(bounds.x + 18, bounds.y + 72);
  await page.mouse.down();
  for (const [x, y] of [[40, 30], [64, 86], [104, 40], [130, 67]]) {
    await page.mouse.move(bounds.x + x, bounds.y + y, { steps: 6 });
  }
  await page.mouse.up();
  await tap(page, 'button', 'Save signature');
  await role(page, 'checkbox', /I certify that I performed/).check();
  await tap(page, 'button', 'Sign and send for review');
  await tap(page, 'button', 'Approve my report');
  await role(page, 'heading', 'Report & invoice').waitFor();
}

async function get(context, pathname) {
  const response = await context.request.get(workspace + '/api/' + pathname);
  assert.equal(response.status(), 200, 'GET ' + pathname.split('/')[0]);
  return response;
}

async function verifySavedReport(context, started) {
  const saved = await (await get(context, 'visits/' + started.visit.id)).json();
  const item = saved.items.find((row) => row.asset.id === started.assetId);
  assert(item && item.phase === 'approved' && item.test.drawnSignature.strokes.length > 0);
  const report = item.documents.at(-1);
  assert(report && !report.sent && !report.receipt, 'The report must remain unsent and have no receipt');
  const pdf = await get(context, 'reports/' + report.id + '.pdf');
  assert.equal((await pdf.body()).subarray(0, 5).toString(), '%PDF-');
  return item;
}

async function start(page, button) {
  const [response] = await Promise.all([
    page.waitForResponse((response) => response.url() === workspace + '/api/start-test'),
    tap(page, 'button', button),
  ]);
  assert.equal(response.status(), 200, 'Could not start the inspection');
  return response.json();
}

async function main() {
  assert(process.env.APP_ADMIN_USERNAME && process.env.APP_ADMIN_PASSWORD && process.env.APP_OPS_VERIFICATION_TOKEN);
  assert(process.env.DESK_RESEND_RECEIVING_KEY);
  const mailDomain = process.env.DESK_RESEND_REPLY_DOMAIN;
  assert.match(mailDomain, /^[a-z0-9-]+\.resend\.app$/);
  const loginEmail = 'direct-portland-qa-' + suffix + '@' + mailDomain;
  const browser = await webkit.launch();
  const blocked = [];
  const requested = [];
  const errors = [];
  async function newPhone(options = {}) {
    const context = await browser.newContext({ ...phone, ...options });
    await context.route('**/*', async (route) => {
      const request = route.request();
      const url = new URL(request.url());
      if (url.origin !== host) return route.abort();
      if (request.method() === 'GET') {
        if (!url.pathname.includes('/samples/') && !url.pathname.endsWith('.eml')) return route.continue();
      } else if (request.method() === 'POST') {
        if (allowed.has(url.pathname)) {
          if (url.pathname !== '/workspace/api/auth/email/send' || request.postDataJSON().email === loginEmail)
            return route.continue();
        }
        if (/^\/workspace\/api\/visits\/[a-f0-9-]+\/items\/[a-f0-9-]+$/.test(url.pathname) &&
          ['complete', 'approve'].includes(request.postDataJSON()?.action)) return route.continue();
      }
      blocked.push(request.method() + ' ' + url.pathname.replace(/[a-f0-9-]{36}/g, ':id'));
      return route.abort();
    });
    const page = await context.newPage();
    page.setDefaultTimeout(22000);
    page.on('pageerror', (error) => errors.push(error.name));
    page.on('request', (request) => requested.push(new URL(request.url()).pathname));
    return { context, page };
  }

  try {
    const before = await counts();
    const { context, page } = await newPhone();
    await page.goto(host + adminPath);
    await page.locator('input[name="username"]').fill(process.env.APP_ADMIN_USERNAME);
    await page.locator('input[name="password"]').fill(process.env.APP_ADMIN_PASSWORD);
    await page.locator('form[action="/admin/login"] button[type="submit"]').click();
    await role(page, 'heading', 'Acquisition').waitFor();
    await tap(page, 'button', 'Start Portland QA');
    await page.waitForURL(host + guide);
    const cookies = await context.cookies(host);
    assert(cookies.some((cookie) => cookie.name === 'bfp_acquisition_qa' && cookie.httpOnly));
    const direct = role(page, 'link', 'Start a real inspection');
    const box = await direct.boundingBox();
    assert(box && box.y + box.height <= await page.evaluate(() => innerHeight));
    await direct.tap();
    await page.waitForURL(workspace + '/#signup/start-test');
    await role(page, 'heading', 'Create a free workspace').waitFor();
    await expectQa(before, [1, 0, 0, 0, 0, 0, 0]);
    await fill(page, { 'Email address': loginEmail });
    await tap(page, 'button', 'Send a sign-in code');
    await role(page, 'heading', 'Check your email').waitFor();
    await fill(page, { 'Email code': await receiveCode(loginEmail) });
    await tap(page, 'button', 'Continue');
    await role(page, 'heading', 'Create your workspace').waitFor();
    await fill(page, { 'Your name': 'Synthetic Portland QA Tester', 'Company name': company });
    await tap(page, 'button', 'Create workspace');
    await page.waitForURL(workspace + '/#start-test');
    await role(page, 'heading', 'Start a test').waitFor();
    await expectQa(before, [1, 0, 1, 0, 0, 0, 0]);
    console.log('PASS live iPhone: signed internal QA, visible direct entry, real email code and a new workspace; no practice step.');

    assert.equal(await field(page, 'Water supplier').inputValue(), '');
    await field(page, 'Water supplier').selectOption('Portland Water Bureau');
    await field(page, 'Assembly type').selectOption('DCVA');
    await fill(page, { 'Customer / owner': 'Internal QA Fixture Customer', 'Street address': street,
      'Site contact email': loginEmail, 'Serial number': serial, 'Location at site': 'Pump room' });
    await page.getByText('Additional assembly details', { exact: true }).tap();
    await fill(page, { 'Water supplier ID': 'SYNTHETIC-PDX-' + suffix, Manufacturer: 'Synthetic Valve', Model: 'QA-DC', Size: '1 in' });
    const first = await start(page, 'Save site and start test');
    await inspect(page, first.visit.date, ['2.5', '2.2']);
    await tap(page, 'button', 'Prepare invoice');
    await fill(page, { 'Inspection price · USD': '65.00' });
    await tap(page, 'button', 'Issue invoice · USD 65.00');
    await tap(page, 'button', 'View PDFs');
    const documents = role(page, 'dialog', 'Documents');
    await role(documents, 'img', 'Inspection report PDF, page 1').waitFor();
    await tap(documents, 'tab', 'Invoice');
    await role(documents, 'img', 'Customer invoice PDF, page 1').waitFor();
    await tap(documents, 'button', 'Close');
    const original = await verifySavedReport(context, first);
    assert(original.invoiceId);
    assert.equal((await (await get(context, 'invoices/' + original.invoiceId + '.pdf')).body()).subarray(0, 5).toString(), '%PDF-');
    const delivery = await (await get(context, 'invoices/email-delivery')).json();
    assert(!delivery[original.invoiceId]);
    await expectQa(before, [1, 0, 1, 0, 1, 0, 0]);
    console.log('PASS live iPhone: drew a signature, issued the first Portland report and $65 invoice, and opened both PDFs; both unsent.');

    // Use a new phone context with session cookies only, so all saved site and assembly data must come from the server.
    const { context: freshContext, page: fresh } = await newPhone({ storageState: {
      cookies: await context.cookies(), origins: [],
    } });
    const nextDate = new Date(Date.parse(first.visit.date + 'T20:00:00.000Z') + 86400000);
    await fresh.clock.setFixedTime(nextDate);
    await fresh.goto(workspace + '/#start-test');
    await fill(fresh, { 'Find a site or assembly': serial });
    await fresh.getByText(street, { exact: true }).waitFor();
    const second = await start(fresh, 'Test ' + serial + ' · Pump room');
    assert.notEqual(second.visit.id, first.visit.id);
    assert.equal(second.assetId, first.assetId);
    assert.equal(second.visit.date, day(nextDate));
    assert.equal(second.visit.address, street);
    assert.equal(second.visit.utility, 'Portland Water Bureau');
    const asset = second.visit.items.find((item) => item.asset.id === first.assetId).asset;
    assert.deepEqual([asset.serial, asset.location, asset.type, asset.make, asset.model, asset.size, asset.utilityId],
      [serial, 'Pump room', 'DCVA', 'Synthetic Valve', 'QA-DC', '1 in', 'SYNTHETIC-PDX-' + suffix]);
    assert.equal(await field(fresh, 'Check 1 · psid').inputValue(), '');
    assert.equal(await field(fresh, 'Check 2 · psid').inputValue(), '');
    await inspect(fresh, first.visit.date, ['2.6', '2.4']);
    await verifySavedReport(freshContext, second);
    console.log('PASS live iPhone: a distinct, simulated next-day visit recalled the saved address, supplier and assembly details with blank readings; second report issued unsent.');

    const after = await expectQa(before, [1, 0, 1, 0, 1, 1, 0]);
    assert.deepEqual(difference(after.real, before.real), [0, 0, 0, 0, 0, 0, 0], 'Customer cohort changed during this check');
    await page.goto(host + adminPath);
    await role(page, 'heading', 'Acquisition').waitFor();
    const row = page.locator('section[aria-labelledby="acq-qa"] tbody tr').filter({ hasText: guide })
      .filter({ has: page.getByRole('cell', { name: 'Direct', exact: true }) });
    assert.deepEqual((await row.locator('td').allTextContents()).slice(1).map(Number), after.qa);
    await tap(page, 'button', 'End QA session');
    await role(page, 'button', 'Start Portland QA').waitFor();
    assert(!(await context.cookies(host)).some(({ name }) => name === 'bfp_acquisition_qa'));
    assert(!requested.some((url) => url.endsWith('/api/sample') || url.includes('/samples/')));
    assert.deepEqual(errors, []);
    assert.deepEqual(blocked, [], 'The browser attempted a request outside the allowlist');
    console.log('PASS dashboard Internal QA / Portland / Direct deltas: landing +1, sample 0, signup +1, after sample 0, first report +1, next inspection +1, later issuance day 0. Ordinary cohort delta 0. No report or invoice send requests.');
  } finally {
    await browser.close();
  }
}

main().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
