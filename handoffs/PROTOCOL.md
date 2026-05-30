# Handoff Protocol

## Rules
1. No role may begin work without a handoff file from the previous role.
2. No handoff file may be created before the current phase's spec is `status: approved`.
3. The Orchestrator presents a gate summary before every sub-agent spawn — human must approve.
4. If a phase is blocked (test failure, ambiguous spec, missing input), the receiving role creates a `blocked` handoff back to the sender. Work stops until resolved.
5. CLAUDE.md must be updated by every role as part of their exit criteria.

## Handoff filename convention
```
handoffs/NNN-feature-name-from-to.md
```
Examples:
- `001-file-upload-business-to-pm.md`
- `001-file-upload-pm-to-architect.md`
- `001-file-upload-architect-to-dev.md`
- `001-file-upload-dev-to-qa.md`
- `001-file-upload-qa-to-pm.md`
- `001-file-upload-qa-to-dev-blocked.md`

## Handoff template
```markdown
# Handoff: [Feature Name]

| Field | Value |
|---|---|
| Feature # | NNN |
| From | [Role] |
| To | [Role] |
| Status | ready / blocked |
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

## Status definitions
| Status | Meaning |
|---|---|
| `ready` | Receiving role may begin immediately |
| `blocked` | Work cannot proceed — reason documented in handoff body |
| `approved` | Human has reviewed and approved this handoff at the gate |
