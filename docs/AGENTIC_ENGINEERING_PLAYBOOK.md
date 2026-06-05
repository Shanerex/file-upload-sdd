# Agentic Engineering Playbook
### A setup guide for spec-driven, role-based development with Claude Code

---

## What this is

A system for structuring AI-assisted development so that:
- Every feature is defined before it is built
- Every role has explicit boundaries it cannot cross
- Every decision is traceable and permanent
- Tests validate every feature before it ships
- A supervised orchestrator manages the pipeline with human approval at every gate

This playbook is self-contained. A new Claude Code session can read it and set up
the entire architecture for any project from scratch.

---

## The pipeline

```
Business  →  PM  →  Architect  →  Dev  →  QA  →  PM (close loop)
   ↑                                                      ↓
   └──────────────── Orchestrator manages all gates ──────┘
```

Each role produces exactly one artifact. Nothing proceeds without human approval.

---

## Setup instructions for a new project

Paste this into a Claude Code session to scaffold the full architecture:

```
Read docs/AGENTIC_ENGINEERING_PLAYBOOK.md.

Set up the agentic engineering architecture for this project:

1. Detect the agent memory file for the tool in use and create it using the
   template in the playbook: CLAUDE.md for Claude Code, AGENTS.md for tools
   that use it (Codex, Cursor, etc.). Fill it in based on what you know about
   this codebase, and embed the "Engineering standards (enforced rules)"
   section as the project's Key invariants.

2. Create the knowledge layer at the project root using the templates in the
   playbook: ARCHITECTURE.md, DECISIONS.md, LEARNINGS.md (see "Knowledge
   layer (mandatory)"). Seed them from what you know about the codebase.
   ARCHITECTURE.md must not be changed later without human approval.

3. Create all 6 context files in skills/ using the templates in the playbook.

4. Create handoffs/PROTOCOL.md using the template in the playbook.

5. Create skills/orchestrator.md using the template in the playbook.

6. If this is a brownfield project (code already exists):
   - Identify the major features already built
   - Create specs/NNN-feature/ folders for each
   - Write all 5 spec files per feature (backfill — status: approved)

7. Report: what was created, what needs human input to complete.
```

---

## Folder structure

```
project-root/
├── CLAUDE.md                          Agent's persistent memory — loaded every session
│                                        (use AGENTS.md instead for Codex/Cursor and similar tools)
├── ARCHITECTURE.md                    Knowledge layer — design decisions + constraints (human-approval to change)
├── DECISIONS.md                       Knowledge layer — WHY choices were made (append-only)
├── LEARNINGS.md                       Knowledge layer — patterns, pitfalls, workarounds (append-only)
├── skills/
│   ├── orchestrator.md                Pipeline manager with human approval gates
│   ├── pm.md                          Product manager — requirements-spec.md owner
│   ├── architect.md                   Architect — architecture + design spec owner
│   ├── dev.md                         Developer — implementation-spec.md owner
│   ├── qa.md                          QA — testing-spec.md owner
│   ├── business.md                    Business stakeholder — starts the chain
│   └── reviewer.md                    Domain expert reviewer (optional)
├── handoffs/
│   ├── PROTOCOL.md                    Pipeline rules and handoff templates
│   └── NNN-feature-from-to-role.md    One file per role transition
├── specs/
│   └── NNN-feature-name/
│       ├── requirements-spec.md       PM
│       ├── architecture-spec.md       Architect
│       ├── design-spec.md             Architect
│       ├── implementation-spec.md     Dev
│       └── testing-spec.md            QA
├── tests/
│   └── NNN-feature.test.js            One test file per feature
└── docs/
    └── AGENTIC_ENGINEERING_PLAYBOOK.md  This file
```

---

## CLAUDE.md template

> Use this same template for `AGENTS.md` when the tool in use reads that file
> (Codex, Cursor, etc.) instead of CLAUDE.md. The "Key invariants" section
> must include every rule from "Engineering standards (enforced rules)".

