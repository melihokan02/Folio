import { readZip, toDataUrl, type ZipArchive } from "./zip";
import {
  extOf,
  kindFromExt,
  type DocBlock,
  type DocPage,
  type DocSheet,
  type DocSlide,
  type ImportedDoc,
} from "./docTypes";

const id = () => Math.random().toString(36).slice(2, 10);
const xml = (s: string) => new DOMParser().parseFromString(s, "application/xml");
const byTag = (root: Element | Document, local: string) =>
  Array.from(root.getElementsByTagName("*")).filter((e) => e.localName === local);
const resolvePath = (base: string, target: string) => {
  const parts = base.split("/").slice(0, -1);
  for (const seg of target.split("/")) {
    if (seg === "..") parts.pop();
    else if (seg !== ".") parts.push(seg);
  }
  return parts.join("/");
};

async function rels(zip: ZipArchive, path: string) {
  const dir = path.split("/").slice(0, -1).join("/");
  const file = path.split("/").pop();
  const txt = await zip.text(`${dir}/_rels/${file}.rels`);
  const map = new Map<string, { target: string; type: string }>();
  if (!txt) return map;
  for (const r of byTag(xml(txt), "Relationship"))
    map.set(r.getAttribute("Id")!, {
      target: resolvePath(path, r.getAttribute("Target") ?? ""),
      type: r.getAttribute("Type") ?? "",
    });
  return map;
}

const chunk = <T>(arr: T[], n: number) =>
  arr.length
    ? Array.from({ length: Math.ceil(arr.length / n) }, (_, i) => arr.slice(i * n, i * n + n))
    : [[]];

/* ---------- DOCX ---------- */

async function parseDocx(zip: ZipArchive): Promise<DocPage[]> {
  const path = "word/document.xml";
  const src = await zip.text(path);
  if (!src) throw new Error("document.xml yok");
  const doc = xml(src);
  const relMap = await rels(zip, path);
  const body = byTag(doc, "body")[0];
  const pages: DocBlock[][] = [[]];
  let sawTitle = false;
  for (const node of Array.from(body?.children ?? [])) {
    const cur = pages[pages.length - 1];
    if (node.localName === "tbl") {
      const rows = byTag(node, "tr").map((tr) =>
        byTag(tr, "tc").map((tc) =>
          byTag(tc, "t")
            .map((t) => t.textContent)
            .join("")
            .trim(),
        ),
      );
      if (rows.length) cur.push({ t: "table", rows });
      continue;
    }
    if (node.localName !== "p") continue;
    if (byTag(node, "br").some((b) => b.getAttribute("w:type") === "page")) pages.push([]);
    for (const blip of byTag(node, "blip")) {
      const target = relMap.get(blip.getAttribute("r:embed") ?? "")?.target;
      const bytes = target ? await zip.bytes(target) : null;
      if (bytes && target)
        pages[pages.length - 1].push({ t: "image", src: await toDataUrl(bytes, target) });
    }
    const text = byTag(node, "t")
      .map((t) => t.textContent)
      .join("")
      .trim();
    if (!text) continue;
    const style = byTag(node, "pStyle")[0]?.getAttribute("w:val") ?? "";
    const list = byTag(node, "numPr").length > 0 || /List/i.test(style);
    const target = pages[pages.length - 1];
    if (
      /^(Title|Heading1|Başlık1)$/i.test(style) ||
      (/^Heading/i.test(style) && !sawTitle && style.endsWith("1"))
    ) {
      target.push({ t: sawTitle ? "h2" : "h1", text });
      sawTitle = true;
    } else if (/^(Heading|Başlık)\d/i.test(style) || /^Subtitle$/i.test(style))
      target.push({ t: "h2", text });
    else if (list) target.push({ t: "bullet", text });
    else target.push({ t: "p", text });
  }
  // Documents without explicit page breaks are paginated by length.
  const flat = pages.filter((p) => p.length);
  const paged = flat.length > 1 ? flat : chunk(flat[0] ?? [], 14);
  return paged.map((blocks) => ({ blocks }));
}

