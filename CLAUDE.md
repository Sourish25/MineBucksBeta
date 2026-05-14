# MineBucks Development Rules

## Tool Usage (MANDATORY)
- Use `PowerShell` to create/overwrite files when Edit fails
- Use `Write` tool for new files
- Use `Read` only when absolutely needed
- NEVER loop on Edit failures - use PowerShell instead

## Completed Fixes (from Bug Report)

### CRITICAL: Database & Revenue Tracking
1. ✅ Export/import methods added to RevenueViewModel
2. ✅ Average earnings added (7d, 30d, 180d, 365d)
3. ✅ Daily earnings calculation FIXED ("sum of deltas" approach)
4. ✅ Timezone fixed (uses device local timezone)
5. ✅ RevenueSnapshot marked @Serializable
6. ✅ BackupManager created
7. ✅ RevenueDao updated with export/import queries
8. ✅ Unique device ID for fallback (DataStoreManager.getOrCreateDeviceId())
9. ✅ Database cleanup (deleteOldSnapshots called with 1-year threshold)
10. ✅ Last Known Total stored in DataStore (survives DB deletion)
11. ✅ Last snapshot time tracked
12. ✅ Last update time tracked
13. ✅ API rate limiting (5 min cooldown)

### HIGH PRIORITY: Notification System
14. ✅ Notification threshold uses user-defined setting
15. ✅ Hardcoded notification strings → string resources
16. ✅ Notification ID uses unique timestamp
17. ✅ Notification settings UI added to SettingsScreen
18. ✅ Notifications can be enabled/disabled via Settings
19. ✅ Notification threshold configurable via Settings

### MEDIUM: Graph & Visualization
20. ✅ Y-axis formatting added (NumberFormat with commas)
21. ✅ Grid lines added to chart
22. ✅ Daily earnings now calculated correctly (sum of deltas per day)

### MODERATE: Data Reliability
23. ✅ Data validation added (reject >$10M, warn on negative)
24. ✅ Currency conversion failure handled (falls back to USD)
25. ✅ Unique device ID for fallback
26. ✅ Database migration strategy added (placeholder for migrations)
27. ✅ exportSchema = true

### NEW: Audit System
28. ✅ AuditManager created (data/audit/AuditManager.kt)
29. ✅ AuditEntry data class (data/audit/AuditEntry.kt)
30. ✅ Audit log integrated into RevenueWorker (snapshot saved, DB cleanup, errors)
31. ✅ Audit log integrated into RevenueViewModel (import/export)
32. ✅ Audit Log UI added to SettingsScreen (view last 50 entries)
33. ✅ Audit log clear with confirmation dialog
34. ✅ AuditManager added to ModRevenueApplication

### NEW: Revenue Insights
35. ✅ Best earning day exposed in RevenueUiState
36. ✅ Worst earning day exposed in RevenueUiState
37. ✅ Total earnings all-time exposed in RevenueUiState

## Phase 1: Quick UI Wins (COMPLETED)
1. ✅ Time Range Selector for Graph (FilterChip row in DashboardScreen)
2. ✅ "Last Updated" Timestamp (added to ViewModel + UI display)
3. ✅ Revenue Insights Card (best/worst day, total earnings)
4. ✅ Rate Limiting UI Feedback (warning card in DashboardScreen)

## Phase 2: Features (Medium Complexity)
5. ✅ Revenue Goals Feature (DRAFT 4) - Goal Card + settings UI
6. ⬜ Graph Export as Image (DRAFT 5)
7. ⬜ Widget Improvements (DRAFT 8)

## Phase 3: Infrastructure (Harder)
8. ⬜ Offline Mode / Cache (DRAFT 7)
9. ⬜ CurseForge Reliability (DRAFT 10)
10. ⬜ Unit Tests (DRAFT 9)
11. ⬜ Expense Tracking (ExpenseEntity + ExpenseDao created, need UI)

## Remaining Work
- Test compilation (Gradle build broken on user's PC - skip for now)

## Key Files Modified
- `DataStoreManager.kt` - Added: lastKnownTotal, lastSnapshotTime, lastUpdateTime, lastApiCallTime, audit log storage, notification settings
- `RevenueViewModel.kt` - New: "sum of deltas" calculation, lastKnownTotal integration, AuditManager, insights
- `RevenueWorker.kt` - Added: rate limiting, lastKnownTotal save, audit logging
- `SettingsScreen.kt` - Added: notification settings UI, audit log UI
- `AppDatabase.kt` - Added: exportSchema=true, migration placeholder
- `RevenueHistoryGraph.kt` - Added: Y-axis formatting, grid lines
- `NEW: AuditManager.kt` - Audit log system
- `NEW: AuditEntry.kt` - Audit entry data class
- `ModRevenueApplication.kt` - Added: auditManager
- `strings.xml` - Added: notification strings, audit log strings
