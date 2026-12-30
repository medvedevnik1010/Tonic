# Review ledger — Tonic

## Basis
- Change set: greenfield project `/home/nikita/projects/tonic` (no git repository) — base scaffold, `core/audio`, `core/di/DispatcherModule.kt`, and feature `feature/tonic` to be generated; frozen contract at `.agent-state/Tonic/contract.md`
- Review mode: initial-full
- Acceptance criteria: 12 criteria frozen in `.agent-state/Tonic/contract.md` (single-screen offline note+chord detector; permission flow; note/octave/frequency/cents accuracy; A4 reference 415..466; silence timeout; 24 major/minor triad chords and no chord false positive on single harmonic note; start/stop and mic release; error/retry; Material 3 light/dark + en/ru + accessibility; architecture invariants; tests)
- Out of scope: local persistence/history/settings, network/API/accounts/analytics, recording/playback, chord qualities beyond major/minor triads, polyphonic transcription, MIDI/metronome/instrument presets, tablet/landscape/Wear layouts, localization beyond English/Russian
- UX states: idle, listening, detecting, permissionRequired, permissionDenied, permissionPermanentlyDenied, error, retry, disabled

## Waivers
| ID | Rule | Reason | Approved by | Date |
|---|---|---|---|---|
| — | — | none | — | — |

## Findings
| ID | Severity | Owner | File:line | Status | Decision | Evidence |
|---|---|---|---|---|---|---|
| — | — | — | — | — | — | initial review pending |

## Rounds
| Round | Mode | Open blocking | New findings | Outcome |
|---|---|---|---|---|
| 1 | initial-full | pending | pending | pending |

## Test evidence
- Pending test-engineer report.
