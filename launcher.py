"""Windows launcher with persistent startup diagnostics."""
from pathlib import Path
import os
import sys
import traceback

def run():
    home = Path(sys.executable).resolve().parent if getattr(sys, 'frozen', False) else Path(__file__).resolve().parent
    os.environ['PATH'] = str(home) + os.pathsep + os.environ.get('PATH', '')
    from app.__main__ import main
    main()

if __name__ == '__main__':
    try:
        run()
    except Exception:
        message = traceback.format_exc()
        try:
            log_dir = Path(os.environ.get('LOCALAPPDATA', str(Path.home()))) / 'DjPower_A'
            log_dir.mkdir(parents=True, exist_ok=True)
            log = log_dir / 'startup.log'
            log.write_text(message, encoding='utf-8')
            message += '\nStartup log: ' + str(log)
        except OSError:
            pass
        print(message, file=sys.stderr)
        if sys.platform == 'win32' and '--no-browser' not in sys.argv:
            import ctypes
            ctypes.windll.user32.MessageBoxW(None, message[-3000:], 'DjPower_A startup error', 0x10)
        sys.exit(1)
