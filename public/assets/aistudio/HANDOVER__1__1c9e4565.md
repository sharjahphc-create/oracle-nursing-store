# HANDOVER.md
# Nursing Store – Oracle Fusion Cloud SCM Integration

**Project:** Nursing Store
**Integration target:** Oracle Fusion Cloud Supply Chain Management (SCM)
**Platforms:** Android and Web
**Synchronization goal:** Bidirectional (see Section 5 for field-level ownership)
**Current phase:** Phase 1 – Discovery and read-only connectivity verification
**Document version:** 2
**Last updated:** 15 December 2026

Companion file: [`TEST_LOG.md`](./TEST_LOG.md) holds raw test evidence (requests, responses, dates). This file holds decisions, status, and instructions.

---

## 0. TL;DR (read this first)

- **Phase:** 1 – read-only discovery. No stock-changing Oracle calls, ever, until Phase 1 is complete and Oracle IT has approved in writing.
- **Known-good test item:** `SSU30001`, organization `CSGC` (item master lookup succeeded via browser session).
- **Not yet proven:** backend OAuth, on-hand quantities, integration identity, privileges, any write API.
- **Top blockers:** Oracle IT must confirm OAuth method, provision an integration identity, and say whether a non-production environment exists.
- **Hard rules:** clients never call Oracle directly; no secrets in code, docs, Firestore, or logs; never mark a transaction `SYNCED` on HTTP success alone; never invent endpoints, payloads, or test results.

## Changelog

| Version | Date | Change |
|---|---|---|
| 2 | 15 Dec 2026 | Added TL;DR, roles, ownership matrix, mapping, kill switch, NFRs, test strategy, open questions. Moved test evidence to `TEST_LOG.md`. Fixed exit-criteria inconsistency. |
| 1 | 15 Dec 2026 | Initial handover. |

---

## 1. Project objective

Integrate the existing Nursing Store inventory application with Oracle Fusion Cloud SCM while preserving the current application architecture and workflows.

The integration should eventually support controlled synchronization of item master data, inventory quantities, procurement information, receiving, and approved inventory transactions.

The initial implementation must remain **read-only**. Do not enable production stock-changing operations until authentication, permissions, API behavior, and transaction workflows have been verified and formally approved (see Section 3 for who approves).

## 2. Confirmed environment and decisions

| Item | Current information |
|---|---|
| Oracle platform | Oracle Fusion Cloud SCM |
| Tenant base URL | `https://fa-exjh-saasfaprod1.fa.ocs.oraclecloud.com` |
| REST API version used in tests | `11.13.18.05` (pin in config; see Section 16) |
| Example organization code | `CSGC` |
| User access | Normal Oracle user |
| Inventory Management access | Available |
| Procurement access | Available |
| Oracle administrator access | Not available |
| Environment tested | **Production** |
| Non-production environment | Not confirmed |
| Target clients | Android and Web |
| Sync direction | Bidirectional |

**Production testing rules (until a non-production environment exists):**

- GET requests only. No POST, PATCH, or DELETE.
- Keep request volume low and manual; no loops, scripts, or bulk pulls without Oracle IT agreement.
- Do not create test records of any kind.
- Record every production test in `TEST_LOG.md`.

Do not put Oracle passwords, MFA codes, OAuth client secrets, access tokens, or other credentials in this document, source code, GitHub, Firestore, or application logs.

## 3. Roles and approvals

Fill in names and contact routes. Anything marked TBD is a blocker for the phase that depends on it.

| Role | Name / team | Responsible for |
|---|---|---|
| Business owner (Nursing Store) | TBD | Scope, ownership matrix sign-off, go-live approval |
| Oracle IT / administrator | TBD | API access, OAuth, integration identity, privileges, non-prod environment |
| Oracle inventory/finance contact | TBD | Transaction types, charge accounts, inventory periods |
| Technical lead | TBD | Architecture, code review |
| Security reviewer | TBD | Secrets, access, data classification |

**Approval gates (written approval required):**

1. End of Phase 1 → Phase 2 (read-only sync).
2. Phase 2 → Phase 3 (any write to Oracle). Requires Oracle IT, business owner, and security reviewer.
3. Phase 6 → production go-live.

## 4. Integration architecture recommendation

Android and Web clients must not call Oracle Fusion REST APIs directly.

```text
Android app ─┐
             ├── Existing Nursing Store backend
Web app ─────┘             |
                           v
                  Oracle integration service
                  (feature flag / kill switch)
                           |
             +-------------+-------------+
             |             |             |
        Auth check     Queue/retry    Audit log
             |             |             |
             +-------------+-------------+
                           |
                           v
                  Oracle Fusion REST API
                           |
                           v
                    Oracle Fusion SCM
```

