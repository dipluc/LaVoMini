export const meta = {
  name: 'auco-seed-audit-design',
  description: 'Audit AoSach hardcoded geo/mock data, then design a large 613 Au Co seed dataset + spatial query layer',
  phases: [
    { title: 'Audit', detail: 'Six modality sweeps over Java, XML, DB, map, consumers, tests' },
    { title: 'Design', detail: 'Three independent architecture proposals' },
    { title: 'Judge', detail: 'Three lenses score the proposals' },
    { title: 'Synthesize', detail: 'Merge winner + grafts into one buildable spec' },
  ],
}

const ROOT = 'D:/Áo Sạch'
const SRC = ROOT + '/app/src/main/java/com/example/myapplication'
const RES = ROOT + '/app/src/main/res'
const TEST = ROOT + '/app/src/test/java/com/example/myapplication'

const CONTEXT = [
  'PROJECT: Android app at ' + ROOT + ' (single Gradle module :app, Java + XML Views, NO Compose; compileSdk 37, minSdk 24; AGP 9.6.0-alpha03; deps: appcompat, material, constraintlayout, recyclerview, osmdroid 6.1.20, play-services-location 21.3.0; JUnit4 only).',
  'Java sources: ' + SRC,
  'Resources:   ' + RES,
  'Unit tests:  ' + TEST,
  '',
  'DOMAIN: "Áo Sạch" / "XanhSM" -- a laundry pickup + electric-bike delivery app. Roles: CUSTOMER, SHIPPER, SHOP, STAFF, ADMIN.',
  'ARCHITECTURE: core/database (AppDatabaseHelper + AuCoDataset seeders, SQLite, db name "giathub_aosach.db", DATABASE_VERSION 4), core/map (XanhMapManager osmdroid wrapper, OsrmRoutingService), core/navigation (Flow screen-key router), core/session (SessionManager, ShopFilterPrefs), core/ui (XanhModalSheet), feature/home, feature/auth, feature/customer, feature/shipper, feature/shop, feature/staff, feature/admin, feature/ecosystem.',
  'Map screens: feature/customer/XanhMapActivity (GPS + 5 patrol vehicles), feature/customer/Kh01Activity (shop explore map), feature/customer/Kh22Activity (delivery tracking).',
  '',
  'GEO TARGET (the one hard truth): the demo dataset must be centered on 613 Au Co, Phuong 13, Quan Binh Thanh, TP.HCM. The project\'s own convention places it at lat 10.79480, lon 106.72050 (see AuCoDataset AU_CO_SHOPS row 0). The OLD demo area was 12 Nguyen Gia Tri, Phuong 25 (lat 10.8031, lon 106.7147) and must be eliminated from code, not just from data.',
  '',
  'GOAL being designed: (a) seed a MUCH LARGER volume of realistic mock data into SQLite, (b) every geo point / address / distance in the app must be derived from that seeded data and correct relative to 613 Au Co, (c) ship a complete, coherent customer feature flow (shop discovery -> filter -> shop detail -> select services -> cart -> checkout) backed by the large dataset, (d) real spatial queries (distance computed from lat/lon) instead of hand-written distance_km constants, (e) idempotent migration that never destroys user data.',
  '',
  'RULES FOR YOUR OUTPUT: be concrete and evidence-based. Cite exact file paths and line numbers you actually read. Never invent APIs, class names, resources, or line numbers you did not verify. If you are unsure whether something exists, say so explicitly rather than guessing.',
].join('\n')

const AUDIT_SCHEMA = {
  type: 'object',
  properties: {
    findings: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          file: { type: 'string', description: 'Repo-relative path' },
          line: { type: 'number' },
          symbol: { type: 'string', description: 'method/field/element name' },
          kind: {
            type: 'string',
            enum: ['geo-constant', 'address-literal', 'mock-count', 'seed-data', 'consistency-bug', 'schema-gap', 'consumer-assumption', 'test-gap', 'other'],
          },
          current: { type: 'string', description: 'the literal / current behaviour, verbatim' },
          problem: { type: 'string', description: 'why this is wrong or fragile, with evidence' },
          impact: { type: 'string', description: 'what breaks for the user if left as-is' },
          suggestedFix: { type: 'string', description: 'concrete fix' },
        },
        required: ['file', 'kind', 'current', 'problem', 'suggestedFix'],
      },
    },
    notes: { type: 'string', description: 'free-form summary of what you verified and how' },
  },
  required: ['findings', 'notes'],
}