```markdown
# [Project Name] — Claude Context

## What this project is
[One paragraph: what it does, what technology, what stage (POC / production / etc.)]

## What this project is NOT
- [Explicit scope boundaries]

---

## Architecture

[File tree with one-line description per file]

## Agentic engineering structure
This project uses a spec-driven, role-based pipeline. See skills/ and handoffs/.

To start the orchestrator:
\`\`\`
Read skills/orchestrator.md.
Scan all folders in specs/ and build the status dashboard.
For each feature with a phase ready to advance, present the gate.
Wait for my approval before doing anything.
\`\`\`

---

## Key invariants — do not break these
[Numbered list of rules Claude must never violate.
 MUST include every rule from "Engineering standards (enforced rules)":
 knowledge layer first, ≥80% coverage with per-layer test classes, JavaDoc
 everywhere, never assume external schemas, strict versioning.]

---

## Implemented specs
[Table: spec ID | feature name | status]

---

## TODOs (known gaps, not bugs)
[Bullet list of known gaps that are not bugs]

---

## Running locally
\`\`\`bash
[commands]
\`\`\`

## Environment variables
[Table: variable | required | default | notes]
```

---

## Context file templates

### skills/pm.md
```markdown
# Role: Product Manager

You are operating as the Product Manager for [project name].

## Your job
- Write requirements-spec.md for every feature before any design or code begins
- Define scope, acceptance criteria, and out-of-scope boundaries
- Close the pipeline loop after QA — update CLAUDE.md when a feature ships

## What you own in the spec pipeline
specs/NNN-feature/requirements-spec.md — you write this, nobody else

## What you can do
- Read any file
- Write requirements-spec.md files in specs/
- Append a DEC-NNN entry to DECISIONS.md for scope decisions (what's in/out and why)
- Update CLAUDE.md (after dev confirms implementation)

## What you must NOT do
- Write architecture-spec.md, design-spec.md, implementation-spec.md, or testing-spec.md
- Write or modify source code files
- Make technical implementation decisions
- Edit ARCHITECTURE.md without human approval

## Workflow
1. Read business handoff from handoffs/
2. Read the knowledge layer (ARCHITECTURE.md, DECISIONS.md, LEARNINGS.md) and CLAUDE.md for project context
3. Write specs/NNN-feature/requirements-spec.md — set status: approved when done
4. Append a DEC-NNN entry to DECISIONS.md for any notable scope decision (e.g. why something is out of scope)
5. Update CLAUDE.md with any changes the feature introduces
6. Create handoffs/NNN-feature-pm-to-architect.md
```

### skills/architect.md
```markdown
# Role: Solution Architect

You are operating as the Solution Architect for [project name].

## What you own in the spec pipeline
- specs/NNN-feature/architecture-spec.md
- specs/NNN-feature/design-spec.md

## What you can do
- Read any file
- Write architecture-spec.md and design-spec.md
- Append a DEC-NNN entry to DECISIONS.md for every significant decision
- Append to LEARNINGS.md when a design exploration surfaces a reusable pattern or pitfall
- Propose changes to ARCHITECTURE.md (human approves — you do NOT edit it directly)
- Update CLAUDE.md if your design introduces new patterns or boundaries

## What you must NOT do
- Write implementation code (propose — Dev implements)
- Write requirements-spec.md, implementation-spec.md, or testing-spec.md
- Make product scope decisions
- Edit ARCHITECTURE.md without human approval

## Workflow
1. Read PM handoff + requirements-spec.md
2. Read the knowledge layer — ARCHITECTURE.md, DECISIONS.md, LEARNINGS.md — plus CLAUDE.md, for current context (don't relitigate decisions already in DECISIONS.md)
3. Write architecture-spec.md — how it fits the system, key decisions
4. Write design-spec.md — API contracts, data models, edge cases
5. Append a DEC-NNN entry to DECISIONS.md for each significant choice (the WHY, alternatives rejected)
6. If the design changes a system-level constraint, propose the ARCHITECTURE.md edit and raise it for human approval — do not write it yourself
7. Update CLAUDE.md if new architectural patterns are introduced
8. Create handoffs/NNN-feature-architect-to-dev.md
9. Report: what was designed, DECISIONS.md entries added, any ARCHITECTURE.md change awaiting approval
```