Recommended components, subject to repository and infrastructure review:

- Preserve the existing Nursing Store backend and Firebase Authentication.
- Verify Firebase identity and application authorization on the server.
- Use a dedicated integration service (Google Cloud Run is one possible option).
- Store Oracle credentials in a managed secret store such as Google Secret Manager.
- Use durable queueing, retry/backoff, idempotency, and centralized logs.
- Keep local pending transactions distinct from Oracle-confirmed transactions.
- **Kill switch:** every Oracle call goes through a single feature flag/config switch (separate flags for read sync and write submission) so all Oracle traffic can be stopped immediately without a redeploy. Required before any write phase; recommended from Phase 1.

Do not assume a new service or database is required until the existing repository and deployment architecture have been inspected.

## 5. System responsibilities and field ownership

### Nursing Store

Expected responsibilities:

- User-facing inventory workflows.
- Local operational records and history.
- Offline-capable workflows where already supported.
- Pending transactions and synchronization status.
- Application roles and permissions.
- Audit trail for local stock operations.

### Oracle Fusion SCM

Expected authoritative source, subject to business agreement:

- Enterprise item master.
- Inventory organizations and subinventories.
- Oracle-confirmed on-hand quantities.
- Lot and expiration information, where available.
- Supplier and procurement information.
- Purchase orders and receiving records.
- Posted Oracle inventory transactions.

A local transaction must not be described as Oracle-confirmed until Oracle processing and the resulting transaction status have been verified.

### Proposed field ownership matrix (needs business owner sign-off)

| Data | Proposed owner | On conflict | Direction |
|---|---|---|---|
| Item code, description, UOM, status | Oracle | Oracle wins; flag local change for review | Oracle → Nursing Store |
| Organizations, subinventories | Oracle | Oracle wins | Oracle → Nursing Store |
| Confirmed on-hand quantity | Oracle | Oracle wins; show as "Oracle-confirmed" | Oracle → Nursing Store |
| Pending local movements | Nursing Store | Kept until Oracle confirms or rejects | Nursing Store → Oracle (Phase 3) |
| Displayed available quantity | Derived | Oracle on-hand ± pending local, labelled as such | Calculated |
| Lot / expiry | Oracle (where available) | TBD with business owner | TBD |
| Local notes, par levels, ward-level data | Nursing Store | Not overwritten | Local only |
| Purchase orders, receipts | Oracle | Oracle wins | Oracle → Nursing Store; receiving writes Phase 4 |

Users must always be able to see whether a quantity or transaction is local-pending or Oracle-confirmed.

## 6. Oracle REST API investigation (summary)

Full requests, responses, and dates are in [`TEST_LOG.md`](./TEST_LOG.md).

**API base path:**

```text
https://fa-exjh-saasfaprod1.fa.ocs.oraclecloud.com/fscmRestApi/resources/11.13.18.05/
```

**Item master resource tested:** `itemsV2`

**Result:** query `itemsV2?q=ItemNumber=SSU30001;OrganizationCode=CSGC` returned one record (item number, description, organization code `CSGC`). This is the current known-good test item.

**Obsolete codes:** `SAB001100` and `SDRD0103` are old codes no longer available in the store. Do not use them as representative tests. `SDRD0103` appeared in Procurement → Requisitions, which does not establish an active item or on-hand quantity.

**Unexplained error:** a finder-based request returned `EGP-2776154` (validation error). Do not treat it as proof of an authentication or permission failure. The exact message text has not been recorded; capture it when reproduced.

**What the `SSU30001` result does NOT prove:**

- Backend OAuth authentication works.
- The integration identity will see the same data as the tested user (data-access roles may differ).
- All required Oracle privileges are available.
- On-hand quantity exists for the item.
- Subinventory, lot, or expiration data can be retrieved.
- Inventory-changing APIs are usable.

**Query tips to verify against the tenant (not yet tested):** `fields` to limit/select returned attributes, `limit` and `offset` for paging, `onlyData=true` to trim response metadata. Default `itemsV2` responses may not include every attribute needed.

## 7. Current verified status

