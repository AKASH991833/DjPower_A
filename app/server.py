"""Local-only FastAPI service providing real yt-dlp metadata and downloads.

Use only for videos you own or are permitted to save.
"""
from __future__ import annotations
import asyncio
import hashlib
import hmac
import secrets
import mimetypes
import json
import os
import shutil
import sqlite3
import sys
import threading
import uuid
from collections import deque
from datetime import datetime, timezone
from pathlib import Path
from typing import Literal

from fastapi import FastAPI, HTTPException
from fastapi.responses import FileResponse
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel, Field
from .core import parse_youtube_url, display_size, estimate_audio_size, safe_download_folder

try:
    import yt_dlp
except ImportError:
    yt_dlp = None

IS_FROZEN = getattr(sys, 'frozen', False)
BASE_DIR = Path(getattr(sys, '_MEIPASS', Path(__file__).resolve().parent.parent))
WEB_DIR = BASE_DIR / 'web'
DATA_DIR = Path(os.environ.get('DJPOWER_DATA', Path.home() / '.djpower_a')).expanduser()
DATA_DIR.mkdir(parents=True, exist_ok=True)
DEFAULT_DOWNLOADS = Path.home() / 'Downloads' / 'DjPower_A'
DB = DATA_DIR / 'library.sqlite3'
TASKS: dict[str,dict] = {}
TASK_LOCK = threading.RLock()
MEDIA_SECRET = secrets.token_bytes(32)
MEDIA_MAP: dict[str, Path] = {}

app = FastAPI(title='DjPower_A', docs_url=None, redoc_url=None, openapi_url=None)


def init_db():
    with sqlite3.connect(DB) as db:
        db.execute('CREATE TABLE IF NOT EXISTS history (id TEXT PRIMARY KEY, title TEXT, path TEXT, kind TEXT, created_at TEXT)')
        db.execute('CREATE TABLE IF NOT EXISTS settings (key TEXT PRIMARY KEY, value TEXT NOT NULL)')

init_db()


class UrlRequest(BaseModel):
    url: str = Field(min_length=12, max_length=2000)
    playlist: bool = False


class DownloadRequest(UrlRequest):
    kind: Literal['video', 'audio'] = 'video'
    format_id: str = 'best'
    quality: int = Field(default=1080, ge=144, le=4320)
    audio_format: Literal['mp3','m4a','opus','flac','wav'] = 'mp3'
    folder: str = str(DEFAULT_DOWNLOADS)
    selected_entries: list[str] = Field(default_factory=list, max_length=3000)


def ydl_required():
    if yt_dlp is None:
        raise HTTPException(503, 'yt-dlp is not installed')


def flatten_formats(formats: list[dict], duration: float | None):
    audio_candidates = [f for f in formats if f.get('acodec') not in ('none',None) and f.get('vcodec') == 'none']
    best_audio = max(audio_candidates, key=lambda f: f.get('abr') or f.get('tbr') or 0, default=None)
    audio_size = ((best_audio or {}).get('filesize') or (best_audio or {}).get('filesize_approx') or 0)
    result = []
    for f in formats:
        if f.get('vcodec') in ('none',None) or not f.get('height'):
            continue
        n = f.get('filesize') or f.get('filesize_approx')
        if n is None and duration and f.get('tbr'):
            n = estimate_audio_size(duration, f['tbr'])
        if f.get('acodec') == 'none' and n:
            n += audio_size
        result.append({
            'id': str(f.get('format_id','')),
            'height': f.get('height'), 'fps': f.get('fps'),
            'ext': f.get('ext'), 'codec': f.get('vcodec'),
            'size': round(n) if n else None,
            'size_label': display_size(n),
            'estimated': not bool(f.get('filesize')) or bool(f.get('acodec')=='none'),
            'has_audio': f.get('acodec') not in ('none',None),
        })
    return sorted(result, key=lambda f: (f['height'], f['fps'] or 0, f['size'] or 0), reverse=True)


