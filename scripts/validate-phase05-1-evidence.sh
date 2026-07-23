#!/usr/bin/env bash

set -Eeuo pipefail

readonly PHASE_DIR=".planning/phases/05.1-address-milestone-audit-tech-debt"
readonly UAT="${PHASE05_1_UAT:-$PHASE_DIR/05.1-UAT.md}"
readonly REPORT="${PHASE05_1_REPORT:-$PHASE_DIR/05.1-INSTALLED-REPORT.md}"
readonly FIXED_BUILD="${PHASE05_1_FIXED_BUILD:-$PHASE_DIR/05.1-FIXED-BUILD.md}"
readonly SOURCES="${PHASE05_1_SOURCES:-$PHASE_DIR/05.1-VALIDATION-SOURCES.md}"
readonly VALIDATION="${PHASE05_1_VALIDATION:-$PHASE_DIR/05.1-VALIDATION.md}"
readonly VERIFICATION="${PHASE05_1_VERIFICATION:-$PHASE_DIR/05.1-VERIFICATION.md}"
readonly REQUIREMENTS="${PHASE05_1_REQUIREMENTS:-.planning/REQUIREMENTS.md}"
readonly AUDIT="${PHASE05_1_AUDIT:-.planning/v1.0-MILESTONE-AUDIT.md}"

fail() {
    printf 'ERROR: %s\n' "$*" >&2
    exit 1
}

[[ $# == 1 ]] || fail "Usage: $0 prepared|remediation|live|complete|validation|phase|audit"
case "$1" in
    prepared|remediation|live|complete|validation|phase|audit) ;;
    *) fail "Unknown evidence stage: $1" ;;
esac

python3 - "$1" "$UAT" "$REPORT" "$FIXED_BUILD" "$SOURCES" "$VALIDATION" "$VERIFICATION" "$REQUIREMENTS" "$AUDIT" <<'PY'
import pathlib
import re
import sys

(
    mode,
    uat_name,
    report_name,
    fixed_build_name,
    sources_name,
    validation_name,
    verification_name,
    requirements_name,
    audit_name,
) = sys.argv[1:]

BLOCKING = [
    "LIVE-01-CREATE", "LIVE-02-COMPLETE", "LIVE-03-RESCHEDULE", "LIVE-04-DELETE",
    "LIVE-05-DEADLINE", "LIVE-06-SEARCH", "LIVE-07-NO-REPLAY",
    "LIVE-08-APP-FUNCTION-RECOVERY", "CONFIG-01-LIGHT", "CONFIG-02-DARK",
    "CONFIG-03-PORTRAIT", "CONFIG-04-LANDSCAPE", "CONFIG-05-LARGE-FONT",
    "CONFIG-06-KEYBOARD", "CONFIG-07-DIRECT-RETRY", "CONFIG-08-DIAGNOSTICS-CONTRACT",
]
LIVE = BLOCKING[:8]
CONFIG = BLOCKING[8:]
RESIDUAL = ["RESIDUAL-AGENT", "RESIDUAL-TALKBACK"]
SENTINEL = "PENDING_OBSERVATION"
VALIDATION_FILES = [
    pathlib.Path(".planning/phases/01-create-and-see/01-VALIDATION.md"),
    pathlib.Path(".planning/phases/02-manage-by-stable-id/02-VALIDATION.md"),
    pathlib.Path(".planning/phases/03-find-and-list/03-VALIDATION.md"),
    pathlib.Path(".planning/phases/04-discover-and-diagnose/04-VALIDATION.md"),
]

def die(message):
    raise SystemExit(f"ERROR: {message}")

def read(path):
    path = pathlib.Path(path)
    if not path.is_file():
        die(f"missing file: {path}")
    return path.read_text(encoding="utf-8")

def tables(text):
    groups, current = [], []
    for line in text.splitlines():
        if line.startswith("|"):
            current.append([cell.strip() for cell in line.strip().strip("|").split("|")])
        elif current:
            groups.append(current)
            current = []
    if current:
        groups.append(current)
    return groups