| Capability | Status | Date verified | Evidence / remaining work |
|---|---|---|---|
| Reach Oracle REST endpoint from browser session | Verified for tested request | Not recorded – add | `TEST_LOG.md` entry T-001 |
| Query item master via `itemsV2` | Verified for `SSU30001` | Not recorded – add | One matching item returned |
| Retrieve item description and organization code | Verified for `SSU30001` | Not recorded – add | Fields present in response |
| Item quantity lookup | Not verified | – | Search `SSU30001` in All Item Quantities |
| Same lookup using the integration identity | Not verified | – | Requires identity from Oracle IT |
| Backend OAuth integration | Not verified | – | Requires approved OAuth configuration and backend test |
| Dedicated integration identity | Not confirmed | – | Oracle IT action required |
| Read-only inventory API access | Not verified | – | Test after authentication and privilege confirmation |
| Outbound inventory transactions | Not started; prohibited in current phase | – | Requires approved design and testing |
| Non-production Oracle environment | Not confirmed | – | Ask Oracle IT |

## 8. Next diagnostic steps

Use `SSU30001` as the known-good item.

1. In Oracle Fusion, open Inventory Management → Manage Item Quantities / All Item Quantities.
2. Search for item `SSU30001`.
3. Set organization to `CSGC`.
4. Select On Hand and search.
5. Record whether a quantity record is returned and capture subinventory, locator, lot, and quantity fields if displayed (log in `TEST_LOG.md`).
6. Compare the Oracle item and quantity information with the corresponding Nursing Store record.
7. Test two or three additional **current** item codes supplied by the user.
8. Once an integration identity exists, repeat the `SSU30001` item lookup with that identity and compare results with the browser-session result.

Do not infer that an item is absent from the item master merely because it has no on-hand quantity record.

## 9. Oracle administrator / IT requirements

The user has normal Oracle access but no administrator privileges. The following require confirmation or action by the authorized Oracle team:

- Confirm REST API access and supported API version.
- Provision or approve a dedicated integration identity.
- Confirm the supported OAuth flow and application registration.
- Grant least-privilege read access to item, organization, subinventory, on-hand, lot, procurement, and receiving resources.
- Confirm whether a non-production environment is available.
- Provide approved OAuth configuration and scope details through a secure channel.
- Confirm tenant-specific API restrictions.
- **Confirm rate limits / throttling,** token lifetime, and expected behavior on 429/5xx responses.
- **Confirm whether bulk options are available** (BI Publisher/OTBI reports, FBDI/ESS) for large on-hand pulls.
- **Confirm Oracle release/upgrade schedule** and how API version changes are communicated.

Possible OAuth approaches depend on tenant configuration. Do not assume Client Credentials is supported for standard Fusion Applications REST APIs. The Oracle team must confirm the supported method.

## 10. Candidate Oracle resources and integration paths

Candidate resources to verify against the tenant's actual API documentation, version, and privileges. Do not assume endpoint names or payloads are approved without testing.

| Function | Candidate resource |
|---|---|
| Item master | `itemsV2` |
| On-hand quantity details | `onhandQuantityDetails` |
| Inventory transaction staging | `inventoryStagedTransactions` |
| Purchase orders for receiving | `purchaseOrdersForReceiving` |
| Receiving | `receivingReceiptRequests` and related receiving resources |

A successful HTTP submission to a staging resource does not necessarily mean Oracle has processed and posted the transaction. Confirm final processing status and transaction identifiers.

**Alternative paths to evaluate with Oracle IT (decide before Phase 2 design):**

- **Bulk reads:** REST pagination may be heavy for full on-hand sync. Compare with scheduled BI Publisher/OTBI reports or ESS-based exports.
- **Writes:** consider an "approval-assisted" mode (system prepares transactions or files for the Oracle team to review and post) before direct automated posting.

## 11. Data mapping and item matching

Create and maintain a mapping specification before Phase 2.

**Field mapping (to complete):**

| Nursing Store field | Oracle field | Notes |
|---|---|---|
| Item code | `ItemNumber` | Confirm exact match rules |
| Description | `ItemDescription` | |
| Unit of measure | TBD | UOM conversion rules required |
| Store / location | Subinventory / locator | Map each store location to an Oracle subinventory |
| Batch / lot | Lot number | Confirm lot control per item |
| Expiry | Lot expiration | Confirm availability |

**Item matching (initial load):** do not assume local and Oracle codes match. Maintain an alias table:

| Local code | Oracle item number | Status | Notes |
|---|---|---|---|
| (example) | | Active / Inactive / Obsolete / Unmatched | |

- Unmatched items are listed for manual review, never auto-created or auto-deleted.
- Confirm how Oracle represents inactive, discontinued, or end-dated items before implementing active/inactive behavior.

## 12. Phase 3 transaction prerequisites (confirm with Oracle IT before design)

Oracle inventory transactions typically depend on more than item and quantity. Confirm each of the following:

