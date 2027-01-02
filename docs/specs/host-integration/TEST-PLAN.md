# Test Plan: Host integration

- Spec: [SPEC.md](./SPEC.md)
- Implementation plan: [IMPLEMENT.md](./IMPLEMENT.md)
- Spec review: Changes required
- Implementation-plan approval: Pending
- Test-plan approval: Pending
- Reviewed baseline: full #9 spec baseline `20a82d7d44572a26c9fc2a565f68aa966e5d2d00`
- Baseline snapshot: clean tracked commit `20a82d7d44572a26c9fc2a565f68aa966e5d2d00`

## Current contract baseline

- On 2027-01-02 the user approved the
  [ADR 0005 contract](../../adr/0005-delegate-undo-history-and-host-failure-recovery-to-archi.md)
  and documentation-only alignment of SPEC.md, this plan, and IMPLEMENT.md.
- Baseline: commit `c486b3680cc2f49e4484251240ceacdb9601b2aa` plus the dated SPEC.md contract
  revision: pre-write rejection leaves the diagram unchanged; normal undo/redo remains required;
  host failure recovery and history reconstruction are not acceptance obligations.
- Affected historical plan baselines are stale for this contract. Full-feature approval remains
  Pending; this scoped approval does not resolve geometry, routing, or installed-host gaps.

## Baseline evidence

- The documented Windows Java 21 isolated verification at commit
  `20a82d7d44572a26c9fc2a565f68aa966e5d2d00` passed `bash scripts/verify-archi.sh`: 38 pure-layout
  tests, 97 host OSGi tests, no failures or skips, and all per-file coverage gates.
- The run is OSGi/integration evidence. It does not establish installed-host layout behavior except
  where a separately recorded Windows report documents it.
- The distribution scope records a user-confirmed Archi 5.12.1 Windows installed-host command,
  layout, and one-command undo/redo: `docs/specs/distribution/TEST-PLAN.md:18-22`.
