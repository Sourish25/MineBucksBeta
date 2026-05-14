# MineBucks Remaining Improvements Draft

## CURRENT STATE SUMMARY
✅ Core bug fixes done (daily earnings logic, notifications, audit system, data validation)
✅ Database layer improved (migrations placeholder, cleanup, lastKnownTotal)
⚠️ Many UI features drafted but not implemented
⚠️ No unit tests
⚠️ Graph time range selector UI not done
⚠️ "Last updated" timestamp not shown in UI

---

## DRAFT 1: Time Range Selector for Graph
**Problem:** Graph always shows current week (7 days). Users can't see 30d, 90d, or all-time data.
**Solution:**
- Add `graphTimeRange` to RevenueUiState (7, 30, 90, 180, 365, -1 for "all")
- Add `setGraphTimeRange(days: Int)` to ViewModel
- Filter `dailyEarnings` based on selected range before passing to graph
- UI: Row of FilterChips in DashboardScreen: "7D", "30D", "90D", "6M", "1Y", "All"
- Selected chip highlights with primary color

**Files to modify:**
- `RevenueViewModel.kt` — add state + method
- `DashboardScreen.kt` — add chip row above graph
- `strings.xml` — add chip labels

---

## DRAFT 2: "Last Updated" Timestamp Display
**Problem:** User can't tell if data is stale. No indication of when last sync happened.
**Solution:**
- We already store `lastUpdateTime` in DataStore
- Add `lastUpdateText: String?` to RevenueUiState
- Calculate relative time in ViewModel: "Just now", "2 mins ago", "1 hour ago", "Yesterday"
- Display in DashboardScreen near total revenue
- Color-code: green (<5 min), orange (<1 hour), red (>1 hour)

**Files to modify:**
- `RevenueViewModel.kt` — add lastUpdateText calculation
- `DashboardScreen.kt` — display timestamp
- `strings.xml` — add time format strings

---

## DRAFT 3: Revenue Insights Display
**Problem:** We calculate `bestEarningDay`, `worstEarningDay`, `totalEarningsAllTime` but never show them in UI.
**Solution:**
- Add an "Insights" card to DashboardScreen
- Show: "Best day: $X on [date]", "Worst day: $X on [date]", "Total earned: $X"
- Use icons: 📈 for best, 📉 for worst, 💰 for total
- Make it collapsible (expandable/collapsible)

**Files to modify:**
- `DashboardScreen.kt` — add InsightsCard composable
- `strings.xml` — add insight labels

---

## DRAFT 4: Revenue Goals Feature
**Problem:** Users can't set targets for daily/monthly earnings.
**Solution:**
- Add to DataStore: `dailyGoal`, `monthlyGoal` (Double, default 0 = disabled)
- Add to RevenueUiState: `dailyGoalProgress: Float?`, `monthlyGoalProgress: Float?`
- Calculate progress in ViewModel
- UI: Goal card in DashboardScreen with progress bar
- Settings: Add goal configuration (text fields to set $ amount)

**Files to modify:**
- `DataStoreManager.kt` — add goal preferences
- `RevenueViewModel.kt` — calculate progress
- `DashboardScreen.kt` — show goal card
- `SettingsScreen.kt` — add goal settings
- `strings.xml` — add goal strings

---

## DRAFT 5: Graph Export as Image
**Problem:** Users can't share their revenue graph on social media.
**Solution:**
- Add "Export" button near graph
- Use `ViewCapture` or `Compose` screenshot API to capture graph
- Save to Pictures folder or share via Intent
- Show "Saved to Downloads" or "Shared" confirmation

**Files to modify:**
- `DashboardScreen.kt` — add export button
- `RevenueHistoryGraph.kt` — make it capturable (add `Modifier.captureToImage()` support)
- New: `ImageExportManager.kt` — handle saving/sharing
- `strings.xml` — add export strings

---

## DRAFT 6: Rate Limiting UI Feedback
**Problem:** When rate limited, user sees nothing. No feedback that refresh was skipped.
**Solution:**
- Add `rateLimited: Boolean` to RevenueUiState
- Set to true when API call is skipped due to rate limiting
- Show snackbar or text: "Rate limited. Try again in X minutes."
- Auto-clear after 5 seconds

