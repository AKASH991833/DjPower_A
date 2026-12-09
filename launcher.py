"""Portable Windows entry point, including bundled FFmpeg on PATH."""
from pathlib import Path
import os
import sys

if getattr(sys, 'frozen', False):
    home = Path(sys.executable).resolve().parent
    os.environ['PATH'] = str(home) + os.pathsep + os.environ.get('PATH', '')

from app.__main__ import main

if __name__ == '__main__':
    main()
