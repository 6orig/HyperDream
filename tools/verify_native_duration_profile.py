#!/usr/bin/env python3
"""Local-only static admission + ARM64 updater emulation. Never executes the library natively.
Usage: python verify_native_duration_profile.py /private/path/libapp_launcher.so
Requires: pyelftools, unicorn. Proprietary binary is NOT included or uploaded to CI.
The emulation stubs platform calls; this is not evidence of real device hook delivery/effects.
"""
import hashlib
import struct
import sys
from elftools.elf.elffile import ELFFile
from unicorn import Uc, UC_ARCH_ARM64, UC_MODE_ARM, UC_HOOK_CODE
from unicorn.arm64_const import UC_ARM64_REG_PC, UC_ARM64_REG_SP, UC_ARM64_REG_LR, UC_ARM64_REG_X0, UC_ARM64_REG_X19

START = 0x7B3E40
PROFILES = {
    (0, 0x4EDCF8, 4): '98bc15ac58ff9a86b184ade18ffae07810f315ee8979ee359b0713e67c577378',
    (0x4F1D00, 0x916CD0, 5): 'af0a8f98148adb237edd8267acb27c83e7681df002d2b6d26955d1a38e734cb1',
}
raw = open(sys.argv[1], 'rb').read()
assert hashlib.sha256(raw).hexdigest() == 'df847e90cb030800d33c0a974ec23a721883ec682844194bccc2f3b9631269b0', 'Different source file'
with open(sys.argv[1], 'rb') as stream:
    elf = ELFFile(stream)
    assert elf['e_machine'] == 'EM_AARCH64' and elf['e_type'] == 'ET_DYN'
    segments = [dict(p=s.header, data=s.data()) for s in elf.iter_segments() if s['p_type'] == 'PT_LOAD']
for key, digest in PROFILES.items():
    found = [s for s in segments if (s['p']['p_vaddr'], s['p']['p_filesz'], s['p']['p_flags']) == key]
    assert len(found) == 1 and hashlib.sha256(found[0]['data']).hexdigest() == digest
print('PASS: file identity, both immutable segment SHA256 values, ARM64 shared-object header')

for value in (0.0, 0.5, 0.75, 1.0, 1.5):
    uc = Uc(UC_ARCH_ARM64, UC_MODE_ARM)
    uc.mem_map(0, 0x1000000)
    for s in segments:
        uc.mem_write(s['p']['p_vaddr'], s['data'])
    uc.mem_map(0x40000000, 0x20000)
    uc.mem_map(0x50000000, 0x40000)
    self_ptr, string_ptr, settings_ptr = 0x50010000, 0x50020000, 0x50030000
    uc.mem_write(0xF27BE0, bytes(4))  # settings singleton already initialized
    uc.mem_write(0xF2FBB0, bytes(8))  # logging disabled
    uc.mem_write(string_ptr, b'0.5')
    uc.reg_write(UC_ARM64_REG_SP, 0x40010000)
    uc.reg_write(UC_ARM64_REG_LR, 0x40000000)
    uc.reg_write(UC_ARM64_REG_X0, self_ptr)
    uc.reg_write(UC_ARM64_REG_X19, 0x12345678)

    def instruction(cpu, address, size, _):
        if START <= address < START + 352:
            return
        if address == 0x40000000:
            cpu.emu_stop()
            return
        if address == 0xE01580:  # settings singleton
            cpu.reg_write(UC_ARM64_REG_X0, settings_ptr)
        elif address == 0xBABC24:  # return a synthetic valid settings string
            result_ptr = cpu.reg_read(UC_ARM64_REG_X0)
            cpu.mem_write(result_ptr, struct.pack('<QQQ', 8, string_ptr, 3))
        elif address == 0xA39A30:  # parse f32 result: success tag in low word
            bits, = struct.unpack('<I', struct.pack('<f', value))
            cpu.reg_write(UC_ARM64_REG_X0, bits << 32)
        elif address in (0xAADB30, 0xE01590):  # release temporary string / settings guard
            pass
        elif address == 0x6CC944:  # optional OEM speed feature off
            cpu.reg_write(UC_ARM64_REG_X0, 0)
        else:
            raise AssertionError(f'Unexpected execution target {address:#x}')
        cpu.reg_write(UC_ARM64_REG_PC, cpu.reg_read(UC_ARM64_REG_LR))

    uc.hook_add(UC_HOOK_CODE, instruction)
    uc.emu_start(START, 0x40000004, count=2000)
    assert uc.reg_read(UC_ARM64_REG_PC) == 0x40000000, 'Did not return normally'
    result, = struct.unpack('<f', uc.mem_read(self_ptr + 16, 4))
    assert result == min(value, 1.0), (value, result)
    assert uc.reg_read(UC_ARM64_REG_X19) == 0x12345678, 'x19 not preserved'
    assert uc.reg_read(UC_ARM64_REG_SP) == 0x40010000, 'stack not restored'
    print(f'PASS: native updater x0=self, field+16={result}, SP and x19 restored (stub input {value})')
print('Not tested: real settings service, detour backend, Zygisk companion or visible launcher behavior.')
