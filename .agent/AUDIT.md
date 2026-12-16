# Audit

- Repository scopes: app, shared, sharedUi, extension-spotify, native audio, Gradle and Android publishing.
- PlaybackService autoplay loop: successful recommendations can all be removed by the second duplicate check; session history and seed can still be updated. Late results added to an ended player need explicit continuation.
- TrackMatcher: exact duration currently overrides conflicting known artist names even when there is no corroborating release.
- UI/battery: collaborator reduced decorative idle redraws and paused playback polling. Continue from video visibility, transition clocks, and the now-playing state boundary.
- Screen-level traces, settings inventory, source-set coverage and hardware baselines remain open.
- Follow-up: album rows are taken from the album's track shelf; search/source substitution requires stronger evidence when credits differ. Checked the YouTube browse parser and shared source matcher. Live catalogue and cache migration still need verification.
- Settings meter now reads animated position in Canvas and exposes progress semantics. The AutoMix reveal clock does no background frame work and uses one owner when expanded and mini covers coexist. Only the touched UI paths were inspected this batch.
- Source reader validates start/end and known file size before consuming a 206. A truncated range retries the same offset against the next link. Verify retry timing and provider variations with actual playback.