/* ---------- PPTX ---------- */

async function parsePptx(zip: ZipArchive): Promise<DocSlide[]> {
  const slidePaths = zip.names
    .filter((n) => /^ppt\/slides\/slide\d+\.xml$/.test(n))
    .sort((a, b) => Number(a.match(/\d+/g)!.pop()) - Number(b.match(/\d+/g)!.pop()));
  const slides: DocSlide[] = [];
  for (const path of slidePaths) {
    const doc = xml((await zip.text(path)) ?? "");
    const relMap = await rels(zip, path);
    let title = "";
    const bullets: string[] = [];
    for (const sp of byTag(doc, "sp")) {
      const ph = byTag(sp, "ph")[0]?.getAttribute("type") ?? "";
      const paras = byTag(sp, "p")
        .map((p) =>
          byTag(p, "t")
            .map((t) => t.textContent)
            .join("")
            .trim(),
        )
        .filter(Boolean);
      if (!paras.length) continue;
      if (!title && (ph === "title" || ph === "ctrTitle")) title = paras.join(" ");
      else if (ph !== "sldNum" && ph !== "dt" && ph !== "ftr") bullets.push(...paras);
    }
    if (!title && bullets.length) title = bullets.shift()!;
    let image: string | undefined;
    const blip = byTag(doc, "blip")[0];
    const imgTarget = blip && relMap.get(blip.getAttribute("r:embed") ?? "")?.target;
    if (imgTarget) {
      const bytes = await zip.bytes(imgTarget);
      if (bytes) image = await toDataUrl(bytes, imgTarget);
    }
    const notes: string[] = [];
    const notesTarget = [...relMap.values()].find((r) => r.type.endsWith("/notesSlide"))?.target;
    const notesXml = notesTarget ? await zip.text(notesTarget) : null;
    if (notesXml) {
      for (const sp of byTag(xml(notesXml), "sp")) {
        const ph = byTag(sp, "ph")[0]?.getAttribute("type") ?? "";
        if (ph === "body")
          notes.push(
            ...byTag(sp, "p")
              .map((p) =>
                byTag(p, "t")
                  .map((t) => t.textContent)
                  .join("")
                  .trim(),
              )
              .filter(Boolean),
          );
      }
    }
    slides.push({
      title: title || `Slayt ${slides.length + 1}`,
      bullets,
      image,
      notes,
      layout: slides.length === 0 && bullets.length <= 2 ? "title" : "content",
    });
  }
  return slides;
}

/* ---------- XLSX / CSV ---------- */

const colIndex = (ref: string) => {
  const letters = ref.replace(/\d+/g, "");
  let n = 0;
  for (const ch of letters) n = n * 26 + (ch.charCodeAt(0) - 64);
  return n - 1;
};
const fmtNum = (v: string) => {
  const n = Number(v);
  if (!Number.isFinite(n) || v.trim() === "") return v;
  return n.toLocaleString("tr-TR", { maximumFractionDigits: 4 });
};

async function parseXlsx(zip: ZipArchive): Promise<DocSheet[]> {
  const shared = (await zip.text("xl/sharedStrings.xml")) ?? "";
  const strings = shared
    ? byTag(xml(shared), "si").map((si) =>
        byTag(si, "t")
          .map((t) => t.textContent)
          .join(""),
      )
    : [];
  const wbPath = "xl/workbook.xml";
  const wb = xml((await zip.text(wbPath)) ?? "");
  const relMap = await rels(zip, wbPath);
  const sheets: DocSheet[] = [];
  for (const sh of byTag(wb, "sheet").slice(0, 8)) {
    const target = relMap.get(sh.getAttribute("r:id") ?? "")?.target;
    const src = target ? await zip.text(target) : null;
    if (!src) continue;
    const rows: string[][] = [];
    for (const row of byTag(xml(src), "row").slice(0, 300)) {
      const r = Number(row.getAttribute("r") ?? rows.length + 1) - 1;
      const cells: string[] = [];
      for (const c of byTag(row, "c")) {
        const ci = colIndex(c.getAttribute("r") ?? "A1");
        if (ci > 40) continue;
        const t = c.getAttribute("t");
        const v = byTag(c, "v")[0]?.textContent ?? "";
        cells[ci] =
          t === "s"
            ? (strings[Number(v)] ?? "")
            : t === "inlineStr"
              ? byTag(c, "t")
                  .map((x) => x.textContent)
                  .join("")
              : t === "b"
                ? v === "1"
                  ? "DOĞRU"
                  : "YANLIŞ"
                : t === "str"
                  ? v
                  : fmtNum(v);
      }
      rows[r] = Array.from(cells, (x) => x ?? "");
    }
    const dense = Array.from(rows, (r) => r ?? []).filter((r) => r.some((c) => c));
    const width = Math.max(1, ...dense.map((r) => r.length));
    sheets.push({
      name: sh.getAttribute("name") ?? `Sayfa ${sheets.length + 1}`,
      rows: dense.map((r) => Array.from({ length: width }, (_, i) => r[i] ?? "")),
    });
  }
  return sheets;
}

