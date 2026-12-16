# Upstream

- BitChord is attributed in THIRD_PARTY_NOTICES.md. Review upstream source revisions after playback stabilization.
- Existing METH history carries the Codeberg listen and playback ports. Revera comparison is in progress.
- Revera `6d76eee8b229c912966535aa1cc61fec90da5624`: adapt bounded range validation and CDN link failover (`0267575`); leave native transport and host wiring outside this batch. Known provider IDs remain first choice; METH has no full shared ISRC contract. Token persistence and source integration review remain open.
- BitChord integration follows Android regression and release gates. History was squashed before this branch, so identify divergence from saved upstream attribution and content rather than assuming an available Git merge base.
- Confirmed canonical remote `https://github.com/kushagrasinghx/BitChord.git`, main at `84e796cd9145d7e4f3ded092b40fcdda0d31b5b2` when checked. No BitChord code integrated during this stabilization batch.
