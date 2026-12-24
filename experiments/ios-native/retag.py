#!/usr/bin/env python3
"""Setzt in Kopien statischer macOS-Bibliotheken (ar mit Mach-O) die Plattform von LC_BUILD_VERSION.

Inoffiziell: der Maschinencode bleibt der fuer macOS uebersetzte, nur das Etikett aendert sich.
Aufruf: retag.py <ios|ios-simulator> <minos> <quelle.a> <ziel.a>
"""
import struct
import sys

PLATFORMS = {"ios": 2, "ios-simulator": 7}
MH_MAGIC_64 = 0xFEEDFACF
LC_BUILD_VERSION = 0x32


def retag_object(data, start, platform, minos):
    """Aendert ein Objekt an Ort und Stelle; liefert True, wenn LC_BUILD_VERSION vorhanden war."""
    ncmds = struct.unpack_from("<I", data, start + 16)[0]
    offset = start + 32
    for _ in range(ncmds):
        command, size = struct.unpack_from("<II", data, offset)
        if command == LC_BUILD_VERSION:
            struct.pack_into("<III", data, offset + 8, platform, minos, minos)
            return True
        offset += size
    return False


def main():
    platform = PLATFORMS[sys.argv[1]]
    major, minor = (int(part) for part in sys.argv[2].split("."))
    minos = major << 16 | minor << 8
    with open(sys.argv[3], "rb") as source:
        data = bytearray(source.read())
    if data[:8] != b"!<arch>\n":
        sys.exit("kein ar-Archiv: " + sys.argv[3])
    offset, changed, untagged = 8, 0, []
    while offset < len(data):
        name = data[offset:offset + 16].decode().strip()
        size = int(data[offset + 48:offset + 58])
        body = offset + 60
        offset = body + size + (size & 1)
        if name.startswith("#1/"):
            length = int(name[3:])
            name = data[body:body + length].rstrip(b"\0").decode()
            body += length
        if name.startswith("__.SYMDEF"):
            continue
        if struct.unpack_from("<I", data, body)[0] != MH_MAGIC_64:
            sys.exit("kein 64-Bit-Mach-O: " + name)
        if retag_object(data, body, platform, minos):
            changed += 1
        else:
            untagged.append(name)
    with open(sys.argv[4], "wb") as target:
        target.write(data)
    print(f"{sys.argv[4].rsplit('/', 1)[-1]}: {changed} umetikettiert, ohne Etikett: {untagged}")


if __name__ == "__main__":
    main()
