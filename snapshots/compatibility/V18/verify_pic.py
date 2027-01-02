from unicorn import Uc,UC_ARCH_ARM,UC_MODE_ARM
from unicorn.arm_const import *
from pathlib import Path
from struct import pack,unpack_from,iter_unpack
for base in (0x100000,0x12340000,0x70500000):
 for thumb in (0,1):
  results=[]
  for folder in ['base','src']:
   b=bytearray(Path(folder+'/lib/armeabi/libSwypeCore.so').read_bytes())
   u=Uc(UC_ARCH_ARM,UC_MODE_ARM)
   u.mem_map(base,0x700000)
   put=lambda a,x: u.mem_write(base+a,pack('<I',x))
   u.mem_write(base,bytes(b))
   relsz=dict(iter_unpack('<II',b[0x4b6af4:0x4b6bfc]))[18]
   for addr,kind in iter_unpack('<II',b[0x25244:0x25244+relsz]):
    if folder=='src':assert addr>=0x298fe4
    if kind==23:put(addr,base+unpack_from('<I',b,addr)[0])
    if kind==0x34102:put(addr,base+0x690100)
   put(0x4b6c38,base+0x690000);put(0x4b6c58,base+0x690100)
   u.reg_write(UC_ARM_REG_R0,0x100);u.reg_write(UC_ARM_REG_SP,base+0x680000);u.reg_write(UC_ARM_REG_LR,base+0x690200)
   target=base+0x690000+thumb*256
   u.emu_start(base+(0x70cc5 if thumb else 0x70cb4),target,count=30)
   assert u.reg_read(UC_ARM_REG_PC)==target
   results.append(tuple(u.reg_read(reg) for reg in [UC_ARM_REG_R0,UC_ARM_REG_R1,UC_ARM_REG_R2,UC_ARM_REG_SP,UC_ARM_REG_LR]))
   u.mem_write(target,bytes.fromhex("1eff2fe1"))
   u.emu_start(target,base+0x690200,count=6)
   assert u.reg_read(UC_ARM_REG_SP)==base+0x680000 and u.reg_read(UC_ARM_REG_PC)==base+0x690200
  assert results[0]==results[1],results
  print(hex(base),thumb, list(map(hex,results[1])))