export function parseCsv(text: string): string[][] {
  const first = text.split(/\r?\n/)[0] ?? "";
  const delim = [";", "\t", ","].sort((a, b) => first.split(b).length - first.split(a).length)[0];
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = "";
  let q = false;
  for (let i = 0; i < text.length; i++) {
    const ch = text[i];
    if (q) {
      if (ch === '"' && text[i + 1] === '"') {
        cell += '"';
        i++;
      } else if (ch === '"') q = false;
      else cell += ch;
    } else if (ch === '"') q = true;
    else if (ch === delim) {
      row.push(cell.trim());
      cell = "";
    } else if (ch === "\n" || ch === "\r") {
      if (ch === "\r" && text[i + 1] === "\n") i++;
      row.push(cell.trim());
      rows.push(row);
      row = [];
      cell = "";
    } else cell += ch;
  }
  if (cell || row.length) rows.push([...row, cell.trim()]);
  const dense = rows.filter((r) => r.some((c) => c)).slice(0, 500);
  const width = Math.max(1, ...dense.map((r) => r.length));
  return dense.map((r) => Array.from({ length: width }, (_, i) => r[i] ?? ""));
}

/* ---------- PDF (pdf.js, lazy) ---------- */

async function parsePdf(buf: ArrayBuffer): Promise<DocPage[]> {
  const pdfjs = await import("pdfjs-dist");
  const { default: workerUrl } = await import("pdfjs-dist/build/pdf.worker.min.mjs?url");
  pdfjs.GlobalWorkerOptions.workerSrc = workerUrl;
  const pdf = await pdfjs.getDocument({ data: new Uint8Array(buf) }).promise;
  const pages: DocPage[] = [];
  let sawTitle = false;
  for (let i = 1; i <= Math.min(pdf.numPages, 40); i++) {
    const page = await pdf.getPage(i);
    const viewport = page.getViewport({ scale: 1.6 });
    const canvas = document.createElement("canvas");
    canvas.width = Math.ceil(viewport.width);
    canvas.height = Math.ceil(viewport.height);
    await page.render({ canvas, canvasContext: canvas.getContext("2d")!, viewport }).promise;
    const image = canvas.toDataURL("image/jpeg", 0.86);

    // Rebuild lines from positioned glyph runs, then paragraphs from vertical gaps.
    const content = await page.getTextContent();
    const lines: { y: number; h: number; text: string }[] = [];
    for (const it of content.items as { str: string; transform: number[] }[]) {
      if (!("str" in it) || !it.str.trim()) continue;
      const y = it.transform[5];
      const h = Math.hypot(it.transform[2], it.transform[3]);
      const line = lines.find((l) => Math.abs(l.y - y) < h * 0.5);
      if (line) line.text += (line.text.endsWith(" ") ? "" : " ") + it.str;
      else lines.push({ y, h, text: it.str });
    }
    lines.sort((a, b) => b.y - a.y);
    const median = lines.map((l) => l.h).sort((a, b) => a - b)[Math.floor(lines.length / 2)] ?? 10;
    const blocks: DocBlock[] = [];
    let para = "";
    let prev: (typeof lines)[number] | null = null;
    const flush = () => {
      if (para.trim())
        blocks.push({
          t: /^[•●▪\-–]\s/.test(para) ? "bullet" : "p",
          text: para.replace(/^[•●▪\-–]\s/, "").trim(),
        });
      para = "";
    };
    for (const l of lines) {
      if (l.h > median * 1.25 && l.text.length < 120) {
        flush();
        blocks.push({ t: sawTitle ? "h2" : "h1", text: l.text.trim() });
        sawTitle = true;
      } else {
        if (prev && (prev.y - l.y > l.h * 1.7 || /^[•●▪\-–]\s/.test(l.text))) flush();
        para += (para ? " " : "") + l.text.trim();
      }
      prev = l;
    }
    flush();
    pages.push({ blocks, image });
  }
  return pages;
}