def named_table(text, header):
    for table in tables(text):
        if table and table[0] == header:
            rows = []
            for row in table[2:]:
                if len(row) != len(header):
                    die(f"row has {len(row)} cells, expected {len(header)}: {row}")
                rows.append(dict(zip(header, row)))
            return rows
    die(f"missing table header: {header}")

def unique_by(rows, field, label):
    result = {}
    for row in rows:
        key = row[field]
        if key in result:
            die(f"duplicate {label}: {key}")
        result[key] = row
    return result

uat_rows = named_table(read(uat_name), ["ID", "Kind", "Blocking", "Configuration", "Action", "Expected", "Observed", "Result"])
uat = unique_by(uat_rows, "ID", "UAT ID")
if set(uat) != set(BLOCKING + RESIDUAL):
    die(f"UAT ID mismatch; missing={sorted(set(BLOCKING + RESIDUAL)-set(uat))}, extra={sorted(set(uat)-set(BLOCKING + RESIDUAL))}")
for item in BLOCKING:
    row = uat[item]
    if row["Blocking"] != "yes" or row["Kind"] not in {"installed-human", "configuration-human"}:
        die(f"incorrect blocking/kind fields for {item}")
    for field in ("Configuration", "Action", "Expected"):
        if not row[field]:
            die(f"blank {field} for {item}")
for item in RESIDUAL:
    row = uat[item]
    if row["Kind"] != "residual" or row["Blocking"] != "no" or row["Result"] != "unresolved":
        die(f"incorrect residual disposition for {item}")

def expected_validation_targets():
    expected = []
    for phase, path in enumerate(VALIDATION_FILES, start=1):
        text = read(path)
        section = ""
        wave_index = sign_index = 0
        for line in text.splitlines():
            if line.startswith("## "):
                section = line[3:]
            elif section == "Per-Task Verification Map" and line.startswith("|"):
                cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
                candidate = cells[0] if cells else ""
                if re.fullmatch(rf"{phase:02d}-\d{{2}}-\d{{2}}", candidate):
                    expected.append(candidate)
            elif section in {"Wave 0 Dependencies", "Wave 0 Requirements"} and re.match(r"- \[[ xX]\] ", line):
                wave_index += 1
                expected.append(f"P{phase:02d}-W0-{wave_index:02d}")
            elif section == "Validation Sign-Off" and re.match(r"- \[[ xX]\] ", line):
                sign_index += 1
                expected.append(f"P{phase:02d}-SIGN-{sign_index:02d}")
    return expected

source_rows = named_table(read(sources_name), ["Target ID", "Original validation row", "Source path", "Method or evidence section", "Proof claim", "Phase 05.1 UAT required"])
sources = unique_by(source_rows, "Target ID", "manifest target ID")
expected_targets = expected_validation_targets()
if set(sources) != set(expected_targets):
    die(f"manifest target mismatch; missing={sorted(set(expected_targets)-set(sources))}, extra={sorted(set(sources)-set(expected_targets))}")
for target, row in sources.items():
    source = pathlib.Path(row["Source path"].strip("`"))
    locator = row["Method or evidence section"].strip("`")
    if not source.is_file():
        die(f"source path for {target} is not a file: {source}")
    if not locator or locator not in read(source):
        die(f"missing/nonexistent locator for {target}: {locator!r} in {source}")
    if not row["Original validation row"] or not row["Proof claim"]:
        die(f"blank manifest field for {target}")
    if row["Phase 05.1 UAT required"] not in {"yes", "no"}:
        die(f"invalid UAT flag for {target}")

def require_pending(ids):
    for item in ids:
        row = uat[item]
        if row["Observed"] != SENTINEL or row["Result"] != "pending":
            die(f"{item} must be pending with {SENTINEL}")

