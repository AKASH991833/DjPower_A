"""Launch the local application with an embedded server and optional desktop window."""
import argparse
import socket
import threading
import time
import webbrowser
import uvicorn
from app.server import app as application


def main():
    p = argparse.ArgumentParser(description='DjPower_A downloader and local media library')
    p.add_argument('--host', default='127.0.0.1')
    p.add_argument('--port', type=int, default=8765)
    p.add_argument('--no-browser', action='store_true')
    args=p.parse_args()
    if args.host not in ('127.0.0.1','localhost'):
        p.error('Remote binding disabled for security. Run on the device itself.')
    if not args.no_browser:
        def opener():
            for _ in range(50):
                try:
                    with socket.create_connection(('127.0.0.1',args.port),timeout=.2):
                        webbrowser.open(f'http://127.0.0.1:{args.port}')
                        return
                except OSError:
                    time.sleep(.1)
        threading.Thread(target=opener,daemon=True).start()
    uvicorn.run(application, host='127.0.0.1', port=args.port, log_level='warning', loop='asyncio', http='h11', ws='none', lifespan='on')

if __name__=='__main__':
    main()
