// Reading an APK's own facts inside a Worker: no Java, no external tools.
//
// The panel must not take the publisher's word for what a file is, so the same two facts the build
// proves before a release - the version code in AndroidManifest.xml and whether the file is signed -
// are read straight out of the uploaded bytes. A zip central directory locates the two entries, the
// manifest is inflated with DecompressionStream, and the binary XML inside it is walked just far
// enough to reach the manifest element's versionCode and versionName.

const u16 = (b, o) => b[o] | (b[o + 1] << 8);
const u32 = (b, o) => (b[o] | (b[o + 1] << 8) | (b[o + 2] << 16) | (b[o + 3] << 24)) >>> 0;

/** End of central directory -> { count, cdOffset }. */
function eocd(b) {
  const min = Math.max(0, b.length - 66000);
  for (let i = b.length - 22; i >= min; i--) {
    if (b[i] === 0x50 && b[i + 1] === 0x4b && b[i + 2] === 0x05 && b[i + 3] === 0x06) {
      return { count: u16(b, i + 10), cdOffset: u32(b, i + 16) };
    }
  }
  return null;
}

/** Every entry in the central directory: name, method, compressed size, local header offset. */
function entries(b) {
  const end = eocd(b);
  if (!end) throw new Error('not_a_zip');
  const out = [];
  let p = end.cdOffset;
  const decoder = new TextDecoder();
  for (let i = 0; i < end.count; i++) {
    if (u32(b, p) !== 0x02014b50) throw new Error('bad_central_directory');
    const method = u16(b, p + 10);
    const compSize = u32(b, p + 20);
    const nameLen = u16(b, p + 28);
    const extraLen = u16(b, p + 30);
    const commentLen = u16(b, p + 32);
    const localOffset = u32(b, p + 42);
    const name = decoder.decode(b.subarray(p + 46, p + 46 + nameLen));
    out.push({ name, method, compSize, localOffset });
    p += 46 + nameLen + extraLen + commentLen;
  }
  return out;
}

/** The bytes of one entry, inflated if it was deflated. */
async function read(b, entry) {
  const p = entry.localOffset;
  if (u32(b, p) !== 0x04034b50) throw new Error('bad_local_header');
  const nameLen = u16(b, p + 26);
  const extraLen = u16(b, p + 28);
  const start = p + 30 + nameLen + extraLen;
  const raw = b.subarray(start, start + entry.compSize);
  if (entry.method === 0) return raw;
  if (entry.method !== 8) throw new Error('unsupported_compression_' + entry.method);
  const stream = new Blob([raw]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
  return new Uint8Array(await new Response(stream).arrayBuffer());
}

/** The string pool of a binary XML chunk. */
function stringPool(b, off) {
  const count = u32(b, off + 8);
  const flags = u32(b, off + 16);
  const stringsStart = u32(b, off + 20);
  const utf8 = (flags & 0x100) !== 0;
  const decoder = new TextDecoder();
  const utf16 = new TextDecoder('utf-16le');
  const strings = new Array(count);
  for (let i = 0; i < count; i++) {
    let p = off + stringsStart + u32(b, off + 28 + i * 4);
    if (utf8) {
      // u16-ish length in UTF-16 units, then a UTF-8 byte length, each 1 or 2 bytes.
      let n = b[p++];
      if (n & 0x80) p++;
      let len = b[p++];
      if (len & 0x80) len = ((len & 0x7f) << 8) | b[p++];
      strings[i] = decoder.decode(b.subarray(p, p + len));
    } else {
      let len = u16(b, p);
      p += 2;
      if (len & 0x8000) {
        len = ((len & 0x7fff) << 16) | u16(b, p);
        p += 2;
      }
      strings[i] = utf16.decode(b.subarray(p, p + len * 2));
    }
  }
  return strings;
}

/** versionCode and versionName out of a binary AndroidManifest.xml. */
export function manifestVersions(xml) {
  if (u16(xml, 0) !== 0x0003) throw new Error('not_binary_xml');
  let off = u16(xml, 2);
  let strings = null;
  let resIds = null;
  while (off + 8 <= xml.length) {
    const type = u16(xml, off);
    const headerSize = u16(xml, off + 2);
    const size = u32(xml, off + 4);
    if (!size) break;
    if (type === 0x0001) strings = stringPool(xml, off);
    else if (type === 0x0180) {
      resIds = [];
      const n = (size - headerSize) / 4;
      for (let i = 0; i < n; i++) resIds.push(u32(xml, off + headerSize + i * 4));
    } else if (type === 0x0102) {
      const name = strings ? strings[u32(xml, off + 20)] : null;
      if (name === 'manifest') {
        // attributeStart is measured from the start of the element's own attribute block,
        // which begins 16 bytes into the chunk (after type/size/lineNumber/comment/ns/name).
        const attrStart = u16(xml, off + 24) + 16;
        const attrSize = u16(xml, off + 26);
        const attrCount = u16(xml, off + 28);
        const found = {};
        for (let i = 0; i < attrCount; i++) {
          const a = off + attrStart + i * attrSize;
          const nameIdx = u32(xml, a + 4);
          const rawIdx = u32(xml, a + 8);
          const dataType = xml[a + 15];
          const data = u32(xml, a + 16);
          const resId = resIds && nameIdx < resIds.length ? resIds[nameIdx] : 0;
          const attrName = strings ? strings[nameIdx] : null;
          const isCode = resId === 0x0101021b || attrName === 'versionCode';
          const isName = resId === 0x0101021c || attrName === 'versionName';
          if (isCode) found.versionCode = dataType === 0x03 && strings ? strings[data] : data >>> 0;
          if (isName) found.versionName = dataType === 0x03 && strings ? strings[data] : (rawIdx !== 0xffffffff && strings ? strings[rawIdx] : String(data));
        }
        if (found.versionCode == null) throw new Error('no_version_code');
        return { versionCode: Number(found.versionCode), versionName: found.versionName == null ? null : String(found.versionName) };
      }
    }
    off += size;
  }
  throw new Error('no_manifest_element');
}

/**
 * Everything the panel shows about an uploaded APK: the versions it declares, its size and sha256,
 * and how it is signed. Throws rather than guessing when the file is not a signed APK.
 */
export async function inspectApk(buffer) {
  const b = new Uint8Array(buffer);
  const list = entries(b);
  const manifest = list.find((e) => e.name === 'AndroidManifest.xml');
  if (!manifest) throw new Error('no_manifest');
  const { versionCode, versionName } = manifestVersions(await read(b, manifest));

  // v1 lives in META-INF as a PKCS#7 block; v2/v3 put an APK Signing Block right before the central
  // directory. Either proves the file was signed; the panel says which one it found.
  const v1 = list.some((e) => /^META-INF\/[^/]+\.(RSA|DSA|EC)$/i.test(e.name));
  const end = eocd(b);
  const magic = 'APK Sig Block 42';
  let v2 = false;
  if (end) {
    const at = end.cdOffset - 16;
    if (at > 0) {
      let ok = true;
      for (let i = 0; i < magic.length; i++) if (b[at + i] !== magic.charCodeAt(i)) { ok = false; break; }
      v2 = ok;
    }
  }
  if (!v1 && !v2) throw new Error('not_signed');

  const digest = await crypto.subtle.digest('SHA-256', b);
  const sha256 = [...new Uint8Array(digest)].map((x) => x.toString(16).padStart(2, '0')).join('');

  return { versionCode, versionName, size: b.length, sha256, v1, v2 };
}
