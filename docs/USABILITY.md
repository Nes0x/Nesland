# Nesland usability review

This source review follows the navigation and preference paths. Device checks remain separate.

| Area | Finding and design decision |
| --- | --- |
| First run | Keep setup and tutorial replay separate. The optional tutorial edits the same preferences as the app and uses an isolated example. |
| Island | Two similar lists made it hard to predict where a setting lived. Sources now has two views. Elements handles activation, order and content. Display handles per-source defaults and bulk changes. |
| Placement and appearance | Keep sizing visible. Expand corners and spacing on demand. Only show dependent controls when the relevant effect can use them. |
| Notifications and media | Use the element gear for content. Choose conversation bubble behavior in one sheet. Configure the Island bubble for each source in Display. These settings affect different surfaces. |
| Daily overview | Use the same available sources as Display. Preserve hidden sections and saved order when a source becomes unavailable. |
| Display rules | Keep exceptions separate from defaults. Show only relevant effects, with source-app differences on a separate line when both contexts apply. |
| Builder | Keep preview, editing and export in the shared layout. Explicit element settings can override inherited source defaults. |
| Integrations | Keep advanced access and credentials separate from ordinary host selection. Reuse source names with an explicit automation allowlist. |
| Tools | Keep activation in Tools. An unavailable tool can hide an element without changing its stored position. Hiding the dock tab has no effect on activation. |
| Settings | Preserve the separate save and load flows, permission actions, local reports, and independent controls for replaying release notes and clearing highlights. |

## Regression checks

- In Polish and English, check both source views at large font sizes and in landscape. Verify the last row clears the Floating Dock and Back returns to the selected view.
- Open a copied clock option, an old battery percentage link and a media bubble link. Verify the target opens without enabling its parent. Ordinary navigation should start at the top.
- Cancel a reorder and a bulk edit. Change a single default and confirm unrelated settings and display rules stay intact.
- Disable and restore calendar access and notification access. Check the overview and source list together. Check that read-only navigation never requests permissions.
- Compare inside-only, outside-only and unrestricted rule summaries with the checker, including hidden views and partial notification overrides.
