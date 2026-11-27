"""Extract the stored Figma MCP OAuth token from Cursor's state database.

The value is stored as an encrypted Buffer; Cursor keeps the key in
`cursor.storage.authTokenEncryptionAtRest`, so the token cannot be read
directly. This script only reports what is recoverable.
"""
import base64
import json
import os
import sqlite3

DB = os.path.join(os.environ["APPDATA"], "Cursor", "User", "globalStorage", "state.vscdb")

conn = sqlite3.connect(DB)
rows = dict(conn.execute("SELECT key, value FROM ItemTable"))

raw = rows.get(
    'secret://{"extensionId":"anysphere.cursor-mcp","key":"[user-Figma] mcp_tokens"}')
if raw is None:
    print("no figma token entry")
    raise SystemExit(1)

data = json.loads(raw)
blob = base64.b64decode(data["data"]) if isinstance(data.get("data"), str) \
    else bytes(data["data"])
print("blob length:", len(blob))
print("first bytes:", blob[:40])

# The plaintext token is often visible as an ASCII JSON fragment inside the
# encrypted envelope when the value is not actually encrypted.
text = blob.decode("utf-8", "replace")
print("\nprintable runs:")
current = ""
for ch in text:
    if ch.isprintable():
        current += ch
    else:
        if len(current) > 12:
            print("  ", current[:300])
        current = ""
if len(current) > 12:
    print("  ", current[:300])
