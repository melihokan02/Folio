/**
 * Minimal ZIP reader for Office Open XML / Keynote containers.
 * Uses the platform DecompressionStream, so no dependency is needed.
 */
export type ZipArchive = {
  names: string[];
  has: (name: string) => boolean;
  bytes: (name: string) => Promise<Uint8Array | null>;
  text: (name: string) => Promise<string | null>;
};

async function inflateRaw(data: Uint8Array) {
  const stream = new Blob([data as BlobPart])
    .stream()
    .pipeThrough(new DecompressionStream("deflate-raw"));
  return new Uint8Array(await new Response(stream).arrayBuffer());
}

export function readZip(buf: ArrayBuffer): ZipArchive {
  const u8 = new Uint8Array(buf);
  const dv = new DataView(buf);
  let eocd = -1;
  for (let i = u8.length - 22; i >= Math.max(0, u8.length - 65557); i--) {
    if (dv.getUint32(i, true) === 0x06054b50) {
      eocd = i;
      break;
    }
  }
  if (eocd < 0) throw new Error("ZIP değil");
  const count = dv.getUint16(eocd + 10, true);
  let p = dv.getUint32(eocd + 16, true);
  const entries = new Map<string, { method: number; size: number; offset: number }>();
  const utf8 = new TextDecoder();
  for (let i = 0; i < count && dv.getUint32(p, true) === 0x02014b50; i++) {
    const method = dv.getUint16(p + 10, true);
    const size = dv.getUint32(p + 20, true);
    const nameLen = dv.getUint16(p + 28, true);
    const extraLen = dv.getUint16(p + 30, true);
    const commentLen = dv.getUint16(p + 32, true);
    const offset = dv.getUint32(p + 42, true);
    const name = utf8.decode(u8.subarray(p + 46, p + 46 + nameLen));
    entries.set(name, { method, size, offset });
    p += 46 + nameLen + extraLen + commentLen;
  }
  const bytes = async (name: string) => {
    const e = entries.get(name);
    if (!e) return null;
    const nameLen = dv.getUint16(e.offset + 26, true);
    const extraLen = dv.getUint16(e.offset + 28, true);
    const start = e.offset + 30 + nameLen + extraLen;
    const raw = u8.subarray(start, start + e.size);
    if (e.method === 0) return raw;
    if (e.method === 8) return inflateRaw(raw);
    return null;
  };
  return {
    names: [...entries.keys()],
    has: (n) => entries.has(n),
    bytes,
    text: async (n) => {
      const b = await bytes(n);
      return b ? utf8.decode(b) : null;
    },
  };
}

export function toDataUrl(bytes: Uint8Array, name: string) {
  const ext = name.split(".").pop()?.toLowerCase();
  const mime =
    ext === "png"
      ? "image/png"
      : ext === "gif"
        ? "image/gif"
        : ext === "svg"
          ? "image/svg+xml"
          : ext === "webp"
            ? "image/webp"
            : "image/jpeg";
  return new Promise<string>((resolve) => {
    const r = new FileReader();
    r.onload = () => resolve(r.result as string);
    r.readAsDataURL(new Blob([bytes as BlobPart], { type: mime }));
  });
}
