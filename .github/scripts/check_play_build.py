#!/usr/bin/env python3
"""Release guards for the Google Play build.

1. Manifest policy: the merged `play` manifest must not request permissions or
   declare components that docs/PLAY_STORE_COMPLIANCE.md rules out.
2. 16 KB pages: every bundled .so must have PT_LOAD segments aligned to 16 KB or
   more (Play requirement since 1 Nov 2025 for apps targeting Android 15+).

Usage: check_play_build.py <merged AndroidManifest.xml> <apk>
"""
import struct
import sys
import xml.etree.ElementTree as ET
import zipfile

ANDROID = "{http://schemas.android.com/apk/res/android}"

FORBIDDEN_PERMISSIONS = {
    "android.permission.SYSTEM_ALERT_WINDOW",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
    "android.permission.QUERY_ALL_PACKAGES",
    "android.permission.INTERNET",
    "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
    "android.permission.BIND_DEVICE_ADMIN",
}
FORBIDDEN_COMPONENT_PERMISSIONS = {"android.permission.BIND_VPN_SERVICE", "android.permission.BIND_DEVICE_ADMIN"}
MIN_ALIGN = 16 * 1024


def check_manifest(path: str) -> list[str]:
    errors = []
    root = ET.parse(path).getroot()
    for el in root.iter("uses-permission"):
        name = el.get(f"{ANDROID}name")
        if name in FORBIDDEN_PERMISSIONS:
            errors.append(f"forbidden permission {name}")
    for el in root.iter():
        if el.tag in ("service", "receiver") and el.get(f"{ANDROID}permission") in FORBIDDEN_COMPONENT_PERMISSIONS:
            errors.append(f"forbidden component {el.get(f'{ANDROID}name')} ({el.get(f'{ANDROID}permission')})")
        if el.tag == "service" and el.get(f"{ANDROID}foregroundServiceType"):
            errors.append(f"foreground service {el.get(f'{ANDROID}name')}")
    return errors


def load_alignments(data: bytes) -> list[int]:
    if data[:4] != b"\x7fELF":
        return []
    is64 = data[4] == 2
    endian = "<" if data[5] == 1 else ">"
    if is64:
        phoff, = struct.unpack_from(endian + "Q", data, 0x20)
        phentsize, phnum = struct.unpack_from(endian + "HH", data, 0x36)
    else:
        phoff, = struct.unpack_from(endian + "I", data, 0x1C)
        phentsize, phnum = struct.unpack_from(endian + "HH", data, 0x2A)
    aligns = []
    for i in range(phnum):
        off = phoff + i * phentsize
        p_type, = struct.unpack_from(endian + "I", data, off)
        if p_type != 1:  # PT_LOAD
            continue
        p_align, = struct.unpack_from(endian + ("Q" if is64 else "I"), data, off + (0x30 if is64 else 0x1C))
        aligns.append(p_align)
    return aligns


def check_native(apk: str) -> list[str]:
    errors = []
    with zipfile.ZipFile(apk) as z:
        for info in z.infolist():
            if not info.filename.endswith(".so"):
                continue
            abi = info.filename.split("/")[1] if info.filename.count("/") >= 2 else ""
            if abi not in ("arm64-v8a", "x86_64"):
                continue  # 16 KB pages only exist on 64-bit devices
            aligns = load_alignments(z.read(info))
            bad = [a for a in aligns if a < MIN_ALIGN]
            if bad:
                errors.append(f"{info.filename}: LOAD segment alignment {min(bad)} < {MIN_ALIGN}")
            else:
                print(f"ok  {info.filename} (align {min(aligns) if aligns else 'n/a'})")
    return errors


def main() -> int:
    manifest, apk = sys.argv[1], sys.argv[2]
    errors = check_manifest(manifest) + check_native(apk)
    for e in errors:
        print(f"::error::{e}")
    if not errors:
        print("play build guards OK")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