def extract(url: str, flat=False):
    opts = {'quiet':True,'no_warnings':True,'skip_download':True,'noplaylist':False,
            'extract_flat':'in_playlist' if flat else False,
            'socket_timeout':20,'retries':2,'ignoreerrors':False}
    with yt_dlp.YoutubeDL(opts) as ydl:
        return ydl.extract_info(url, download=False)


@app.get('/api/health')
def health():
    return {'ok': True, 'engine': yt_dlp is not None, 'ffmpeg': shutil.which('ffmpeg') is not None,
            'version': '0.1.0', 'platform': sys.platform}


@app.post('/api/inspect')
async def inspect(req: UrlRequest):
    ydl_required()
    try:
        url = parse_youtube_url(req.url)
        data = await asyncio.to_thread(extract, url, True)
        if data.get('_type') == 'playlist' or data.get('entries'):
            entries = list(data.get('entries') or [])[:3000]
            return {'type':'playlist','title':data.get('title') or 'Playlist','url':url,
                    'entries':[{'id':str(e.get('id') or ''),'title':e.get('title') or 'Untitled',
                                'duration':e.get('duration'), 'thumbnail':e.get('thumbnail')}
                               for e in entries if e]}
        data = await asyncio.to_thread(extract,url,False)
        duration = data.get('duration')
        return {'type':'video','title':data.get('title'),'channel':data.get('uploader'),
                'duration':duration,'thumbnail':data.get('thumbnail'), 'url':url,
                'formats':flatten_formats(data.get('formats',[]),duration),
                'audio_estimates':[{ 'bitrate':b,'size':estimate_audio_size(duration,b) if duration else None,
                                     'label':display_size(estimate_audio_size(duration,b)) if duration else 'Unknown',
                                     'estimated':True} for b in (320,256,192,128)]}
    except Exception as ex:
        raise HTTPException(422, f'Unable to read media information: {str(ex)[:280]}')


def store_task(tid, **updates):
    with TASK_LOCK:
        TASKS[tid].update(updates)


def download_worker(tid: str, req: DownloadRequest, url: str):
    try:
        folder = safe_download_folder(req.folder)
        def hook(d):
            status = d.get('status')
            if status=='downloading':
                total = d.get('total_bytes') or d.get('total_bytes_estimate') or 0
                got = d.get('downloaded_bytes') or 0
                store_task(tid,status='downloading',progress=round(100*got/total,1) if total else 0,
                           downloaded=got,total=total,speed=d.get('speed'),eta=d.get('eta'))
            elif status=='finished':
                store_task(tid,status='processing',progress=100)
        ffmpeg_found = shutil.which('ffmpeg') is not None
        if req.kind=='audio' and not ffmpeg_found:
            raise RuntimeError('FFmpeg is required for audio conversion')
        if req.kind=='video' and not ffmpeg_found:
            raise RuntimeError('FFmpeg is required to merge high-quality video and audio')
        if req.kind=='audio':
            fmt = 'bestaudio/best'
        elif req.format_id != 'best':
            # Format IDs come from inspected metadata; yt-dlp validates availability.
            if not all(c.isalnum() or c in '._-' for c in req.format_id) or len(req.format_id)>80:
                raise RuntimeError('Invalid format selection')
            fmt = f'{req.format_id}+bestaudio/best'
        else:
            fmt = f'bestvideo[height<={req.quality}]+bestaudio/best[height<={req.quality}]/best'
        opts = {
            'format':fmt, 'paths':{'home':str(folder)},
            'outtmpl':'%(title).160B [%(id)s].%(ext)s',
            'restrictfilenames':False, 'windowsfilenames':True,
            'progress_hooks':[hook], 'noplaylist':not req.playlist,
            'ignoreerrors':True if req.playlist else False,
            'continuedl':True,'retries':8,'fragment_retries':8,
            'concurrent_fragment_downloads':3,
            'merge_output_format':'mp4' if req.kind=='video' else None,
            'overwrites':False,
            'postprocessors':([{'key':'FFmpegExtractAudio','preferredcodec':req.audio_format,
                                'preferredquality':'320'}] if req.kind=='audio' else []),
            'quiet':True,'no_warnings':True,
        }
        if req.playlist and req.selected_entries:
            # yt-dlp playlist_items is 1-based indexes, never arbitrary extractor URLs.
            indexes = [int(x) for x in req.selected_entries if x.isdigit() and 1<=int(x)<=3000]
            if not indexes:
                raise RuntimeError('No valid playlist entries selected')
            opts['playlist_items'] = ','.join(map(str, sorted(set(indexes))))
        with yt_dlp.YoutubeDL(opts) as ydl:
            result = ydl.extract_info(url, download=True)
        if not result:
            raise RuntimeError('No downloadable media was returned')
        title = result.get('title') or 'Download'
        with sqlite3.connect(DB) as db:
            db.execute('INSERT INTO history VALUES (?,?,?,?,?)',
                       (tid,title,str(folder),req.kind,datetime.now(timezone.utc).isoformat()))
        store_task(tid,status='completed',progress=100,title=title)
    except Exception as ex:
        store_task(tid,status='failed',error=str(ex)[:450])


