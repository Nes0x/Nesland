"""Retain the Nesland command and keep filename while sharing the catalog generator."""
from pathlib import Path
from runpy import run_path

root = Path(__file__).resolve().parents[1]
generate = run_path(str(root.parent / 'nesland-island-kit/scripts/generate_translation_catalog.py'))['generate']
generate(root, 'nesland_translation_keep.xml')
