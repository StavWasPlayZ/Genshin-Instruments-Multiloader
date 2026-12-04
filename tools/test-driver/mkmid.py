#!/usr/bin/env python3
"""mkmid.py out.mid "60:200:300 64:0:300 ..." [channel]
Each token note:gap_ms:len_ms - note-on after gap_ms (from the previous note-on), held len_ms. Velocity 100."""
import struct, sys
out, spec = sys.argv[1], sys.argv[2]
ch = int(sys.argv[3]) if len(sys.argv) > 3 else 0
PPQ = 480  # 120 bpm -> 1 tick = 500000/480 us ~ 1.0417 ms
ms = lambda t: int(round(t * PPQ / 500))
evs, t = [], 0
for tok in spec.split():
    n, gap, ln = (int(x) for x in tok.split(':'))
    t += ms(gap)
    evs.append((t, 0x90 | ch, n, 100))
    evs.append((t + ms(ln), 0x80 | ch, n, 0))
evs.sort(key=lambda e: (e[0], e[1] & 0xF0 == 0x90))
def vlq(v):
    b = [v & 0x7F]; v >>= 7
    while v: b.insert(0, (v & 0x7F) | 0x80); v >>= 7
    return bytes(b)
trk, last = b'', 0
for tt, st, n, v in evs:
    trk += vlq(tt - last) + bytes([st, n, v]); last = tt
trk += b'\x00\xff\x2f\x00'
open(out, 'wb').write(b'MThd' + struct.pack('>IHHH', 6, 0, 1, PPQ) + b'MTrk' + struct.pack('>I', len(trk)) + trk)