const DESIGN_SCHEMA = {
  type: 'object',
  properties: {
    approachName: { type: 'string' },
    summary: { type: 'string' },
    files: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          path: { type: 'string' },
          role: { type: 'string' },
          keyApis: { type: 'array', items: { type: 'string' } },
          isNew: { type: 'boolean' },
        },
        required: ['path', 'role'],
      },
    },
    schemaChanges: { type: 'array', items: { type: 'string' } },
    dataModel: { type: 'string' },
    seedingStrategy: { type: 'string' },
    geoQueryApproach: { type: 'string' },
    migrationPlan: { type: 'string' },
    callSiteChanges: { type: 'array', items: { type: 'string' } },
    risks: { type: 'array', items: { type: 'string' } },
    testPlan: { type: 'array', items: { type: 'string' } },
    openQuestions: { type: 'array', items: { type: 'string' } },
  },
  required: ['approachName', 'summary', 'files', 'schemaChanges', 'dataModel', 'seedingStrategy', 'geoQueryApproach', 'migrationPlan', 'callSiteChanges', 'risks', 'testPlan'],
}

const JUDGE_SCHEMA = {
  type: 'object',
  properties: {
    scores: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          approachName: { type: 'string' },
          correctness: { type: 'number', description: '0-10' },
          cohesion: { type: 'number', description: '0-10' },
          riskControl: { type: 'number', description: '0-10' },
          testability: { type: 'number', description: '0-10' },
          effortFit: { type: 'number', description: '0-10' },
          total: { type: 'number', description: 'sum of the five, 0-50' },
          rationale: { type: 'string' },
        },
        required: ['approachName', 'correctness', 'cohesion', 'riskControl', 'testability', 'effortFit', 'total', 'rationale'],
      },
    },
    winner: { type: 'string' },
    grafts: { type: 'array', items: { type: 'string' } },
    objections: { type: 'array', items: { type: 'string' } },
  },
  required: ['scores', 'winner', 'grafts', 'objections'],
}