/* ---------- Entry ---------- */

export async function parseFile(file: File): Promise<ImportedDoc> {
  const ext = extOf(file.name) || (file.type.startsWith("image/") ? file.type.split("/")[1] : "");
  const kind = kindFromExt(ext);
  const base: ImportedDoc = {
    id: id(),
    name: file.name,
    ext,
    kind,
    size: file.size,
    modified: new Date(file.lastModified).toLocaleDateString("tr-TR"),
    fileUrl: URL.createObjectURL(file),
  };
  const fallback = (remark: string): ImportedDoc => ({
    ...base,
    pages: [
      {
        blocks: [
          { t: "h1", text: file.name },
          { t: "p", text: remark },
        ],
      },
    ],
    remark,
  });

  try {
    if (kind === "image") {
      const src = await new Promise<string>((res, rej) => {
        const r = new FileReader();
        r.onload = () => res(r.result as string);
        r.onerror = rej;
        r.readAsDataURL(file);
      });
      const dims = await new Promise<{ w: number; h: number }>((res) => {
        const img = new Image();
        img.onload = () => res({ w: img.naturalWidth, h: img.naturalHeight });
        img.onerror = () => res({ w: 0, h: 0 });
        img.src = src;
      });
      return { ...base, image: { src, ...dims } };
    }
    if (ext === "csv") {
      const rows = parseCsv(await file.text());
      return { ...base, sheets: [{ name: file.name.replace(/\.csv$/i, ""), rows }] };
    }
    const buf = await file.arrayBuffer();
    if (kind === "pdf") {
      try {
        return { ...base, pages: await parsePdf(buf) };
      } catch {
        return fallback(
          "Bu PDF cihazda çözümlenemedi. Okuyucuda tarayıcının PDF görüntüleyicisiyle açılır.",
        );
      }
    }
    if (ext === "key") {
      const zip = readZip(buf);
      const preview = ["preview.jpg", "QuickLook/Thumbnail.jpg", "preview-web.jpg"].find((n) =>
        zip.has(n),
      );
      const bytes = preview ? await zip.bytes(preview) : null;
      if (!bytes)
        return fallback("Keynote içeriği tarayıcıda okunamıyor; dosya bilgileri aktarıldı.");
      return {
        ...base,
        slides: [
          {
            title: file.name.replace(/\.key$/i, ""),
            bullets: [],
            image: await toDataUrl(bytes, preview!),
            notes: [],
            layout: "content",
          },
        ],
        remark: "Keynote yalnızca kapak önizlemesiyle açılabildi.",
      };
    }
    if (ext === "docx") return { ...base, pages: await parseDocx(readZip(buf)) };
    if (ext === "pptx") return { ...base, slides: await parsePptx(readZip(buf)) };
    if (ext === "xlsx") return { ...base, sheets: await parseXlsx(readZip(buf)) };
    return fallback("Bu dosya türü önizlenemiyor; dosya bilgileri gösteriliyor.");
  } catch {
    return fallback("Dosya okunurken bir sorun oluştu; yalnızca dosya bilgileri aktarılabilir.");
  }
}