- Which transaction types are permitted for the integration identity (receipt, issue, adjustment, disposal).
- Required account / charge account for issues and adjustments.
- Open inventory period requirements.
- Item attributes: transaction-enabled, lot-controlled, serial-controlled.
- Lot and expiry data required at transaction time.
- Required subinventory/locator and UOM.
- How Oracle reports success, failure, and partial processing.

Do not design stock IN/OUT/disposal payloads until these are answered.

## 13. Synchronization controls

Explicit states:

| Status | Meaning |
|---|---|
| `LOCAL_PENDING` | Created locally; not submitted |
| `QUEUED` | Waiting for integration processing |
| `SUBMITTED` | Sent to Oracle |
| `PROCESSING` | Oracle processing is ongoing |
| `SYNCED` | Oracle confirmation received and verified |
| `RETRYING` | Temporary failure; retry scheduled |
| `FAILED` | Processing failed |
| `MANUAL_REVIEW` | Authorized intervention required |

Required reliability controls:

1. Idempotency keys to prevent duplicate transactions.
2. Immutable audit records for stock IN, OUT, disposal, and batch changes.
3. Durable queueing and safe retry with backoff.
4. Dead-letter handling for repeated failures.
5. Oracle transaction references stored against local transactions.
6. Server-side authentication and authorization.
7. Input validation and least-privilege access.
8. Monitoring and actionable error reporting.
9. Reconciliation between local records and Oracle-confirmed quantities.
10. Explicit handling of partial success and uncertain transaction outcomes.
11. Kill switch (Section 4) tested before any write phase.
12. Rate-limit-aware client with backoff on 429/5xx.

Do not mark a transaction `SYNCED` merely because an HTTP request returned success.

**Reconciliation tolerance (define with business owner):**

- Acceptable temporary difference caused by in-flight transactions: TBD (amount and time window).
- Who is alerted when a discrepancy persists beyond that window: TBD.
- What happens next (auto-retry, manual review, correction transaction): TBD.

## 14. Historical and discontinued item handling

Nursing Store must preserve historical transactions and references to old item codes (for example `SAB001100`, `SDRD0103`) for audit and reporting. Do not silently delete or rewrite historical records during synchronization.

For new operations, item selection should follow agreed active/inactive status rules.

## 15. Non-functional requirements and success metrics

**Requirements to define with the business owner:**

| Item | Target |
|---|---|
| Sync frequency (items, on-hand, POs) | TBD |
| Acceptable data staleness | TBD |
| Offline tolerance / reconnection behavior | TBD |
| Expected data volume (items, locations, transactions/day) | TBD |
| Availability expectation for the integration service | TBD |

**Success metrics (proposed):**

- Sync lag (time from Oracle change to Nursing Store visibility).
- Failed-transaction rate and time to resolution.
- Percentage of items reconciled within tolerance.
- Zero duplicate Oracle transactions.
- Zero unaudited stock movements.

## 16. Development and testing strategy

- **Mock Oracle:** save real read-only responses (with sensitive data removed) and build a mock Oracle service and contract tests from them, so development and CI do not need live Oracle access.
- **Keep the Oracle adapter modular** and independently testable.
- **API version drift:** Oracle Fusion updates regularly. Pin the API version in config, log it with each call, and run a smoke test after each Oracle release.
- **Distinguish test types:** browser-session tests, integration-identity tests, and mock tests must be labelled separately in `TEST_LOG.md`.

## 17. Security and data classification

- Confirm whether any patient or staff personal data passes through the integration. If so, define separate handling for storage and logs. If not, record that confirmation here.
- Logs must never contain credentials, tokens, or full request headers.
- Integration identity gets least-privilege, read-only access in Phases 1–2.
- Security reviewer (Section 3) signs off before Phase 3.

## 18. User fallback and rollback

Before go-live, document a short manual procedure for store staff if the integration misbehaves or is switched off:

- How to continue recording stock movements locally.
- How to tell which transactions did not reach Oracle.
- Who to contact.
- How the backlog is reviewed and replayed after the issue is fixed (never replayed blindly).

## 19. Implementation phases

### Phase 1 – Foundation and connectivity

- Inspect the current repository and deployment architecture.
- Confirm authentication and authorization design.
- Obtain Oracle-approved OAuth configuration.
- Establish the integration service securely, with kill switch.
- Verify read-only backend connectivity.
- Add health checks and structured logging.

**Current position:** a browser-session item lookup succeeded. Backend OAuth and service-to-service connectivity remain unverified.

### Phase 2 – Read-only synchronization

- Item master, with alias/matching table.
- Organizations and subinventories.
- On-hand quantities.
- Lot and expiration information.
- Purchase orders and relevant procurement information.

