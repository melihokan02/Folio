import { uid, type NoteBlock } from "../store";
import { baseName, type DocBlock, type ImportedDoc } from "./docTypes";

export type ConvertStats = {
  text: number;
  formula: number;
  visual: number;
  table: number;
  slide: number;
};

function fromDocBlock(b: DocBlock): NoteBlock {
  const base = { id: uid(), text: "" };
  switch (b.t) {
    case "h1":
    case "h2":
      return { ...base, type: "h2", text: b.text };
    case "p":
      return { ...base, type: "p", text: b.text };
    case "bullet":
      return { ...base, type: "bullet", text: b.text };
    case "formula":
      return { ...base, type: "formula", text: b.text, label: b.label };
    case "callout":
      return { ...base, type: "callout", text: b.text, label: b.label, tone: b.tone };
    case "figure":
      return { ...base, type: "figure", figure: b.figure, caption: b.caption };
    case "image":
      return { ...base, type: "image", src: b.src, caption: b.caption ?? "" };
    case "table":
      return { ...base, type: "table", rows: b.rows.map((r) => [...r]), caption: b.caption };
  }
}

/**
 * Converts an imported document into hybrid-note blocks. Text becomes editable blocks
 * (rendered in the user's content font); formulas, vector figures, images, slides and
 * tables become dedicated blocks so their structure survives the conversion.
 */
export function docToNote(doc: ImportedDoc): {
  title: string;
  blocks: NoteBlock[];
  stats: ConvertStats;
} {
  const blocks: NoteBlock[] = [];
  let title = "";

  if (doc.pages) {
    doc.pages.forEach((page, i) => {
      const textChars = page.blocks.reduce((a, b) => a + ("text" in b ? b.text.length : 0), 0);
      for (const b of page.blocks) {
        if (b.t === "h1" && !title) {
          title = b.text;
          continue;
        }
        blocks.push(fromDocBlock(b));
      }
      // Real PDF pages that are mostly graphics keep a sharp snapshot inside the note flow.
      if (page.image && textChars < 220)
        blocks.push({
          id: uid(),
          type: "image",
          text: "",
          src: page.image,
          caption: `Sayfa ${i + 1} · özgün görünüm`,
        });
    });
  }

  if (doc.slides) {
    title = doc.slides[0]?.title ?? "";
    doc.slides.forEach((sl, i) => {
      blocks.push({
        id: uid(),
        type: "slide",
        text: sl.title,
        items: sl.bullets,
        figure: sl.figure,
        src: sl.image,
        index: i + 1,
        label: sl.layout,
      });
      const notes = sl.notes.length ? sl.notes : [""];
      notes.forEach((n) => blocks.push({ id: uid(), type: "bullet", text: n }));
    });
  }

  if (doc.sheets) {
    doc.sheets.forEach((sh) => {
      blocks.push({ id: uid(), type: "h2", text: sh.name });
      blocks.push({
        id: uid(),
        type: "table",
        text: "",
        rows: sh.rows.map((r) => [...r]),
        caption: sh.name,
      });
    });
  }

  if (doc.image) {
    blocks.push({ id: uid(), type: "image", text: "", src: doc.image.src, caption: doc.name });
    blocks.push({ id: uid(), type: "p", text: "" });
  }

  if (!blocks.length) blocks.push({ id: uid(), type: "p", text: "" });

  const stats: ConvertStats = { text: 0, formula: 0, visual: 0, table: 0, slide: 0 };
  for (const b of blocks) {
    if (b.type === "formula") stats.formula++;
    else if (b.type === "figure" || b.type === "image") stats.visual++;
    else if (b.type === "table") stats.table++;
    else if (b.type === "slide") stats.slide++;
    else stats.text++;
  }
  return { title: title || baseName(doc.name), blocks, stats };
}
