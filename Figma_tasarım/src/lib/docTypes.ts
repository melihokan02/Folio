export type DocKind = "pdf" | "slides" | "doc" | "sheet" | "image" | "file";
export type FigureKey = "riemann" | "integral" | "stack" | "queue" | "complexity" | "arch";

export type DocBlock =
  | { t: "h1" | "h2" | "p" | "bullet"; text: string }
  | { t: "formula"; text: string; label?: string }
  | { t: "callout"; text: string; label: string; tone: string }
  | { t: "figure"; figure: FigureKey; caption?: string }
  | { t: "image"; src: string; caption?: string }
  | { t: "table"; rows: string[][]; caption?: string };

/** A paginated page. `image` is a rendered snapshot (real PDFs). */
export type DocPage = { blocks: DocBlock[]; image?: string };
export type DocSlide = {
  title: string;
  bullets: string[];
  figure?: FigureKey;
  image?: string;
  notes: string[];
  layout?: "title" | "content";
};
export type DocSheet = { name: string; rows: string[][]; summaryFrom?: number };

export type ImportedDoc = {
  id: string;
  name: string;
  ext: string;
  kind: DocKind;
  size: number;
  modified?: string;
  sample?: boolean;
  pages?: DocPage[];
  slides?: DocSlide[];
  sheets?: DocSheet[];
  image?: { src: string; w: number; h: number };
  /** Object URL of the original file (native fallback viewer). */
  fileUrl?: string;
  /** Parser remark shown to the user, e.g. partial extraction. */
  remark?: string;
};

export const KIND_META: Record<DocKind, { label: string; color: string; ink: string }> = {
  pdf: { label: "PDF", color: "var(--accent)", ink: "var(--accent-ink)" },
  slides: { label: "Sunum", color: "var(--ochre)", ink: "var(--amber-ink)" },
  doc: { label: "Word", color: "var(--slate)", ink: "var(--slate-ink)" },
  sheet: { label: "Tablo", color: "var(--sage)", ink: "var(--sage-ink)" },
  image: { label: "Görsel", color: "var(--slate)", ink: "var(--slate-ink)" },
  file: { label: "Dosya", color: "var(--muted)", ink: "var(--muted)" },
};

export const ACCEPT = ".pdf,.pptx,.key,.docx,.xlsx,.csv,image/*";
export const FORMAT_LIST = [
  ".pdf",
  ".pptx",
  ".key",
  ".docx",
  ".xlsx",
  ".csv",
  ".png",
  ".jpg",
  ".webp",
];

export function kindFromExt(ext: string): DocKind {
  const e = ext.toLowerCase();
  if (e === "pdf") return "pdf";
  if (e === "pptx" || e === "key" || e === "ppt") return "slides";
  if (e === "docx" || e === "doc") return "doc";
  if (e === "xlsx" || e === "xls" || e === "csv") return "sheet";
  if (["png", "jpg", "jpeg", "webp", "gif", "heic", "avif"].includes(e)) return "image";
  return "file";
}

export const extOf = (name: string) =>
  name.includes(".") ? name.split(".").pop()!.toLowerCase() : "";
export const baseName = (name: string) => name.replace(/\.[^.]+$/, "").replace(/_/g, " ");

export function fmtSize(b: number) {
  if (b < 1024) return `${b} B`;
  if (b < 1024 * 1024) return `${Math.round(b / 1024)} KB`;
  return `${(b / 1024 / 1024).toFixed(1).replace(".", ",")} MB`;
}

export function docCount(doc: ImportedDoc) {
  if (doc.slides) return `${doc.slides.length} slayt`;
  if (doc.sheets) return `${doc.sheets.length} sayfa · ${doc.sheets[0]?.rows.length ?? 0} satır`;
  if (doc.image) return `${doc.image.w}×${doc.image.h}`;
  if (doc.pages) return `${doc.pages.length} sayfa`;
  return "önizleme yok";
}
