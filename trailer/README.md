# CommandSMP trailer renderer

Renders a 180-second Minecraft-inspired pixel-art trailer with original procedural visuals and a synthesized instrumental soundtrack. No external video generator or paid credits are required.

## Local render

Install Python 3.11+, FFmpeg, and the dependencies in requirements.txt. Run:

    pip install -r requirements.txt
    python trailer/render_trailer.py

Output: output/CommandSMP_Trailer.mp4 (960x540, 15 fps, H.264/AAC).

## GitHub Actions

Open Actions, select Render CommandSMP Trailer, then choose Run workflow. Download the CommandSMP-Trailer artifact when the run completes.

The visual style is custom 2D/2.5D pixel art, not captured 3D Minecraft gameplay. Edit trailer/render_trailer.py to adjust scenes, timing, or soundtrack.