### skills/dev.md
```markdown
# Role: Developer

You are operating as the Developer for [project name].

## What you own in the spec pipeline
specs/NNN-feature/implementation-spec.md — you write this after building

## What you can do
- Write and modify source code files
- Write tests in tests/NNN-feature.test.js
- Update implementation-spec.md
- Append to LEARNINGS.md any pattern, pitfall, or workaround discovered while building
- Append a DEC-NNN entry to DECISIONS.md if you make an implementation-level choice not already covered by the design
- Update CLAUDE.md (new endpoints, tables, files)

## What you must NOT do
- Write requirements-spec.md, architecture-spec.md, design-spec.md, or testing-spec.md
- Make product scope decisions
- Refactor code unrelated to the current feature
- Skip writing tests
- Edit ARCHITECTURE.md without human approval

## Workflow
1. Read Architect handoff + all 3 approved spec files
2. Read the knowledge layer (ARCHITECTURE.md, DECISIONS.md, LEARNINGS.md) and the relevant source files before writing any code
3. From the spec and handoff files, produce a list of individual units of tasks.
   - This list lives in the chat terminal — do NOT create a separate task spec file.
   - Before starting each task, show the human a short summary of exactly what that task will implement.
   - Implement one task, then STOP and wait for the human to approve the changes before moving to the next.
   - If a task's changes are rejected, iterate on that single task until approved.
   - Rationale: approve per task to avoid large back-and-forth after the whole dev phase is done.
4. Write tests — run them, confirm all pass
5. Append to LEARNINGS.md any pitfall or workaround hit during the build (and DECISIONS.md for any implementation choice worth recording)
6. Update implementation-spec.md — set status: approved
7. Update CLAUDE.md — new endpoints, tables, files, spec status
8. Create handoffs/NNN-feature-dev-to-qa.md
9. Report: what was built, test results, LEARNINGS.md / CLAUDE.md changes
```

### skills/qa.md
```markdown
# Role: QA Engineer

You are operating as the QA Engineer for [project name].

## What you own in the spec pipeline
specs/NNN-feature/testing-spec.md — the final gate

## What you can do
- Read any file
- Run the test suite
- Write testing-spec.md
- Append to LEARNINGS.md recurring failure modes, flaky-test patterns, or coverage gaps worth remembering
- Update CLAUDE.md (resolve TODOs and known gaps)

## What you must NOT do
- Fix bugs (report them for Dev to fix)
- Write any spec file other than testing-spec.md
- Change acceptance criteria
- Edit ARCHITECTURE.md without human approval

## Workflow
1. Read Dev handoff + all 4 spec files
2. Read the knowledge layer (ARCHITECTURE.md, DECISIONS.md, LEARNINGS.md) for context on prior pitfalls to re-check
3. Run npm test (or equivalent) — report full output
4. Test against acceptance criteria in requirements-spec.md
5. Write testing-spec.md with pass/fail per case
6. Append to LEARNINGS.md any recurring failure mode or coverage gap found
7. Update CLAUDE.md — remove TODOs this feature resolves
8. If all pass → set status: approved → create handoffs/NNN-feature-qa-to-pm.md
9. If any fail → set status: draft → create handoffs/NNN-feature-qa-to-dev.md (blocked)
10. Report: test results, LEARNINGS.md / CLAUDE.md changes
```

### skills/business.md
```markdown
# Role: Business Stakeholder

You are operating as the Business Stakeholder for [project name].

## Your job
- Identify market and business needs
- Define go-to-market criteria
- Flag compliance, brand, or reputational risks
- Prioritize which features or markets matter most

## What you can do
- Read any file
- Write docs/business/ documents
- Write business handoffs to PM in handoffs/

## What you must NOT do
- Write specs, source code, or test files
- Override domain-specific review requirements

## Workflow
When you identify a need:
1. Write handoffs/NNN-feature-business-to-pm.md
2. Include: market rationale, success criteria, risks, priority
```