const AUDITS = [
  {
    key: 'geo-java',
    prompt: CONTEXT + [
      '',
      'YOUR AUDIT MANDATE: Java source sweep for hardcoded geographic constants and address literals.',
      '',
      'Scope: EVERY .java file under ' + SRC + '. Use grep/read tools. Do NOT read the .fonts directory.',
      '',
      'Find and report, with exact file + line:',
      '1. Every hardcoded latitude/longitude pair or GeoPoint construction (e.g. new GeoPoint(10.8031, 106.7147)) and the constant that holds it. Flag any that is NOT the 613 Au Co anchor (10.79480, 106.72050) or a legitimate nearby point.',
      '2. Every hardcoded street address string, in code or in a literal array (street names: "Nguyen Gia Tri", "Ung Van Khiem", "Dien Bien Phu", "Au Co", "Bui Thi Xuan", "Hoai Ngoc", "Nguyen Khoai", "Pham Ngu Lao", "Nguyen Van Nghi", "Nguyen Huu Canh", "Hoa Phuong", "Le Gia Tri", "Nguyen Trai", "Vinhomes", "Landmark", "Phu My Hung" ...). Report which area each pins the app to.',
      '3. Every hardcoded shop name, driver name, driver phone number, and vehicle plate string used for display or for the ORDER insert path (note: AppDatabaseHelper.insertNewOrder hardcodes shop_id=1 and a shipper triple).',
      '4. Every hardcoded route/fallback geometry list of GeoPoints (e.g. XanhMapManager.getSampleDeliveryRoute, getNearbyElectricVehicles) and what area it traces.',
      '5. Every hardcoded area label string (e.g. "BINH THANH", "TP. HO CHI MINH") and the branch that produces it.',
      '',
      'For each: what it should reference instead so the whole app centres on 613 Au Co. Report up to 80 findings, most important first.',
    ].join('\n'),
  },
  {
    key: 'res-xml',
    prompt: CONTEXT + [
      '',
      'YOUR AUDIT MANDATE: Android resource sweep for hardcoded Vietnamese addresses and location names in UI copy.',
      '',
      'Scope: ' + RES + ' -- all layout XML under res/layout, and res/values/*.xml (strings.xml, colors.xml, dimens.xml, typography.xml, themes.xml). Ignore res/drawable and res/mipmap except to note if a drawable name encodes a location.',
      '',
      'Find and report, with exact file + line + the android:id of the element:',
      '1. Every layout containing a hardcoded street address or location name as literal android:text (e.g. "12 Nguyen Gia Tri", "48 Ung Van Khiem", "720A Dien Bien Phu", "Vinhomes Central Park", "Phuong 25 Binh Thanh"). Give the element id so a developer can find it.',
      '2. Every layout that displays a distance, a rating, a price, a count, a review count, or a "nearby" label as a HARDCODED literal -- these will be wrong once the seeded dataset grows or changes. Include the element id and the literal.',
      '3. Every layout that displays a shop name, a driver name, a phone number, or a vehicle plate as a literal.',
      '4. Every android:text / tools:text that names a specific shop ("Giat Sach 24h", "Tiem Giat An Nhien", "Wash & Dry Landmark", ...) -- list each distinct shop name and where it is hardcoded.',
      '5. Note which layouts are SHARED between roles vs role-specific, and flag any hardcoded shop/driver that appears in a shop/staff/admin layout (those should come from the DB, since the acting user is not the customer).',
      '',
      'Distinguish: (A) copy that legitimately describes the CUSTOMER\'s own home (that should become the shared 613 Au Co constant), (B) copy describing a SHOP (must come from the DB), (C) copy describing the DRIVER (must come from the DB). Report up to 90 findings, most important first.',
    ].join('\n'),
  },
  {
    key: 'db-layer',
    prompt: CONTEXT + [
      '',
      'YOUR AUDIT MANDATE: Deep read of the database layer.',
      '',
      'Scope: read IN FULL every file in ' + SRC + '/core/database/ (AppDatabaseHelper.java, AuCoDataset.java, Shop.java, Order.java, User.java, NotificationItem.java, SupportTicket.java).',
      '',
      'Report:',
      '1. The EXACT schema of every table: every column, type, nullability, primary keys, AUTOINCREMENT, and whether any index/foreign key exists. Write it out as CREATE TABLE statements.',
      '2. The full seeding entry points: onCreate, onUpgrade, DATABASE_VERSION history (1->2->3->4), and exactly what each version bump does.',
      '3. How idempotency is achieved per table (which natural key is checked: email? name? order_code? ticket_code? notification title?) and where it is NOT idempotent.',
      '4. Every public query method on AppDatabaseHelper: signature, exact SQL, WHERE clause, ORDER BY. Group them.',
      '5. Every hardcoded row count, id, status string, or magic number in the seeders (EXTRA_ORDER_COUNT, EXTRA_NOTIFICATION_COUNT, the customerId candidate array {1,7,8,9,10,11,12,13}, the hardcoded user_id values inside EXTRA_TICKETS, the "i % 5 == 0 ? 4" admin-notification rule, etc.). For each, compute what the ACTUAL seeded id is -- you must trace the exact insert order across seedInitialData -> seedOperationalData -> AuCoDataset.seedUsers to know the real primary keys. Then state whether the hardcoded id points at the row it claims to.',
      '6. Every latent correctness bug you can PROVE by reading: duplicate natural keys (e.g. two shops that will both exist because their names differ only slightly -- "Eco Laundry Ung Van Khiem" vs "Eco Laundry Nguyen Khoai", "Wash & Dry Landmark" vs "Wash & Dry Au Co Premium"), shops skipped because a name already exists, ticket user_id/name mismatches, notification user_id=4 pointing at ADMIN, distance_km values that contradict the lat/lon actually stored, orders referencing a shop_id that does not exist.',
      '7. The exact natural-key uniqueness hazards in the EXISTING seed data (list every duplicated shop name that would appear twice).',
      '',
      'Be exhaustive and precise. This is the foundation everything else depends on.',
    ].join('\n'),
  },
  {
    key: 'map-layer',
    prompt: CONTEXT + [
      '',
      'YOUR AUDIT MANDATE: Map, marker and routing layer.',
      '',
      'Scope: read IN FULL ' + SRC + '/core/map/XanhMapManager.java and ' + SRC + '/core/map/OsrmRoutingService.java. Then grep the whole ' + SRC + ' tree for MapView, GeoPoint, Marker, Polyline, osmdroid and read every file that matches.',
      '',
      'Report:',
      '1. Every map constant in XanhMapManager: name, value, and the exact lat/lon it encodes. State which area each encodes.',
      '2. setupMapView: the default tile source, zoom, and any hardcoded behaviour.',
      '3. Marker/icon factories: createPinIcon, createXanhVehicleIcon -- their parameters and every call site with the literal colours/sizes used.',
      '4. drawRoute / getOsrmRoute / getSampleDeliveryRoute / getNearbyElectricVehicles / animateMarker: exact behaviour, and the hardcoded geometry.',
      '5. EVERY marker placement in EVERY map screen: which Activity, which marker, which position (hardcoded vs DB-derived vs GPS-derived), and its title/snippet text. Build a table. In particular compare feature/customer/Kh01Activity (shop markers from DB), feature/customer/XanhMapActivity (pickup + 5 patrol vehicles), feature/customer/Kh22Activity (shop + customer + shipper markers with hardcoded coordinates).',
      '6. The CONSISTENCY GAP: the DB shops are around lat 10.7948 / lon 106.7205 but XanhMapManager.DEFAULT_CUSTOMER_LOCATION is 10.8031 / 106.7147 and DEFAULT_SHOP_LOCATION is 10.7995 / 106.7118. Compute the approximate great-circle distance in metres between each DB shop coordinate and the DEFAULT_CUSTOMER_LOCATION, and report how far the map\'s "you are here" pin sits from the seeded shops. Do this arithmetic explicitly.',
      '7. Any zoom-level, tile-source, or osmdroid configuration issues (e.g. CARTO_VOYAGER is defined but setupMapView uses OSM_FR; the tile-source list in the map-layer dialog vs the one actually applied).',
      '8. How Kh22Activity\'s OSRM route and its fallback geometry relate to the DB shop it claims to show.',
      '',
      'Report up to 70 findings.',
    ].join('\n'),
  },
  {
    key: 'consumers',
    prompt: CONTEXT + [
      '',
      'YOUR AUDIT MANDATE: Consumers of the seeded data -- what breaks when the dataset gets BIGGER.',
      '',
      'Scope: grep ' + SRC + ' for AppDatabaseHelper, ShopFilterPrefs, SessionManager, getAllShops, getOrdersBy, getNotifications, getSupportTickets, getUserBy, getShopById. Read every matching Activity in full (especially feature/home/HomeActivity, feature/customer/Kh01, Kh02, Kh04, Kh11, Kh12, Kh13, Kh31, Kh33, Kh36, Kh38, feature/admin/Ad01, Ad05, Ad07, feature/shipper/Sp*, feature/shop/Shop*, feature/staff/Nv*).',
      '',
      'Report, per consumer:',
      '1. Which table/columns it reads, which statuses it filters on, what ordering it relies on.',
      '2. Every ASSUMPTION THAT BREAKS UNDER MORE DATA: hardcoded index into a list (get(0), get(1)) and whether the ordering guarantees it; assumptions about how many rows exist (exactly 2 shop cards on HomeActivity, exactly N orders); hardcoded user ids (1 = the demo customer, 4 = admin, etc.) and whether they still point at the right role; assuming the first row of a table is the demo row; notifications filtered by user_id but seeded to ADMIN; support tickets whose user_id does not match the named sender; pagination / "load more" absent.',
      '3. Every place that DISPLAYS a hardcoded shop/driver/order instead of the DB row, i.e. the flow is only half-wired.',
      '4. The customer flow as actually implemented today, end to end: Home -> KH01 -> KH02 -> KH38 -> KH31 -> KH33 -> KH36 -> (KH37?) -> KH22. For EACH arrow state whether it is wired to real DB data or to hardcoded literals. Name the exact file + method. This is the "complete a feature flow" part of the goal -- be precise about which arrows are broken.',
      '5. Which roles read the orders/shops tables and would be affected by a larger dataset (admin dashboards, shop order management, staff work queue, shipper nearby trips).',
      '',
      'Report up to 90 findings, most important first.',
    ].join('\n'),
  },
  {
    key: 'tests-build',
    prompt: CONTEXT + [
      '',
      'YOUR AUDIT MANDATE: Test and build infrastructure.',
      '',
      'Scope: read ' + TEST + '/** , ' + ROOT + '/app/src/androidTest/**, ' + ROOT + '/app/build.gradle.kts, ' + ROOT + '/gradle/libs.versions.toml, ' + ROOT + '/settings.gradle.kts, ' + ROOT + '/build.gradle.kts, ' + ROOT + '/gradle.properties, ' + ROOT + '/local.properties (redact any secrets, just note its presence and what keys it has).',
      '',
      'Report:',
      '1. The exact build/test commands that work in this project, and where the JDK/SDK come from (note: the java command is NOT on PATH in this shell -- find how the Gradle wrapper is expected to get a JDK; check gradle/gradle-daemon-jvm.properties, gradle/wrapper/gradle-wrapper.properties and any org.gradle.java.home in gradle.properties).',
      '2. Every existing test: file, test class, what it asserts, and what it implicitly freezes (e.g. ShopFilterPrefsTest asserts an exact ORDER of shops by name/rating -- that is a coupling to seed data).',
      '3. Which tests would BREAK if the seed dataset grows or if distance_km starts being computed from lat/lon. Quote the exact assertion.',
      '4. What test infrastructure is MISSING to cover the goals: (a) a deterministic seed-data generator needs a unit test that asserts row counts, uniqueness, and referential integrity; (b) haversine/spatial distance needs a unit test; (c) idempotency needs a test that seeds twice and asserts no duplicates; (d) migration needs a test from version N to N+1.',
      '5. Whether Robolectric is available (it is not in deps -- confirm by reading the toml) and therefore whether DB tests can run on the JVM at all, or whether they need androidTest (instrumented) or a pure-Java seam (e.g. the geometry math extracted into a plain class).',
      '6. The exact AGP/Gradle/compileSdk combination and any known constraint for adding a new test dependency (e.g. testImplementation for Robolectric) -- including whether the project is an alpha AGP that might need a specific Robolectric version.',
      '',
      'Report concisely but completely. This determines whether the plan can be verified locally.',
    ].join('\n'),
  },
]

