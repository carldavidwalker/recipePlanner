# Dinner Sorted (working name): project notes

Native Android app (Kotlin + Jetpack Compose) for weeknight dinner planning and an aisle-grouped shopping list. Built from Carl's "Weeknight dinners" web page. Read this first in any new session.

## Decisions so far
- UK only, Play Store, free with ads plus a paid remove-ads option. Friends test first.
- Phone-only data. We do not sell or store user data, so no Firebase or accounts. Later, opt-in sharing via a file in the user's own Google Drive (drive.file scope).
- AI later, on-device Gemini Nano only. Settings has an on/off switch that does nothing yet.
- Fresh, polished UI. Colour themes (Sunshine, Ocean, Forest, Berry) plus light/dark/system.
- Supermarket picker with a switch to hide the Find buttons.
- Personal family details removed from the recipe data. Family profiles come later and are entered by the user.

## Recipe data
`app/src/main/assets/recipes.json`: 100 recipes imported from the original page (Carl is happy with the list). 150 more are planned for a later stage to reach 250.

Per recipe: `id, name, minutes, tags` (q quick, r reheats well, f family dinner), `vegAlt` (text or null), `hasMeat`, `noAlt` (meat on purpose, no veggie alternative wanted), `salmon`, `ingredients` (name, qty for 4, unit, aisle, alt = only for the veggie alternative), `steps` (text, minutes).
Aisle codes: v fruit & veg, m meat, f fish, c fridge, b bread, t cupboard, z freezer, l snacks, o other, s staples (shown as "Cupboard check").
Carl wants some meat meals with no alternative: set `noAlt: true` on those recipes. None are set yet.

## Stages
1. (this branch) project, themes, settings, bundled recipes, week planner (Mon to Sun), recipe view, favourites, own meals, search and filters, shopping list.
2. Family profiles and wizard, health goals, substitutes.
3. 150 new recipes (more vegan, gluten free, dairy free).
4. Backup, then Drive sharing (can edit / view only).
5. On-device AI.
6. Ads, paid upgrade, Play listing.

## Housekeeping
- `applicationId` is a placeholder (`com.dinnersorted.app`). Change it before the first Play upload.
- Build: `./gradlew assembleDebug` (needs the Android SDK).

## New recipes awaiting Carl's review
Six meat-only meals (`noAlt: true`, `draft: true` in recipes.json), added at Carl's request: steakchips, gammon, porkchops, lambchops, fryup, beefstew. Remove the `draft` flag once reviewed.