- The
  [issue #9 review outcome](https://github.com/sergehas/archi-layout/issues/9#issuecomment-8263248030),
  recorded 2026-12-31 by Copilot for the full #9 baseline
  `20a82d7d44572a26c9fc2a565f68aa966e5d2d00`, is **Changes required** because Q-01 and Q-02 remain
  unresolved. #7 and #10 remain open. This outcome does not change the In Progress status or approve
  the draft plans.
- This test plan does not infer macOS/Linux installed-host behavior, routing, resizing, or
  unreported nesting behavior from that report.

## Acceptance-criterion coverage

The following AC-HI IDs are plan-local labels for the unnumbered acceptance criteria in spec section
4; they are not new stable spec IDs.

| ID       | Scenario and observable result                                                                                         | Level and existing test reference                                                                                                                                                                                       | Procedure or command                                                                               | Evidence / gap                                                                                                                                  |
| -------- | ---------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| AC-HI-01 | Eligible selection lays out only selected visual instances and permitted contained geometry.                           | OSGi handler test: `LayeredLayoutHandlerTest.java:125-143`; command: `LayeredDiagramLayout.java:125-290`                                                                                                                | Full verification; additionally repeat in installed Archi for the approved Windows scope           | OSGi evidence passes. Windows report establishes command/layout scope but not all geometry.                                                     |
| AC-HI-02 | Nonempty selection with no visual instance shows an actionable error and does not fall back to the diagram.            | OSGi handler test: `LayeredLayoutHandlerTest.java:1199-1207`; selection logic: `LayeredLayoutHandler.java:188-195`                                                                                                      | Full verification; manual error check in installed host if required                                | Evidenced OSGi; installed-host rendering of the error is not separately established.                                                            |
| AC-HI-03 | Empty selection lays out the diagram objects and leaves no separate scope outside that diagram.                        | Direct command test: `LayeredDiagramLayoutTest.java:33-68` passes `List.of()` for all four directions and verifies both objects move with undo/redo. Active-editor routing: `LayeredLayoutHandler.java:181-191,225-230` | Full verification; independently add or run a manual active-editor/other-diagram isolation check   | Direct empty-selection command behavior is evidenced. Active-editor routing and isolation from other diagrams are not established by this test. |
| AC-HI-04 | Successful layout is undone once, restoring affected bounds and connection geometry.                                   | OSGi GEF command tests: `LayeredDiagramLayoutTest.java:57-62,578-605`; handler test `250-282`                                                                                                                           | Full verification; repeat undo in installed Windows host                                           | OSGi evidence passes. Windows report establishes general one-command undo, not every route/nesting case.                                        |
| AC-HI-05 | An undone layout is redone once and all layout changes return.                                                         | OSGi GEF command tests: `LayeredDiagramLayoutTest.java:602-610`; handler test `250-282`                                                                                                                                 | Full verification; repeat redo in installed Windows host                                           | OSGi evidence passes; Windows report establishes general redo, not every case.                                                                  |
| AC-HI-06 | Invalid result or stale snapshot detected before execution reports an error and leaves the diagram unchanged.          | OSGi validation/stale tests: `LayeredDiagramLayoutTest.java:70-82,817-889`; handler tests `1023-1039`                                                                                                                   | Full verification; reject before writes and compare the unchanged diagram                          | Existing OSGi tests cover pre-write rejection. Compensation tests are stronger implementation evidence, not required host recovery.             |
| AC-HI-07 | Successful nested layout preserves containment and moves needed container geometry in one operation.                   | Selected-subtree tests: `LayeredLayoutHandlerTest.java:145-202,1044-1063`; implementation `LayeredDiagramLayout.java:585-620`                                                                                           | Full verification                                                                                  | Evidenced only for the explicitly bounded selected-container subset; general resize behavior is incomplete.                                     |
| AC-HI-08 | Automatic container dimension remains `-1` as children move.                                                           | OSGi automatic-size tests: `LayeredLayoutHandlerTest.java:173-202,943-957`; implementation `LayeredDiagramLayout.java:585-620`                                                                                          | Full verification                                                                                  | Evidenced by OSGi measurement tests; installed-host growth/shrink rendering is unverified.                                                      |
| AC-HI-09 | Explicit container dimension never becomes smaller.                                                                    | Current implementation preserves existing explicit bounds; general container resize is not implemented.                                                                                                                 | Remaining host/nesting check depends on #7; no passing host check currently establishes this rule  | Gap/blocked: container resizing remains in the host spec and implementation depends on #7.                                                      |
| AC-HI-10 | Supported sibling layout fits the verified content area and leaves parent bounds unchanged.                            | OSGi tests: `LayeredLayoutHandlerTest.java:590-752,805-845,1082-1097`; safe-area logic `LayeredLayoutHandler.java:195-246`                                                                                              | Full verification; repeat with the approved installed-host representative fixture only if required | Evidenced for unlabeled, supported rectangular group fixtures; #7 blocker evidence does not establish every shape/label case.                   |
| AC-HI-11 | Explicit container moves descendants once, including a selected descendant, without moving local bounds independently. | OSGi tests: `LayeredLayoutHandlerTest.java:145-202`; subtree mapping `LayeredDiagramLayout.java:550-620`                                                                                                                | Full verification; separately verify installed host if this subtree behavior is in scope           | Evidenced OSGi for bounded subtrees; general nested behavior remains blocked.                                                                   |
| AC-HI-12 | Unsupported nested geometry or required resizing is rejected without diagram change.                                   | OSGi tests: `LayeredLayoutHandlerTest.java:642-720,1099-1117`; safe-area logic `LayeredLayoutHandler.java:195-246`                                                                                                      | Full verification                                                                                  | Evidenced for the explicitly unsupported subset; safe general resize rejection remains owned by #7.                                             |

## Material business-rule coverage

| Rule                                                                                                       | Scenario and observable result                                                                                                                                                                                                | Existing evidence / gap                                                                                                                                                                                                                    |
| ---------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| BR-HI-01 Visual instances identify nodes, not semantic elements                                            | Visual-instance mapping: `ArchiGraphAdapterTest.java:39-51`. Shared semantic-element preservation: `LayeredDiagramLayoutTest.java:388-409`. `ArchiGraphAdapter.java:17-20`; `LayeredDiagramLayout.java:158-188`               | Evidenced for mapping one visual ID and preserving two appearances of one semantic element; installed-host repeated-appearance check not mapped.                                                                                           |
| BR-HI-02 Selection scope and semantic relationships                                                        | Empty/selection scope: `LayeredDiagramLayoutTest.java:33-68`; active-editor guard: `LayeredLayoutHandler.java:181-191,225-230`. Shared semantic-element references remain unchanged: `LayeredDiagramLayoutTest.java:388-409`. | Direct command and semantic-reference preservation are evidenced. Active-editor routing and isolation from other diagrams are not established. No installed-host semantic-model diff or complete relationship-preservation diff is mapped. |
| BR-HI-03 Finite dimensions, valid coordinates, duplicate IDs, invalid endpoints                            | Validation tests: `LayeredDiagramLayout.java:158-188,200-230,620-645`; graph tests in `layout-tests/src/test/java/org/archilayout/tests/GraphTest.java`                                                                       | Evidenced unit/OSGi; host edge-endpoint combinations remain in host scope.                                                                                                                                                                 |
| BR-HI-04 Bendpoints preserved by default; routing remains an external feature                              | Boundary/bendpoint tests: `LayeredLayoutHandlerTest.java:250-282`; routing prototype tests `287-328,459-543`                                                                                                                  | Default preservation evidenced. Optional routing remains dependent on #7 geometry/rendering evidence; #10 host-history recovery is not a prerequisite.                                                                                     |
| BR-HI-05 Current slice preserves boundary and connection-to-connection data and rejects stationary overlap | Boundary tests: `LayeredLayoutHandlerTest.java:250-282,330-358`; overlap logic `LayeredDiagramLayout.java:253-281`                                                                                                            | Evidenced OSGi for boundary storage and overlap rejection; routing of such links remains blocked.                                                                                                                                          |
| BR-HI-06 Supported nested selection conditions                                                             | Rectangular GroupFigure checks: `LayeredLayoutHandler.java:195-246`; tests `590-752,805-845`                                                                                                                                  | Evidenced for the constrained subset; labeled, image, unsafe, or other shapes remain rejected/unverified.                                                                                                                                  |
| BR-HI-07 Selected-container subtree conditions                                                             | Bounded descendants, locks, automatic dimensions: `LayeredDiagramLayout.java:585-620`; tests `145-202,943-998,1067-1117`                                                                                                      | Evidenced OSGi; general resize and host rendering remain blocked.                                                                                                                                                                          |
| BR-HI-08 Nested automatic/explicit size policy                                                             | The implementation snapshot has no general container resize; spec `host-integration/SPEC.md:93-95`                                                                                                                            | Gap/blocked; unfinished host behavior depends on #7 and must not be reported complete.                                                                                                                                                     |
| BR-HI-09 Safe child placement and measurement                                                              | Live figure/content-pane checks: `LayeredLayoutHandler.java:195-246`; tests `642-720,867-915,1023-1039`                                                                                                                       | Evidenced only for the supported rectangle; general safe-area policy remains #7 open.                                                                                                                                                      |
| BR-HI-10 Selection rejection and dialog choices                                                            | Selection tests `1163-1236`; dialog tests `1381-1425`; routing control remains absent                                                                                                                                         | Evidenced OSGi; the Windows report explicitly records command use, layout, undo, and redo, but does not establish the dialog behavior.                                                                                                     |

## Verification procedures

### Repository verification

- Full: `bash scripts/verify-archi.sh`
- Headless Linux: `xvfb-run -a bash scripts/verify-archi.sh`
- Distribution-only, when a relevant archive is needed:
  `bash scripts/verify-archi.sh --distribution-only`
- Coverage gate is included by the full script and JaCoCo checks.

### Focused existing tests

The Windows full run at commit `20a82d7d44572a26c9fc2a565f68aa966e5d2d00` covered the relevant
Maven/Tycho modules and passed. It provides the baseline evidence for this draft.

### Existing Windows installed-host procedure

Use the existing documented distribution-scope report in
`docs/specs/distribution/TEST-PLAN.md:18-22`. Its confirmed checks are:

- install the local archive in clean Archi 5.12.1;
- confirm the Diagram Layout command;
- apply layout to an approved demo diagram;
- undo once and redo once.

Do not repeat or expand the report to claim:

- every layout mode;
- nested containers or general resizing;
- route recomputation;
- macOS or Linux;
- connection-to-connection routing;
- stale snapshot or listener failure recovery.

## Remaining gaps

- **R-01**: Full nested-coordinate and routing behavior is not verified:
  `host-integration/SPEC.md:142-144`.
- **R-02**: The existing OSGi test runtime is not an installed Archi application:
  `host-integration/SPEC.md:145-147`.
- **Q-01**: A safe child-placement area is not established: `host-integration/SPEC.md:151-154`.
- **Q-02**: Boundary/stationary routing policy is not established:
  `host-integration/SPEC.md:155-157`.
- **#7** dependency: general nesting, resizing, and routing remain blocked. Issue #7 records its
  preceding status as Reviewed; this does not establish a spec-review approval or unblock #7.
- **#10** host limitation: listener failures can lose command history; ADR 0005 accepts this
  external limitation without requiring plugin recovery or blocking routing delivery.
- macOS and Linux installed-host behavior remains unverified.

## Shared failure checks

Verify normal one-command undo/redo and pre-write rejection through the shared host integration.
Application errors must be reported without success-shaped recovery claims. Existing listener and
rollback-failure fixtures characterize stronger current Java behavior; they remain unchanged but are
not requirements to restore diagram state or GEF history after a host exception. Later undo/redo
errors use the applicable host mechanism; installed-host error presentation is not established by
detached OSGi fixtures.

## Documentation-alignment verification: 2027-01-02

- `mvn -B -ntp spotless:apply` — Passed.
- `bash .\scripts\verify-archi.sh` — Passed on Windows with Java 21: 38 pure-layout and 97 OSGi
  tests, no failures, errors, or skips; all per-file branch and method coverage gates passed.
- Contract/link/status audit and `git diff --check` — Passed. Java and tests remain unchanged; no
  feature status transition or installed-host failure-recovery verification is claimed.

## Lifecycle handoffs

- `spec-review`: resolve Q-01/Q-02 and renew or record the approved outcome. The full #9 baseline
  review is recorded as Changes required, not as approval.
- `test-planner`: approve this plan after baselining every criterion and material rule.
- `implementation-plan`: preserve Pending approval status for the remaining-scope approach.
- `#7`: retain Blocked until safe nesting and routing policies and evidence are resolved.
- `#10`: document the accepted host limitation; do not require history repair for the routing
  handoff. Keep independent #7 geometry and rendering checks.