phase('Audit')
log('Sweeping the codebase for hardcoded geo/mock data (6 modalities)...')

const auditResults = await parallel(AUDITS.map(function (a) {
  return function () {
    return agent(a.prompt, {
      label: 'audit:' + a.key,
      phase: 'Audit',
      schema: AUDIT_SCHEMA,
    })
  }
}))

const digestParts = []
let totalFindings = 0
for (let i = 0; i < auditResults.length; i++) {
  const r = auditResults[i]
  const key = AUDITS[i].key
  if (!r || !r.findings) {
    digestParts.push('### ' + key + '\n(no usable result)')
    continue
  }
  totalFindings += r.findings.length
  const lines = r.findings.slice(0, 60).map(function (f) {
    const loc = typeof f.line === 'number' ? ':' + f.line : ''
    return '- [' + f.kind + '] ' + f.file + loc + ' :: CURRENT: ' + f.current + ' :: PROBLEM: ' + f.problem + ' :: FIX: ' + f.suggestedFix
  })
  digestParts.push('### ' + key + ' (' + r.findings.length + ' findings)\n' + lines.join('\n') + '\nNOTES: ' + (r.notes || ''))
}
const DIGEST = digestParts.join('\n\n')
log('Audit complete: ' + totalFindings + ' findings across ' + AUDITS.length + ' sweeps.')

