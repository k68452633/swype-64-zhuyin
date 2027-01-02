"""Port two legacy CRT stubs to position-independent ARM/Thumb calls."""
import struct, hashlib
from pathlib import Path
p=Path('lib/armeabi/libSwypeCore.so')
b=bytearray((Path('base')/p).read_bytes())
assert hashlib.sha256(b).hexdigest()=='2b9983ec5f72bcac470b187ab2db2507843301e951665019e5031abfcf876b5f'
# __cxa_finalize(&__dso_handle) via PC-relative literal then original PLT branch.
struct.pack_into('<II',b,0x70cb4,0xe59f0004,0xe08f0000)
struct.pack_into('<I',b,0x70cc0,0x4b7000-0x70cc0)
# Thumb BLX immediate to the existing ARM __cxa_atexit PLT with the same R0,R1,R2.
disp=0x70938-0x70cd0
struct.pack_into('<HH',b,0x70cce,0xf000|((disp>>12)&2047),0xe800|((disp>>1)&2046))
# Remove the two no-longer-needed relocations and update dynamic metadata.
rel=list(struct.iter_unpack('<II',b[0x25244:0x70614]))
assert [(p,i) for p,i in rel if p<0x298fe4]==[(0x70cc0,23),(0x70cd8,0x34102)]
r=[(p,i) for p,i in rel if p>=0x298fe4]
assert all(i==23 for p,i in r[:38516]) and len(r)==38520
b[0x25244:0x70614]=b''.join(struct.pack('<II',*row) for row in r)+bytes(16)
dyn=0x4b6af4
entries=[(tag,{18:len(r)*8,0x6ffffffa:38516}.get(tag,val)) for tag,val in struct.iter_unpack('<II',b[dyn:dyn+0x108]) if tag!=22]
b[dyn:dyn+0x108]=b''.join(struct.pack('<II',*row) for row in entries)+bytes(8)
struct.pack_into('<I',b,0x60c6a4+4*40+20,len(r)*8)
(Path('src')/p).write_bytes(b)