def require_pass(ids):
    for item in ids:
        row = uat[item]
        if row["Result"] != "pass":
            die(f"{item} must be pass, got {row['Result']}")
        if not row["Observed"] or row["Observed"] == SENTINEL:
            die(f"{item} requires a non-sentinel observation")

def apk_sha(text, label):
    matches = re.findall(r"APK SHA-256\s*\|\s*`?([0-9a-f]{64})`?", text, re.I)
    if not matches:
        die(f"{label} has no APK SHA-256")
    return matches[0].lower()

if mode == "prepared":
    require_pending(BLOCKING)
    print(f"PASS: prepared — {len(BLOCKING)} blocking rows pending, two residuals unresolved, {len(expected_targets)} retained sources exact")
    raise SystemExit(0)

validation_text = read(validation_name)
task_rows = named_table(validation_text, ["Task ID", "Plan", "Wave", "Requirement", "Threat Ref", "Secure Behavior", "Test Type", "Automated Command", "File Exists", "Status"])
task_map = unique_by(task_rows, "Task ID", "Phase 05.1 validation task")
base_tasks = (
    [f"P01-T0{i}" for i in range(1, 4)]
    + [f"P02-T0{i}" for i in range(1, 4)]
    + ["P03-T01", "P03-T02", "P06-T01", "P06-T02"]
)
human_tasks = ["P04-T01", "P04-T02"]
final_tasks = ["P05-T01", "P05-T02", "P05-T03"]
all_tasks = base_tasks + human_tasks + final_tasks
if set(task_map) != set(all_tasks):
    die(f"Phase 05.1 task set mismatch; missing={sorted(set(all_tasks)-set(task_map))}, extra={sorted(set(task_map)-set(all_tasks))}")

def require_task_state(completed, pending, stage):
    if set(completed) | set(pending) != set(all_tasks) or set(completed) & set(pending):
        die(f"internal {stage} task expectation does not cover the exact task set")
    for item in completed:
        row = task_map[item]
        status = re.sub(r"[^a-z]", "", row["Status"].lower())
        if not ("green" in status or "complete" in status):
            die(f"{item} must be complete/green at {stage}, got {row['Status']}")
        if not row["Automated Command"] or not row["File Exists"]:
            die(f"{item} lacks retained evidence")
    for item in pending:
        if "pending" not in re.sub(r"[^a-z]", "", task_map[item]["Status"].lower()):
            die(f"{item} must remain pending at {stage}, got {task_map[item]['Status']}")

if mode == "remediation":
    require_task_state(base_tasks, human_tasks + final_tasks, mode)
    for item in LIVE[:7]:
        if uat[item]["Result"] != "pass":
            die(f"pre-fix {item} must remain pass")
    if uat[LIVE[7]]["Result"] != "fail":
        die("pre-fix LIVE-08 must remain failed")
    require_pending(CONFIG)
    failure_observation = uat[LIVE[7]]["Observed"].lower()
    for fragment in ("twice", "invalid_argument", "live-recovery", "has not run"):
        if fragment not in failure_observation:
            die(f"pre-fix LIVE-08 disclosure missing {fragment!r}")
    report_text = read(report_name)
    if "HUMAN OBSERVATION PENDING" not in report_text:
        die("pre-fix installed report must remain represented")
    apk_sha(read(fixed_build_name), "fixed build manifest")
    print("PASS: remediation — exact 10 task rows complete; failed pre-fix attempt retained; five human/final rows pending")
    raise SystemExit(0)

fixed_sha = apk_sha(read(fixed_build_name), "fixed build manifest")
report_text = read(report_name)
uat_text = read(uat_name)
if fixed_sha != apk_sha(report_text, "installed report") or fixed_sha != apk_sha(uat_text, "UAT"):
    die("current fixed-build APK SHA differs across manifest, installed report, or UAT")