const DESIGNERS = [
  {
    key: 'minimal-diff',
    angle: 'ANGLE: MINIMAL-DIFF / EVOLUTIONARY. Extend the EXISTING AuCoDataset pattern rather than replacing it. Keep the current schema and DATABASE_VERSION bump path. Prefer one new cohesive class (or extend AuCoDataset) plus a shared geo-constants class, and change as few call sites as possible. Show how the big dataset is generated deterministically without hand-listing hundreds of literals (e.g. a seeded PRNG + composed Vietnamese name/address generators) while staying idempotent via stable natural keys. Explicitly state which call sites you would NOT touch and why that is safe.',
  },
  {
    key: 'geo-native',
    angle: 'ANGLE: GEO-NATIVE / SPATIAL-CORRECT. Treat geography as first-class: the DB is the single source of truth for every coordinate; distance_km becomes a COMPUTED column (haversine in SQL, e.g. using a bounding-box prefilter on lat/lon then exact haversine) rather than a hand-written constant; a single shared GeoCenter class owns the 613 Au Co anchor and every default camera/label; address strings are composed FROM a coordinate or come from DB rows; map markers are always DB-derived. Consider adding a small table for map points of interest (shop / vehicle / pickup / dropoff) so the map has many markers. Show the exact SQL for the nearest-N query and how it interacts with the existing ORDER BY distance_km and the ShopFilterPrefs sort modes.',
  },
  {
    key: 'data-volume',
    angle: 'ANGLE: DATA-VOLUME / REALISM ENGINE. The heart of the task is a large, believable mock dataset: hundreds of shops, a thousand orders, hundreds of notifications, realistic Vietnamese shop names, street addresses that are REAL streets of Phuong 13 / Binh Thanh, plausible phone numbers, ratings that follow a distribution, review counts, prices, opening hours, statuses (some CLOSED so the filter has meaning), and order timestamps spread over weeks with a coherent status lifecycle. Design a deterministic generator (fixed seed PRNG, no Math.random, so it is reproducible and unit-testable) plus a catalogue of real street names / ward names / shop-name templates around 613 Au Co. Specify the volumes, the per-entity field generators, the natural keys, and how counts scale. Also design the "points around 613 Au Co" output: vehicle/shipper positions, pickup points, and shop pins all generated within a radius of the anchor, on a plausible street grid.',
  },
]