@app.post('/api/download')
def download(req: DownloadRequest):
    ydl_required()
    try:
        url = parse_youtube_url(req.url)
    except ValueError as ex:
        raise HTTPException(400,str(ex))
    tid = uuid.uuid4().hex
    with TASK_LOCK:
        if sum(t['status'] not in ('completed','failed') for t in TASKS.values())>=3:
            raise HTTPException(429,'Three downloads already in progress')
        TASKS[tid]={'id':tid,'status':'queued','progress':0,'title':'Preparing download',
                    'downloaded':0,'total':0,'speed':None,'eta':None,'error':None}
    threading.Thread(target=download_worker,args=(tid,req,url),daemon=True).start()
    return {'id':tid}


@app.get('/api/tasks')
def tasks():
    with TASK_LOCK:
        return list(TASKS.values())[::-1][:100]


@app.get('/api/history')
def history():
    with sqlite3.connect(DB) as db:
        db.row_factory=sqlite3.Row
        return [dict(row) for row in db.execute('SELECT * FROM history ORDER BY created_at DESC LIMIT 200')]


@app.get('/api/library')
def library(folder: str = str(DEFAULT_DOWNLOADS)):
    p=Path(folder).expanduser().resolve()
    # Only show files inside the chosen media directory, do not serve raw files over HTTP.
    if not p.is_dir(): return []
    extensions={'.mp4','.mkv','.webm','.mp3','.m4a','.flac','.wav','.ogg','.opus','.mov'}
    found=[]
    for f in sorted(p.iterdir(), key=lambda x:x.stat().st_mtime, reverse=True):
        if not f.is_file() or f.is_symlink() or f.suffix.lower() not in extensions:
            continue
        f=f.resolve()
        token=hmac.new(MEDIA_SECRET, str(f).encode(), hashlib.sha256).hexdigest()
        MEDIA_MAP[token]=f
        found.append({'id': token,'name':f.name,'path':str(f),'size':f.stat().st_size,
                      'size_label':display_size(f.stat().st_size),'media_url':f'/api/media/{token}'})
        if len(found)>=300:break
    return found


@app.get('/api/media/{token}')
def play_media(token: str):
    if len(token)!=64 or any(x not in '0123456789abcdef' for x in token):
        raise HTTPException(404,'Media not found')
    f=MEDIA_MAP.get(token)
    if not f or not f.is_file() or f.is_symlink():
        raise HTTPException(404,'Media not found')
    mime=mimetypes.guess_type(f.name)[0] or 'application/octet-stream'
    return FileResponse(f,media_type=mime,filename=None)


if WEB_DIR.is_dir():
    app.mount('/',StaticFiles(directory=WEB_DIR, html=True),name='web')
