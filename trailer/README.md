# CommandSMP 3D cinematic trailer

This replaces the discarded 2D renderer with an original procedural 3D Blender scene.

- Pip: white block-style player.
- All rival and supporting players: black block-style players.
- 3D terrain, dirt starter hut, AFK lagoon, obsidian fortress, moat, redstone traps, shield, cinematic lighting and animated camera.
- 180 seconds, 1280x720, 12 FPS, H.264 MP4.

## Render with GitHub Actions
Open Actions → Render CommandSMP 3D Trailer → Run workflow. Download the `CommandSMP-3D-Trailer` artifact after a successful run.

## Render locally
Install Blender 4.x and run:
```bash
blender --background --factory-startup --python trailer/render_trailer.py
```

This is an original procedural 3D animation prototype, not captured Minecraft gameplay or a finished studio animation.
