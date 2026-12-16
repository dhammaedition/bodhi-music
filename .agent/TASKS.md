# Tasks

| ID | Status | Scope and acceptance |
| --- | --- | --- |
| MIX-001 | IMPLEMENTED_UNVERIFIED | Collaborator `ab55e1a` limits long-transition tempo nudges. 9de4ea3 scopes tempo easing to the actual track. Validate DSP, transitions, pitch and underruns across required durations and hardware. |
| META-001 | IMPLEMENTED_UNVERIFIED | `c0da2c4` scopes album rows and requires release plus runtime corroboration for conflicting artists. JVM regression passed. Live Views, cached results and end-to-end playback pending. |
| PLAY-001 | IMPLEMENTED_UNVERIFIED | `ab9eab0` keeps collaborator seed matching, caps attempts and seeks to the first late recommendation when playback had ended. Device/party queue behavior pending. |
| SOURCE-001 | IMPLEMENTED_UNVERIFIED | Keep `e0d5185` truncated-range recovery and `d54494c` alternative lookup. `0267575` and `56c264c` validate byte ranges and truncated responses, and keep transport outages from skipping tracks. 539c704 uses extension seek-table boundaries and 5e12e70 rejects expired relay links. 363c49e waits for reconnection before retrying an interrupted stream. Verify the stall, auth, reconnect, seeking and continuity. |
| REVERA-001 | IN_PROGRESS | Read source at `6d76eee`. Adapted CDN range checks in 0267575 and fragment-aligned reads from Revera 388d4f6 in 539c704. See UPSTREAM.md for remaining auth and identity work. |
| HOME-001 | IMPLEMENTED_UNVERIFIED | Keep `562bc10` paging changes. Verify request ownership with errors and rapid navigation. |
| INTRO-001 | IMPLEMENTED_UNVERIFIED | `0b36cf0` uses the 1080p source for the existing Mixkit clip, adds a poster and releases the decoder on end/error. File decoded cleanly. Device lifecycle check pending. |
| POWER-001 | IN_PROGRESS | `dff99a7` gates ambient/reveal clocks on foreground and uses one reveal owner. `ab9eab0` bounds radio calls, `0b36cf0` ends the intro decoder. `99a30ba` limits queue ring and quality badge motion. 76567c7 removes repeated queue scouting, and 762d618 pauses hidden artwork processing. Device baselines and whole-app audit pending. |
| UI-001 | IN_PROGRESS | `dff99a7` isolates slider drawing state, adds slider accessibility actions and caches mesh palettes. `7fcc033` retains queue scroll bounds during deck collapse and caches fade brushes. 1e918d0 applies the artwork setting to portrait phones/tablets and Spotify Canvas. Screen placement, remaining Settings and rendered device audit pending. |
| CODE-001 | IN_PROGRESS | Reviewed player recovery, AutoMix easing, stream transport, selected Compose rendering paths and worker scheduling. Complete the remaining Kotlin, persistence and native review. |
| UPSTREAM-001 | IN_PROGRESS | Adapted BitChord’s queue scroll fix. Review remaining compatible correctness and performance candidates after local gates. |
| VERIFY-001 | IN_PROGRESS | User owns all remaining test runs. See VERIFICATION.md for existing results and the device checklist. |
| SHIP-001 | IN_PROGRESS | User authorized integrating the repair into main and will run manual checks. The existing workflow stays manual. |