if "Pre-fix attempt history" not in report_text or "Pre-fix attempt history" not in uat_text:
    die("fixed run must retain distinct pre-fix attempt history in UAT and installed report")

if mode == "live":
    require_pass(LIVE)
    require_pending(CONFIG)
    print("PASS: live — eight foreground rows pass; eight configuration rows remain pending")
    raise SystemExit(0)

require_pass(BLOCKING)
if mode == "complete":
    print("PASS: complete — all 16 blocking rows pass; exactly two residuals remain unresolved")
    raise SystemExit(0)

# Late stages deliberately do not call an earlier mode: shared invariants above are rechecked independently.
completed_by_stage = {
    "validation": base_tasks + human_tasks + ["P05-T01"],
    "phase": base_tasks + human_tasks + ["P05-T01", "P05-T02"],
    "audit": all_tasks,
}
completed = completed_by_stage[mode]
require_task_state(completed, [item for item in all_tasks if item not in completed], mode)

for hard in ("HARD-01", "HARD-02", "HARD-03", "HARD-04"):
    if hard not in validation_text:
        die(f"validation does not map {hard}")

requirements_text = read(requirements_name)
def requirement_state(requirement):
    checklist = re.search(rf"- \[([ xX])\] \*\*{requirement}\*\*", requirements_text)
    trace = re.search(rf"\| {requirement} \| Phase 05\.1 \| ([^|]+) \|", requirements_text)
    if not checklist or not trace:
        die(f"missing checklist/traceability row for {requirement}")
    return checklist.group(1).lower() == "x", trace.group(1).strip()

# HARD-02 and HARD-03 were truthfully completed by Plans 01 and 02 before this plan.
expected_hard = {
    "validation": {"HARD-01": False, "HARD-02": True, "HARD-03": True, "HARD-04": False},
    "phase": {"HARD-01": True, "HARD-02": True, "HARD-03": True, "HARD-04": False},
    "audit": {"HARD-01": True, "HARD-02": True, "HARD-03": True, "HARD-04": True},
}[mode]
for hard, complete in expected_hard.items():
    checked, trace = requirement_state(hard)
    if checked != complete or trace != ("Complete" if complete else "Pending"):
        die(f"stage-inappropriate requirement state for {hard}: checked={checked}, trace={trace}")

if mode == "validation":
    print("PASS: validation — exact 13 task rows complete; HARD-02/03 retained complete; final verification/audit rows pending")
    raise SystemExit(0)

verification_text = read(verification_name)
decision_rows = named_table(verification_text, ["Decision", "Evidence", "Status"])
decisions = [row["Decision"] for row in decision_rows]
wanted_decisions = [f"D-{index:02d}" for index in range(1,24)]
if sorted(decisions) != wanted_decisions or len(decisions) != len(set(decisions)):
    die(f"decision mapping must contain exactly D-01 through D-23, got {decisions}")

if mode == "phase":
    print("PASS: phase — exact 14 task rows, D-01 through D-23, and HARD-01 through HARD-03 are complete")
    raise SystemExit(0)

audit_text = read(audit_name)
for required in ("RESIDUAL-AGENT", "RESIDUAL-TALKBACK", "PASS WITH EXECUTION-HISTORY CAVEAT"):
    if required not in audit_text:
        die(f"fresh audit missing retained boundary: {required}")
stale = [
    "Live-open creation emphasis, restored-row neutral styling",
    "Date-sensitive UI tests, stable-ID test semantics",
    "All-operation live-open mutation snackbar",
    "Installed live-open query snackbar",
    "Diagnostics and Contract large-font/qualitative usability",
    "No targeted test forces invocation-audit storage failure",
    "Phase 1-4 VALIDATION.md execution metadata remains stale",
]
for fragment in stale:
    if fragment in audit_text:
        die(f"fresh audit retains resolved debt fragment: {fragment}")
print("PASS: audit — all 15 task rows and four HARD requirements complete; only named residuals remain")
PY