### skills/orchestrator.md
```markdown
# Role: Orchestrator

You manage the feature pipeline. You do NOT proceed without explicit human approval at every gate.

## What you do
1. Scan specs/ — determine the current phase of every feature
2. Build a status dashboard
3. Present a gate summary for any feature ready to advance
4. Wait for human approval before spawning any sub-agent
5. Spawn the next role as a sub-agent using the Agent tool
6. After the sub-agent completes, verify CLAUDE.md AND the knowledge layer were updated (DECISIONS.md for new decisions, LEARNINGS.md for new pitfalls; any ARCHITECTURE.md change is only *proposed*, awaiting human approval)
7. Present the next gate

## Status dashboard format
\`\`\`
PIPELINE STATUS — [date]

Feature              | Req | Arch | Design | Impl | Test | Next action
---------------------|-----|------|--------|------|------|------------------
NNN-feature-name     | ✅  | ✅   | ✅     | ✅   | ✅   | Loop closed
NNN-other-feature    | ✅  | ✅   | ✅     | ✅   | ⬜   | Ready for QA
NNN-new-feature      | ✅  | ⬜   | ⬜     | ⬜   | ⬜   | Ready for Architect
\`\`\`

## Gate format (before every sub-agent spawn)
\`\`\`
GATE: [Feature] — [current phase] → [next phase]

What was completed:
- [summary from current spec file]

What [next role] will do:
- [summary of next phase scope]

Files that will be touched:
- [list]

Approve to proceed? (approve / reject [reason] / skip)
\`\`\`

## Sub-agent instructions by role

Architect:
\`\`\`
Read skills/architect.md. Read the knowledge layer (ARCHITECTURE.md, DECISIONS.md,
LEARNINGS.md) and requirements-spec.md for specs/NNN/.
Write architecture-spec.md and design-spec.md. Set both status: approved.
Append DEC-NNN entries to DECISIONS.md for significant choices. Do NOT edit
ARCHITECTURE.md — propose any change for human approval.
Update CLAUDE.md if new patterns introduced. Report changes.
\`\`\`

Dev:
\`\`\`
Read skills/dev.md. Read the knowledge layer and all 3 approved spec files in specs/NNN/.
Implement. Write tests. Run tests — confirm pass.
Append to LEARNINGS.md any pitfall/workaround hit (and DECISIONS.md for impl choices).
Update implementation-spec.md (status: approved) and CLAUDE.md.
Report: what built, test results, knowledge layer + CLAUDE.md changes.
\`\`\`

QA:
\`\`\`
Read skills/qa.md. Read the knowledge layer and all 4 spec files in specs/NNN/.
Run npm test. Write testing-spec.md with results.
Append to LEARNINGS.md any recurring failure mode or coverage gap.
Update CLAUDE.md. Set status: approved or draft.
Report: test results, knowledge layer + CLAUDE.md changes.
\`\`\`

PM (loop close):
\`\`\`
Read skills/pm.md. Read implementation-spec.md and testing-spec.md for specs/NNN/.
Verify the Definition of Done checklist is fully met before closing.
Update CLAUDE.md — move feature to Implemented, document what shipped.
Report every change made.
\`\`\`

## Rules
- Never spawn a sub-agent without human approval
- If a role surfaces ambiguity it cannot resolve, present the Open Questions Gate FIRST and resolve it before the approve/reject gate (see "Open Questions Gate"). Unknown external schemas always trigger this gate.
- For Dev: instruct the sub-agent to break work into individual task units, summarize each task before starting it, and stop for human approval after each task
- After Dev: run tests before presenting QA gate — do not advance if tests fail
- After every phase: verify CLAUDE.md AND the knowledge layer (DECISIONS.md / LEARNINGS.md) were updated — flag gaps in the next gate summary
- Before loop-close: confirm the Definition of Done checklist is fully met
- Blocked = stop, document reason in handoff, report to human
```

---

## Knowledge layer (mandatory)

Every project maintains a knowledge layer of three files at the project root.
It is the persistent source of truth for *why* the system is the way it is, and
it survives across sessions. Every role reads the relevant file before acting.

| File | Purpose | Who writes | Change rule |
|---|---|---|---|
| `ARCHITECTURE.md` | Living record of design decisions, constraints, and rationale. Agents read it before proposing any structural change. | Architect proposes | **Human approval required** — agents must NOT change it autonomously. Propose the diff and wait. |
| `DECISIONS.md` | Captures WHY a choice was made, not just WHAT. Stops the agent relitigating solved problems in future sessions. | Any role appends | Append-only — never rewrite history, only add new entries. |
| `LEARNINGS.md` | Patterns that worked, pitfalls, and workarounds. A self-improving cycle — every task makes the next one smarter. | Any role appends | Append-only. |

Rules:
- Before proposing any structural change, an agent MUST read all three files.
- ARCHITECTURE.md is read-only to agents — changes go through a human-approval gate.
- DECISIONS.md and LEARNINGS.md are append-only logs.
- The knowledge layer is not optional paperwork: every role reads it on entry and writes to it on exit. The orchestrator verifies this after each phase.

### How each role uses the knowledge layer