phase('Design')
log('Generating 3 independent design proposals...')

const designPrompts = DESIGNERS.map(function (d) {
  return [
    CONTEXT,
    '',
    '=== AUDIT DIGEST (produced by 6 independent sweeps -- treat as verified evidence, but re-check anything you rely on) ===',
    DIGEST,
    '=== END AUDIT DIGEST ===',
    '',
    'YOUR TASK: produce ONE complete, concrete, buildable design proposal for the whole change.',
    '',
    d.angle,
    '',
    'Requirements your proposal MUST satisfy and address explicitly:',
    'A. A much larger seeded dataset in SQLite, deterministic and idempotent, that survives a DATABASE_VERSION bump without destroying user data.',
    'B. Every coordinate, address and distance in the app consistent with and centred on 613 Au Co (10.79480, 106.72050), and the OLD Nguyen Gia Tri area eliminated from code and resources.',
    'C. Real spatial querying (distance from lat/lon) replacing hand-written distance_km, while keeping the existing ShopFilterPrefs sort modes (TOP_RATED / NEAREST / LOWEST_PRICE) and the existing filter UI working.',
    'D. A complete, coherent customer flow end to end -- shop discovery (map + list) -> filter -> shop detail -> select services -> cart -> checkout -> order created -> live tracking -- with every screen reading real DB rows, no hardcoded shop/driver/price/count literals left in the customer path.',
    'E. A concrete verification story: which unit tests to add, what they assert, and how they run on this project (no Robolectric in deps -- confirm from the audit).',
    'F. An ordered, incremental implementation plan: what to change file by file, in what sequence, so the app compiles and runs after every step.',
    '',
    'Output the full proposal. Be specific: name real files, real method signatures, real SQL. Where you deviate from the audit evidence, say why.',
  ].join('\n')
})

const designResults = await parallel(designPrompts.map(function (p, i) {
  return function () {
    return agent(p, {
      label: 'design:' + DESIGNERS[i].key,
      phase: 'Design',
      schema: DESIGN_SCHEMA,
    })
  }
}))

const validDesigns = designResults.filter(Boolean)
log(validDesigns.length + '/3 design proposals returned.')

const designsJSON = JSON.stringify(validDesigns, null, 1)

phase('Judge')
log('Judging proposals through 3 independent lenses...')

const JUDGES = [
  { key: 'integrity', lens: 'DATA INTEGRITY & CORRECTNESS. Does the proposal keep referential integrity, avoid duplicate natural keys, keep the migration non-destructive, produce reproducible deterministic output, and actually eliminate the old area? Are the SQL and the ID resolution correct?' },
  { key: 'cohesion', lens: 'COHESION & BLAST RADIUS. Does the proposal fit the existing architecture (Java + XML Views, core/database, core/map, ShopFilterPrefs, Flow) rather than inventing a parallel system? How many call sites must change, and are those changes mechanical and safe? Does it respect the existing Flow screen-key router and the existing layouts?' },
  { key: 'testability', lens: 'TESTABILITY & VERIFIABILITY. Can this be verified locally with the current toolchain (JUnit4 only, no Robolectric confirmed)? Is the generator deterministic and unit-testable? Are the geometry maths extracted into a plain-Java seam? Is the plan incremental so the app compiles at every step? Is the effort proportionate to the goal?' },
]

