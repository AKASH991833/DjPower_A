"""Source and media utilities for DjPower_A."""
from __future__ import annotations
import re
from pathlib import Path
from urllib.parse import parse_qs, urlparse

VIDEO_ID = re.compile(r'^[A-Za-z0-9_-]{11}$')


def parse_youtube_url(value: str) -> str:
    """Return a normalized YouTube URL; reject non-YouTube and unsafe schemes."""
    value = value.strip()
    p = urlparse(value)
    if p.scheme not in ('http', 'https') or p.username or p.password:
        raise ValueError('Paste a valid YouTube video or playlist URL')
    host = (p.hostname or '').lower()
    if host not in ('youtube.com', 'www.youtube.com', 'm.youtube.com', 'music.youtube.com', 'youtu.be'):
        raise ValueError('Only YouTube links are supported')
    q = parse_qs(p.query)
    if host == 'youtu.be':
        ident = p.path.strip('/').split('/')[0]
        if not VIDEO_ID.fullmatch(ident):
            raise ValueError('Invalid video ID')
        return f'https://www.youtube.com/watch?v={ident}'
    if p.path == '/playlist':
        lid = q.get('list', [''])[0]
        if not re.fullmatch(r'[A-Za-z0-9_-]{6,128}', lid):
            raise ValueError('Invalid playlist ID')
        return f'https://www.youtube.com/playlist?list={lid}'
    if p.path.startswith(('/shorts/', '/live/')):
        ident = p.path.strip('/').split('/')[-1]
    elif p.path == '/watch':
        ident = q.get('v', [''])[0]
    else:
        raise ValueError('Unsupported YouTube URL')
    if not VIDEO_ID.fullmatch(ident):
        raise ValueError('Invalid video ID')
    lid = q.get('list', [''])[0]
    if lid and re.fullmatch(r'[A-Za-z0-9_-]{6,128}', lid):
        return f'https://www.youtube.com/watch?v={ident}&list={lid}'
    return f'https://www.youtube.com/watch?v={ident}'


def display_size(size: int | float | None) -> str:
    if size is None or size < 0:
        return 'Unknown'
    for unit in ('B','KB','MB','GB','TB'):
        if size < 1024 or unit == 'TB':
            return f'{size:.1f} {unit}' if unit != 'B' else f'{int(size)} B'
        size /= 1024
    return 'Unknown'


def estimate_audio_size(seconds: float, kbps: int) -> int:
    return max(0, round(seconds * kbps * 1000 / 8))


def safe_download_folder(folder: str) -> Path:
    p = Path(folder).expanduser().resolve()
    p.mkdir(parents=True, exist_ok=True)
    if not p.is_dir():
        raise ValueError('Download folder is invalid')
    return p