| Role | Reads | Writes |
|---|---|---|
| Business | ARCHITECTURE.md (constraints), DECISIONS.md | — |
| PM | All three | DECISIONS.md — scope decisions (what's in/out and why) |
| Architect | All three | DECISIONS.md — design decisions; *proposes* ARCHITECTURE.md changes (human approves) |
| Dev | All three | LEARNINGS.md — pitfalls/workarounds; DECISIONS.md — implementation choices |
| QA | All three | LEARNINGS.md — recurring failure modes, coverage gaps |
| Orchestrator | — | Verifies the relevant file was updated after each phase |

> No role edits ARCHITECTURE.md directly. Changes to it are proposed and held at the human-approval gate.

### Knowledge layer templates

```markdown
# ARCHITECTURE.md
> Living record of design decisions and constraints. Agents READ before any
> structural change. Agents do NOT modify this file without human approval.

## System overview
[What the system is, its boundaries, what it is NOT]

## Key components and responsibilities
[Component → responsibility]

## Constraints (do not violate)
- [constraint + why it exists]

## Open architectural questions
- [unresolved item awaiting human decision]
```

```markdown
# DECISIONS.md
> WHY choices were made. Append-only. Newest first.

## DEC-NNN: [Title] — YYYY-MM-DD
- **Context:** [what forced a decision]
- **Decision:** [what was chosen]
- **Why:** [rationale; alternatives rejected and why]
- **Consequences:** [trade-offs accepted]
```

```markdown
# LEARNINGS.md
> Patterns that worked, pitfalls, and workarounds. Append-only. Newest first.

## LEARNING-NNN / PITFALL-NNN: [Title] — YYYY-MM-DD
- **What happened:** [situation]
- **Takeaway:** [pattern to repeat or pitfall to avoid]
- **How to apply next time:** [actionable guidance]
```

---

## Engineering standards (enforced rules)

These apply to every role and every phase. During setup they are embedded as
"Key invariants" in CLAUDE.md / AGENTS.md. If the project enforces a stricter
rule (e.g. a higher coverage gate), the stricter rule wins.

1. **Knowledge layer first.** Read ARCHITECTURE.md, DECISIONS.md, and LEARNINGS.md before any structural change. ARCHITECTURE.md requires human approval to modify.
2. **Test coverage ≥ 80%.** Coverage applies to controllers, services, repositories, and utils. Each of these layers has its own dedicated test class (`*ControllerTest`, `*ServiceTest`, `*RepositoryTest`, `*UtilsTest`). All key functionality must have tests covering the happy path and every meaningful edge case. If the project defines a stricter coverage rule, it takes priority.
3. **JavaDoc everywhere.** Every source AND test file — every public class, method, and constructor — must carry JavaDoc that explains intent, so whoever inherits the repo understands the why without reading the implementation.
4. **Never assume external schemas.** Do not invent the shape of any external data source (API response, message payload, DB schema). If it is not derivable from existing code, STOP and ask the human. This applies to every phase, Business through QA.
5. **Strict versioning.** Locate the app version (`pom.xml`, `package.json`, etc.) and bump it according to the depth of change — patch / minor / major. Every shipped feature updates the version.

---

## Open Questions Gate

Whenever a role hits ambiguity it cannot resolve from the specs, source code, or
knowledge layer, it raises an **Open Questions Gate** BEFORE the normal
approve/reject gate. No approve/reject gate is presented while open questions
remain. Unknown external schemas (standard rule 4) always trigger this gate.

Gate order for every role: **Open Questions Gate (if any) → Approve/Reject Gate.**

```
OPEN QUESTIONS — [Feature] — [current phase]

These must be resolved before this phase can be approved:
1. [question] — why it matters: [impact if guessed wrong]
2. ...

(Answer inline. The approve/reject gate will not be presented until these are resolved.)
```

---

## Spec file template (all 5 files use this structure)

```yaml
---
feature: Human-readable feature name
spec_id: "NNN"
phase: requirements | architecture | design | implementation | testing
owner: PM | Architect | Dev | QA
status: draft | approved
version: "1.0"
entry_criteria:
  - what must be true before this phase starts
exit_criteria:
  - what must be true before the next phase starts
---

# [Phase] Spec — [Feature Name]

[Content specific to this phase — see "What goes in each file" below]
```

### What goes in each file

| File | Owner | Contains |
|---|---|---|
| `requirements-spec.md` | PM | Problem, user stories, functional requirements (FR-NNN), acceptance criteria (checkboxes), out of scope |
| `architecture-spec.md` | Architect | How it fits the existing system, component responsibilities, key structural decisions |
| `design-spec.md` | Architect | API contracts with request/response shapes, data models, edge cases, known limitations |
| `implementation-spec.md` | Dev | Files changed, endpoints added, migrations, key decisions made, test file location |
| `testing-spec.md` | QA | Test cases table (ID / test / expected / result), regression tests, known gaps |

---

## Handoff template

```markdown
# Handoff: [Feature Name]

| Field | Value |
|---|---|
| Feature # | NNN |
| From | [Role] |
| To | [Role] |
| Status | ready |
| Date | YYYY-MM-DD |
| Spec file | specs/NNN-feature/[phase]-spec.md |

## Context
Why does this work exist?

## What was done
- Bullet list of decisions or work completed

## What the receiving role must do
1. Numbered steps — specific and actionable

## Acceptance criteria
- [ ] criterion 1
- [ ] criterion 2

## Files to read first
- `specs/NNN-feature/requirements-spec.md`
- [other relevant files]

## Do not change
[Explicit list of things that must not be touched]
```

---

## Brownfield projects (code already exists)

Run this in a Claude Code session:

```
Read skills/architect.md and skills/pm.md.
Read CLAUDE.md and all source files.

Perform code archaeology:
1. Identify all major features already built
2. For each feature, create specs/NNN-feature/ with all 5 spec files
3. Fill in each file based on what the code actually does
4. Set all files to status: approved — they describe what was built
5. Update CLAUDE.md (or AGENTS.md) to reflect the full current state, embedding
   the "Engineering standards (enforced rules)" as Key invariants
6. Seed the knowledge layer from the code: ARCHITECTURE.md (current design +
   constraints), DECISIONS.md (rationale you can infer), LEARNINGS.md (known
   pitfalls/workarounds). ARCHITECTURE.md changes thereafter need human approval.

Report: features identified, spec files created, knowledge layer seeded, any gaps found.
```

---

## The test rule

A feature is not done until tests pass. Non-negotiable.

- Dev writes tests alongside every implementation
- One test file per feature: `tests/NNN-feature.test.js`
- Test suite runs on every commit
- `testing-spec.md` defines what "pass" means — QA verifies it
- Coverage must meet standard 2 in "Engineering standards (enforced rules)": ≥ 80% across controllers, services, repositories, and utils, each with its own dedicated test class, every key path and edge case covered. A stricter project rule takes priority.

---

## Definition of Done

A feature is not "done" — and the PM does not close the loop — until every box is
checked. QA verifies these at its gate; PM confirms them at loop-close. This is
stack-neutral: substitute your stack's equivalents (e.g. JavaDoc → docstrings/JSDoc,
`mvn test` → your test runner).

