#!/usr/bin/env python3
"""Compress-as-today, then encrypt the compressed stream at the file level.

Header (fixed 28 bytes): magic "PDENC1" | version 0x01 | algorithm 0x01 (AES-256-GCM) | 12-byte base nonce | 8-byte plaintext length.
Body: 64 KiB plaintext chunks, each sealed with AES-256-GCM under nonce = base nonce XOR counter, tag appended.
The key is shipped inside the app; this stops bulk scraping of the published files, not someone who unpacks the build.
"""
import os, struct, sys
from pathlib import Path
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

MAGIC=b"PDENC1"; VER=1; ALG=1; CHUNK=65536; HDR=28

def encrypt(src: Path, out: Path, key: bytes) -> int:
    data_len=src.stat().st_size
    nonce=os.urandom(12)
    header=MAGIC+bytes([VER,ALG])+nonce+struct.pack(">Q",data_len)
    assert len(header)==HDR, len(header)
    aes=AESGCM(key)
    with src.open("rb") as f, out.open("wb") as w:
        w.write(header); counter=0
        while True:
            block=f.read(CHUNK)
            if not block: break
            n=int.from_bytes(nonce,"big") ^ counter
            w.write(aes.encrypt(n.to_bytes(12,"big"), block, None)); counter+=1
    return out.stat().st_size

def decrypt(src: Path, out: Path, key: bytes) -> int:
    raw=src.read_bytes()
    assert raw[:6]==MAGIC and raw[6]==VER and raw[7]==ALG
    nonce=raw[8:20]; data_len=struct.unpack(">Q",raw[20:28])[0]
    aes=AESGCM(key); body=raw[HDR:]; pos=0; counter=0; written=0
    with out.open("wb") as w:
        while pos < len(body):
            take=min(CHUNK+16, len(body)-pos)
            n=(int.from_bytes(nonce,"big") ^ counter).to_bytes(12,"big")
            block=aes.decrypt(n, body[pos:pos+take], None); pos+=take; counter+=1
            w.write(block); written+=len(block)
    assert written==data_len, (written,data_len)
    return written

if __name__=="__main__":
    mode, src, out, keyhex = sys.argv[1], Path(sys.argv[2]), Path(sys.argv[3]), sys.argv[4]
    key=bytes.fromhex(keyhex)
    if mode=="enc": print(encrypt(src,out,key))
    else: print(decrypt(src,out,key))
