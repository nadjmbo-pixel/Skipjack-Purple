# NBTUBE Pulse Rooms (P3) — architecture only

Status: **not implemented**. There is no backend, realtime service, or verified host in this
repository, so no room screen or synchronization claim is shipped. This document defines the
minimum backend and client contract required before any UI is added.

## Scope

Pulse Rooms are synchronized group viewing: create/join by code or link, shared queue and
playback position, host controls (play/pause/seek/queue edits), host transfer, reconnection with
drift correction, and privacy/report/block controls. Video/audio still come from each
participant's own device; the room service coordinates state only and stores no media.

## Service contract (to be built separately)

- **Transport**: authenticated WebSocket (or WebRTC data channel for peer fallback) carrying
  versioned JSON/CBOR messages; TLS only. No ad or tracking SDKs.
- **Room lifecycle**: short-lived room code (6–8 unambiguous characters) maps to an opaque room id;
  room expires after an idle timeout. Link join uses a server-issued invite token, never a user id.
- **Authority**: host is the only client allowed to issue `play`, `pause`, `seek`, `queue.add`,
  `queue.remove`, and `queue.reorder`. Server assigns a monotonically increasing `revision` and
  `serverTimeMs` to every state change; clients reject stale/out-of-order revisions.
- **Presence**: clients send heartbeat with playback position, buffering state, and media id.
  Server responds with room snapshot + clock offset estimate (NTP-style four timestamps) so
  clients compute server time without trusting the host clock.
- **Drift correction**: clients schedule play/pause/seek at a server timestamp; after a seek or
  join, playback position is aligned to host position + elapsed server time. Small drift (<750 ms)
  is corrected by playback speed nudging only if the media player supports it; otherwise seek at
  a safe point. Large drift or media mismatch triggers a resync offer, never a silent jump.
- **Reconnect**: exponential backoff with jitter, resume from `revision`; server returns only
  missed events or a fresh snapshot if the gap is too large. Host loss promotes a new host by
  server rule (oldest connected participant on a stable connection) and broadcasts new revision.
- **Moderation & privacy**: no auto-join from history; invites are explicit; block/report endpoints
  store minimal moderation records with retention policy; room messages are not retained longer
  than the room lifetime. No chat is required in v1; if added, it needs its own report/abuse plan.
- **Limits & abuse**: per-IP room creation rate limits, message size/revision caps, auth via
  existing app session (or anonymous device-bound token if guest rooms are approved), and clear
  operator identity for reports.

## Client integration plan

1. `PulseTransport` interface with a fake in-memory implementation for deterministic unit tests
   (host election, revision ordering, clock offset, drift correction, reconnect).
2. `PulseRoomState` in a process-scoped repository; `PlayerState` remains the playback source of
   truth locally. A room session listens to local player transitions and only accepts remote
   commands while in a room.
3. Feature-flagged entry point in Settings/Library, **off by default** and clearly labelled
   experimental only after a real service and threat model exist. Until then no button or mock
   room is shown.
4. Tests required before launch: two-client sync with simulated latency/jitter/loss, host
   transfer, reconnect after missed revisions, blocked/report flows, and playback unaffected after
   leaving a room or when the service is unreachable.

## Open decisions for the owner

- Backend hosting/operator, persistence/retention, account vs anonymous rooms, whether chat or
  voice is in scope, and legal/privacy review for shared viewing data.
