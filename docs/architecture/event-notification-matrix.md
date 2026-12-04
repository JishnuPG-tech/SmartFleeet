# SmartFleet Event & Notification Matrix

| Event Type | Trigger / Authority | Recipients | Payload Contract (`data`) | UI Destination |
|---|---|---|---|---|
| `driver_registered` | `POST /auth/driver/register` commits `pending_verification` | Active `super_admin` / `dispatcher` devices | `event_id`, `event_type`, `entity_id` (`userId`) | Admin → Drivers → Pending |
| `driver_approved` | `POST /admin/drivers/{id}/approve` commits `active` | Target driver's active devices | `event_id`, `event_type`, `entity_id` (`userId`) | Driver Dashboard |
| `driver_rejected` | `POST /admin/drivers/{id}/reject` commits `inactive` | Target driver's active devices | `event_id`, `event_type`, `entity_id` (`userId`) | Pending / Support Screen |
| `job_assigned` | Admin dispatch transaction commits | Assigned driver's active devices | `event_id`, `event_type`, `entity_id` (`shipmentId`) | Driver → Active Trip Offer |
| `trip_milestone` | Driver updates `accepted` / `loading` / `in_transit` / `arriving` | Active `super_admin` / `dispatcher` devices | `event_id`, `event_type`, `entity_id` (`shipmentId`) | Admin → Shipments Detail |
| `pod_completed` | Server validates OTP & POD transaction | Active `super_admin` / `dispatcher` + driver | `event_id`, `event_type`, `entity_id` (`shipmentId`) | Admin → Completed / Audit |
| `sos_alert` | Authenticated driver raises SOS | All active `super_admin` / `dispatcher` devices | `event_id`, `event_type`, `entity_id` (`alertId`) | Admin → Alerts Center |

**Deduplication & Reliability:** Every event carries a deterministic `event_id`. The Android client deduplicates by `event_id` so FCM push, foreground refresh, and resume sync never render duplicate alerts.