const judgePrompt = function (j) {
  return [
    CONTEXT,
    '',
    'You are judging design proposals for the change described above.',
    '',
    '=== AUDIT DIGEST ===',
    DIGEST,
    '=== END AUDIT DIGEST ===',
    '',
    '=== THE PROPOSALS (JSON) ===',
    designsJSON,
    '=== END PROPOSALS ===',
    '',
    'YOUR LENS: ' + j.lens,
    '',
    'Score EVERY proposal 0-10 on: correctness, cohesion, riskControl, testability, effortFit (total = sum, 0-50). Be discriminating -- do not give everyone an 8. Then pick a winner and list specific IDEAS to GRAFT from the losing proposals (name the source proposal for each graft), plus specific OBJECTIONS/PITFALLS any implementation must avoid. If a proposal is fundamentally broken, say so in the rationale and score it low.',
  ].join('\n')
}

const judgments = await parallel(JUDGES.map(function (j) {
  return function () {
    return agent(judgePrompt(j), {
      label: 'judge:' + j.key,
      phase: 'Judge',
      schema: JUDGE_SCHEMA,
    })
  }
}))

const validJudgments = judgments.filter(Boolean)
log(validJudgments.length + '/3 judgments returned.')

phase('Synthesize')

const finalSpec = await agent([
  CONTEXT,
  '',
  'You are the lead architect. Merge the audit evidence and the judged proposals into ONE final, concrete, implementation-ready specification.',
  '',
  '=== AUDIT DIGEST ===',
  DIGEST,
  '=== END AUDIT DIGEST ===',
  '',
  '=== PROPOSALS (JSON) ===',
  designsJSON,
  '=== END PROPOSALS ===',
  '',
  '=== JUDGMENTS (JSON) ===',
  JSON.stringify(validJudgments, null, 1),
  '=== END JUDGMENTS ===',
  '',
  'Produce a final specification in Markdown with these sections, in this order:',
  '',
  '1. PROBLEM STATEMENT -- the concrete inconsistencies found, each with file:line evidence. Lead with the coordinate/address contradiction between the DB seed and XanhMapManager, and the ticket user_id mismatches.',
  '2. DECISIONS -- one line per decision, each marked ADOPTED / REJECTED / AMENDED, with a one-sentence reason. Reference which proposal it came from.',
  '3. CANONICAL GEO MODEL -- the single source of truth: the 613 Au Co anchor constants, how a coordinate becomes an address label, how distance is computed (exact formula + SQL snippet), and how the old Nguyen Gia Tri area is eliminated.',
  '4. SCHEMA CHANGES -- exact ALTER/CREATE statements, the new DATABASE_VERSION, and the migration order. Include how distance_km stops being a hand-written constant.',
  '5. DATA MODEL & VOLUMES -- exact target counts per table and per entity kind, the deterministic PRNG approach, the Vietnamese name/street/phone generators, the natural keys for idempotency, and the point cloud around the anchor.',
  '6. FILE-BY-FILE CHANGE LIST -- a table: file path, NEW or MODIFIED, what exactly changes, and why. Order them into numbered implementation steps so the app compiles and runs after each step. Be exhaustive -- list every file that must change, including resources (layouts with hardcoded addresses/counts) and every Activity in the customer path.',
  '7. DATA-INTEGRITY RULES -- the invariants the seed must satisfy (unique natural keys, referential integrity, no orphan shop_id, ticket user_id matching sender_name/role, notification user_id matching role) and how they are enforced in code and asserted in tests.',
  '8. VERIFICATION PLAN -- the exact unit tests to write (file, class, method, assertion), what runs on the JVM without a device, and the manual/UI checks to perform on an emulator. State clearly what CANNOT be verified without a device.',
  '9. RISKS & OPEN QUESTIONS -- ranked, with mitigations.',
  '',
  'Be decisive. Where the audit digest and the proposals disagree, trust the audit digest (it is verified evidence) and say so. Output the spec only.',
].join('\n'), { label: 'final-spec', phase: 'Synthesize' })

return {
  spec: finalSpec,
  findingsCount: totalFindings,
  digest: DIGEST,
  designs: validDesigns,
  judgments: validJudgments,
}