Include pagination, incremental synchronization where supported, duplicate prevention, conflict handling per Section 5, timestamps, error handling, and reconciliation.

### Phase 3 – Inventory transactions

Only after formal approval (Section 3) and suitable testing, and after Section 12 prerequisites are answered:

- Stock IN, Stock OUT, adjustments, disposal, batch-related operations.

Implement idempotency, audit history, Oracle transaction references, processing-status verification, retries, and failure recovery.

### Phase 4 – Receiving and procurement

- Purchase order lookup, receiving workflows, receipt confirmation, lot and expiration data, receiving status synchronization.

### Phase 5 – Reconciliation and monitoring

- Local-versus-Oracle quantity comparison against the agreed tolerance.
- Failed transaction monitoring, retry and dead-letter handling.
- Manual review workflow, integration dashboard, scheduled reconciliation.

### Phase 6 – Production readiness

- Security and permission review.
- Integration and regression testing.
- Offline and reconnection tests.
- Duplicate and concurrency tests.
- Audit verification.
- Backup and recovery testing.
- Kill switch and user fallback drill.
- Production deployment approval.

## 20. Instructions for the next developer or AI agent

Before modifying the Nursing Store project:

1. Inspect the actual repository and current branch.
2. Read applicable project instructions and handover documents, including `AGENTS.md`, `CLAUDE.md`, and existing `HANDOVER.md` files if present.
3. Inspect existing authentication, database, audit, synchronization, and deployment implementations.
4. Preserve existing functionality and architecture unless a change is justified by repository evidence.
5. Do not rebuild the application.
6. Do not expose Oracle credentials to Android or Web clients.
7. Do not make production stock-changing API calls during the read-only phase.
8. Do not invent Oracle endpoints, payloads, privileges, or successful test results.
9. Include migration, rollback, and regression plans for any data-model changes.
10. Keep the Oracle adapter modular and independently testable.
11. Clearly distinguish browser-session tests from backend OAuth tests.
12. Update `TEST_LOG.md` with actual test evidence and update Section 7 and the changelog here.

## 21. Phase 1 exit criteria

Phase 1 is not complete until all applicable criteria are satisfied:

- [x] Current item `SSU30001` is verified in the item master (browser session; date to be added in `TEST_LOG.md`).
- [ ] On-hand quantity lookup for `SSU30001` is tested and documented.
- [ ] Additional current item codes are tested.
- [ ] Oracle IT confirms API access and required privileges.
- [ ] Dedicated integration identity is provisioned or approved.
- [ ] OAuth method and configuration are confirmed.
- [ ] Read-only item lookup succeeds through the integration backend, not only a browser session.
- [ ] Integration-identity result matches browser-session result for `SSU30001`.
- [ ] Secrets are stored securely.
- [ ] Integration errors are logged without exposing credentials.
- [ ] Kill switch implemented and tested.
- [ ] Rate limits and token behavior confirmed with Oracle IT.
- [ ] No production inventory modifications have occurred.

## 22. Open questions and blockers

| # | Question / blocker | Owner | Status |
|---|---|---|---|
| 1 | Which OAuth flow does the tenant support for the integration? | Oracle IT | Open |
| 2 | Will a dedicated integration identity be provisioned? | Oracle IT | Open |
| 3 | Does a non-production environment exist? | Oracle IT | Open |
| 4 | Rate limits, token lifetime, throttling behavior? | Oracle IT | Open |
| 5 | Are BI Publisher/OTBI/FBDI options available for bulk sync? | Oracle IT | Open |
| 6 | Approve field ownership matrix (Section 5)? | Business owner | Open |
| 7 | Sync frequency, staleness, volume targets (Section 15)? | Business owner | Open |
| 8 | Reconciliation tolerance and alert routing? | Business owner | Open |
| 9 | Transaction prerequisites: types, accounts, periods (Section 12)? | Oracle inventory/finance | Open |
| 10 | Does any personal data pass through the integration? | Security reviewer | Open |
| 11 | What caused `EGP-2776154` and what is its exact message? | Technical lead | Open |

## 23. Immediate next milestone

**Milestone: Verify on-hand quantity for `SSU30001` in organization `CSGC`, then establish secure read-only backend connectivity.**

Do not begin production inventory write operations until Phase 1 is complete and the Oracle team has approved the design and access.

---

## Final project direction

The goal is a dependable enterprise integration, not merely a successful API request.

Oracle-confirmed enterprise records and Nursing Store operational records must remain distinguishable. Every stock movement must be traceable, failed synchronization must not disappear silently, duplicate transactions must be prevented, and users must be able to see whether a transaction is pending locally or confirmed by Oracle.
