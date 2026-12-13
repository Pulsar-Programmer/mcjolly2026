# Asset guidelines

- Keep item textures and similar small inventory assets at 16×16 pixels, following Minecraft's default pixel art scale.
- Design directly on the 16×16 grid with crisp pixel edges and transparent backgrounds where appropriate.
- Use a different resolution only when the user explicitly requests it.

# Wiki synchronization

- There is a companion wiki website at `/Users/maze/Desktop/Minecraft Organizer/site`.
- Sync the wiki only after changes to mod items, blocks, textures, recipes, loot tables, advancements, structures, or `advent_calendar.json` have merged into `main`. Use the merged version of `main` as the source for the sync:
  1. Run `python3 scripts/mcjolly-wiki/build_data.py /Users/maze/.t3/projects/mcjolly2026` (or pass this repo's path) inside `/Users/maze/Desktop/Minecraft Organizer/site` to regenerate `src/content/wiki/data.json` and `public/wiki/{icons,models,structures}`.
  2. If new items or landmarks were added, add their descriptions/stats/obtain notes in `/Users/maze/Desktop/Minecraft Organizer/site/scripts/mcjolly-wiki/content.py` before running `build_data.py`.
  3. Verify the site with `pnpm build` in `/Users/maze/Desktop/Minecraft Organizer/site`, then commit and push the updated wiki files (`public/wiki`, `src/content/wiki/data.json`, and `scripts/mcjolly-wiki/content.py` if edited).
