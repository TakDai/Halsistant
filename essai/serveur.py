import http.server, ssl, sys
PAGE = b"""<!doctype html><meta name=viewport content='width=device-width'><body style='background:#0e0e10;color:#f4f4f5;font:28px sans-serif;padding:20px'>
<h1>Faux panneau</h1><p id=h></p><p id=d>rien dit</p><p id=v></p><p style='font-size:14px' id=u></p>
<script>const m=()=>{h.textContent='ecran '+(location.hash||'#jour');if(location.hash=='#projets')location.href='https://example.com/'};m();onhashchange=m;
window.dicter=(t)=>{d.textContent='dit : '+t};window.retour=()=>{if(location.hash&&location.hash!='#jour'){location.hash='jour';return true}return false};
u.textContent=navigator.userAgent;document.onvisibilitychange=()=>{v.textContent+=document.hidden?' cachee':' vue'}</script>"""
class H(http.server.BaseHTTPRequestHandler):
    def do_GET(s):
        s.send_response(200); s.send_header('Content-Type','text/html'); s.end_headers(); s.wfile.write(PAGE)
c = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER); c.load_cert_chain('essai/s.pem','essai/s.key')
s = http.server.ThreadingHTTPServer(('0.0.0.0',8443),H); s.socket = c.wrap_socket(s.socket, server_side=True); s.serve_forever()
