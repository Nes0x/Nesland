"""Retain the Nesland command and keep filename while sharing the catalog generator."""
import os
from pathlib import Path
from runpy import run_path

root = Path(__file__).resolve().parents[1]
kit = Path(os.environ.get("ISLAND_KIT_DIR", root.parent / "nesland-island-kit"))
generate = run_path(str(kit / 'scripts/generate_translation_catalog.py'))['generate']
generate(root, 'nesland_translation_keep.xml')