**Files to modify:**
- `RevenueViewModel.kt` — add rateLimited state
- `DashboardScreen.kt` — show rate limit warning
- `strings.xml` — add rate limit string

---

## DRAFT 7: Offline Mode / Cache for Failed Syncs
**Problem:** If network is down, user sees error. No cached data for offline viewing.
**Solution:**
- Cache last successful API response in DataStore
- On network failure, show cached data with "Offline mode" indicator
- Queue failed syncs to retry when network returns
- Add "Offline mode" banner at top when offline

**Files to modify:**
- `DataStoreManager.kt` — add cached revenue data storage
- `RevenueViewModel.kt` — load cached data on failure
- `DashboardScreen.kt` — show offline banner
- `strings.xml` — add offline strings

---

## DRAFT 8: Widget Improvements
**Problem:** Widget is basic. No customization, no last updated time, no daily change.
**Solution:**
- Add widget size options (small: total only, medium: total + change, large: total + change + graph)
- Show last updated time in widget
- Show daily change (+$X or -$X)
- Add "Tap to refresh" functionality
- Add transparency/opacity setting

**Files to modify:**
- Widget layout XMLs — create small/medium/large variants
- `RevenueWidget.kt` — update to show more info
- `SettingsScreen.kt` — add widget customization options
- `strings.xml` — add widget strings

---

## DRAFT 9: Unit Tests
**Problem:** Zero test coverage. Core logic untested.
**Solution:**
- Test daily earnings calculation (sum of deltas logic)
- Test average earnings calculation
- Test notification threshold logic
- Test currency conversion
- Test AuditManager
- Use JUnit + Turbine for Flows + MockK for dependencies

**Files to create:**
- `test/.../RevenueViewModelTest.kt`
- `test/.../AuditManagerTest.kt`
- `test/.../DataStoreManagerTest.kt`

---

## DRAFT 10: CurseForge Web Scraping Reliability
**Problem:** Web scraping breaks if HTML changes. No fallback if scraping fails.
**Solution:**
- Add retry logic (3 attempts with exponential backoff)
- Add fallback: if scraping fails, use last known CurseForge revenue
- Add validation: scraped points should be reasonable (not negative, not >1M)
- Show warning in UI if using stale CF data

**Files to modify:**
- `RealRevenueDataSource.kt` or wherever CF scraping happens
- `RevenueWorker.kt` — handle CF failure gracefully
- `strings.xml` — add CF error strings

---

## IMPLEMENTATION PRIORITY (Order to implement in dev loop)

### Phase 1: Quick UI Wins (do these first)
1. ✅ Time Range Selector for Graph (DRAFT 1)
2. ✅ "Last Updated" Timestamp (DRAFT 2)
3. ✅ Revenue Insights Display (DRAFT 3)
4. ✅ Rate Limiting UI Feedback (DRAFT 6)

### Phase 2: Features (medium complexity)
5. Revenue Goals Feature (DRAFT 4)
6. Graph Export as Image (DRAFT 5)
7. Widget Improvements (DRAFT 8)

### Phase 3: Infrastructure (harder)
8. Offline Mode / Cache (DRAFT 7)
9. CurseForge Reliability (DRAFT 10)
10. Unit Tests (DRAFT 9)

---

## DEV LOOP STRATEGY
1. Pick next item from Phase 1
2. Implement it
3. Verify it works (or at least compiles)
4. Update CLAUDE.md
5. Commit (when user ready)
6. Repeat until Phase 1 done
7. Move to Phase 2, then Phase 3

---

## CURRENT TASK LIST (for development loop)
- [ ] Time Range Selector UI (DRAFT 1)
- [ ] Last Updated timestamp display (DRAFT 2)
- [ ] Revenue Insights card (DRAFT 3)
- [ ] Rate limiting UI feedback (DRAFT 6)
- [ ] Revenue Goals (DRAFT 4)
- [ ] Graph Export (DRAFT 5)
- [ ] Widget Improvements (DRAFT 8)
- [ ] Offline Mode (DRAFT 7)
- [ ] CurseForge Reliability (DRAFT 10)
- [ ] Unit Tests (DRAFT 9)
