# Copy verified backups to Google Drive with rclone

[Deployment roadmap](../README.md#deployment-on-the-ubuntu-mac-mini) · Outline proposal

## Scope

After a [scheduled backup](../../changes/archive/2026-12-26-schedule-timesheet-backups/proposal.md) succeeds, use rclone to copy the complete verified snapshot into a dated Google Drive directory.
Encrypt backup contents before upload and keep rclone credentials and recovery keys outside the repository and backup set.
Use independent local and remote retention so deleting a local snapshot cannot silently remove the off-site copy.

Report transfer failures, retry safely and verify the uploaded copy.
Rehearse recovery on a replacement host using a downloaded snapshot, separately stored keys and the matching application release.
Verify the restored bookings and operation receipts.