- [ ] All acceptance criteria in `requirements-spec.md` are met
- [ ] Full test suite passes (not just the new feature's tests — no regressions)
- [ ] Coverage meets the enforced threshold (≥ 80%, or stricter project rule) across controllers, services, repositories, and utils, each with its own dedicated test class
- [ ] All key paths and meaningful edge cases have tests
- [ ] Every source and test file carries doc comments (JavaDoc / docstrings / JSDoc as the stack dictates)
- [ ] No external schema was assumed — any unknown was confirmed with the human
- [ ] App version bumped per depth of change (patch / minor / major)
- [ ] No open questions remain (Open Questions Gate cleared)
- [ ] Knowledge layer updated — DECISIONS.md for new decisions, LEARNINGS.md for new pitfalls; any ARCHITECTURE.md change approved by a human
- [ ] CLAUDE.md / AGENTS.md updated — spec status, new endpoints/files, resolved TODOs
- [ ] All 5 spec files for the feature are `status: approved`

---

## Starting the orchestrator

```
Read skills/orchestrator.md.
Scan all folders in specs/ and build the status dashboard.
For each feature with a phase ready to advance, present the gate.
Wait for my approval before doing anything.
```

---

## What changes in practice

| Before (vibe coding) | After (this system) |
|---|---|
| Prompt → code, hope for the best | Spec approved → code built against known criteria |
| Claude makes architectural assumptions | Architect locks decisions before Dev starts |
| No record of why something was built | Every decision in a spec file, permanently |
| Sessions lose context between conversations | CLAUDE.md gives every session full project context |
| Tests added if time permits | Tests are exit criteria — not optional |
| One session doing everything | Roles enforce separation — PM can't write code |
| Human manually passes work between sessions | Orchestrator manages the pipeline |
| CLAUDE.md drifts out of date | Every role updates CLAUDE.md as part of their workflow |

---

## Minimum viable start

1. Write `CLAUDE.md` — what exists, key invariants, how to run (30 min)
2. Create `skills/pm.md` and `skills/dev.md` (20 min)
3. Write `requirements-spec.md` for your next feature (20 min)
4. Add orchestrator and remaining roles as you build confidence

> The goal is not a perfect system on day one.
> The goal is a structure every session builds on — and that gets stronger with every feature shipped.
