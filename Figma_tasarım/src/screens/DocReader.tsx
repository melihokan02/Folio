import { useEffect, useRef, useState, type PointerEvent } from "react";
import { ChevronLeft, ChevronRight, FilePlus2, Maximize2, Minus, Plus } from "lucide-react";
import { DocBlockView, SlideCard } from "../components/DocBlocks";
import { KIND_META, fmtSize, type ImportedDoc } from "../lib/docTypes";

const ZOOMS = [0.5, 0.75, 1, 1.25, 1.5, 2, 3];

function ControlPill({ children }: { children: React.ReactNode }) {
  return (
    <div
      className="pointer-events-auto flex items-center gap-1 rounded-full border border-line bg-surface/80 p-1 shadow-float backdrop-blur-xl backdrop-saturate-150"
      role="toolbar"
    >
      {children}
    </div>
  );
}

function RoundBtn({
  label,
  onClick,
  disabled,
  children,
}: {
  label: string;
  onClick: () => void;
  disabled?: boolean;
  children: React.ReactNode;
}) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      onClick={onClick}
      disabled={disabled}
      className="grid size-9 place-items-center rounded-full text-ink transition hover:bg-sunken disabled:opacity-30"
    >
      {children}
    </button>
  );
}

function Zoom({ zoom, setZoom }: { zoom: number; setZoom: (z: number) => void }) {
  const i = ZOOMS.indexOf(zoom);
  return (
    <>
      <RoundBtn
        label="Uzaklaştır"
        onClick={() => setZoom(ZOOMS[Math.max(0, i - 1)])}
        disabled={i <= 0}
      >
        <Minus size={16} strokeWidth={1.75} />
      </RoundBtn>
      <button
        type="button"
        onClick={() => setZoom(1)}
        className="h-9 min-w-[52px] rounded-full px-1 font-mono text-[12px] tabular-nums text-ink hover:bg-sunken"
        aria-label="Yakınlaştırmayı sıfırla"
      >
        {Math.round(zoom * 100)}%
      </button>
      <RoundBtn
        label="Yakınlaştır"
        onClick={() => setZoom(ZOOMS[Math.min(ZOOMS.length - 1, i + 1)])}
        disabled={i >= ZOOMS.length - 1}
      >
        <Plus size={16} strokeWidth={1.75} />
      </RoundBtn>
    </>
  );
}

const bottomBar = "pointer-events-none absolute inset-x-0 z-10 flex justify-center px-4";
const bottomStyle = { bottom: "calc(var(--safe-bottom) + 8px)" };

/* ---------- PDF & Word: paginated paper ---------- */

function PagedView({ doc }: { doc: ImportedDoc }) {
  const pages = doc.pages ?? [];
  const [zoom, setZoom] = useState(1);
  const [page, setPage] = useState(1);
  const scrollRef = useRef<HTMLDivElement>(null);
  const refs = useRef<(HTMLElement | null)[]>([]);
  const variant = doc.kind === "doc" ? "doc" : "pdf";

  const onScroll = () => {
    const c = scrollRef.current;
    if (!c) return;
    let cur = 1;
    refs.current.forEach((el, i) => {
      if (el && el.offsetTop - c.scrollTop <= c.clientHeight * 0.4) cur = i + 1;
    });
    setPage(cur);
  };

  // Native viewer when pdf.js could not parse the file.
  if (doc.kind === "pdf" && doc.remark && doc.fileUrl)
    return (
      <iframe
        src={doc.fileUrl}
        title={doc.name}
        className="min-h-0 w-full flex-1 border-0 bg-surface"
      />
    );

  return (
    <>
      <div
        ref={scrollRef}
        onScroll={onScroll}
        className="no-scrollbar min-h-0 flex-1 overflow-auto scroll-smooth bg-sunken/60 px-4 pb-28 pt-6"
      >
        <div
          className="mx-auto flex flex-col gap-6"
          style={{ width: `${zoom * 100}%`, maxWidth: 560 * zoom }}
        >
          {pages.map((p, i) => (
            <article
              key={i}
              ref={(el) => void (refs.current[i] = el)}
              aria-label={`Sayfa ${i + 1}`}
              className={`@container relative w-full overflow-hidden rounded-[3px] border border-line bg-surface text-ink shadow-[0_1px_0_var(--sh1),0_14px_28px_-22px_var(--sh3)] ${p.image ? "" : "aspect-[1/1.414]"}`}
            >
              {p.image ? (
                <img src={p.image} alt={`Sayfa ${i + 1}`} className="block w-full" />
              ) : (
                <div className="px-[9%] pb-[12%] pt-[10%] text-[3.5cqw]">
                  {p.blocks.map((b, j) => (
                    <DocBlockView key={j} block={b} variant={variant} />
                  ))}
                </div>
              )}
              {!p.image && (
                <span className="absolute inset-x-0 bottom-[3.5%] text-center font-mono text-[2.2cqw] text-muted">
                  — {i + 1} —
                </span>
              )}
            </article>
          ))}
        </div>
      </div>
      <div className={bottomBar} style={bottomStyle}>
        <ControlPill>
          <span className="px-3 font-mono text-[12px] tabular-nums text-ink">
            Sayfa {page} / {pages.length}
          </span>
          <span className="h-5 w-px bg-line" />
          <Zoom zoom={zoom} setZoom={setZoom} />
        </ControlPill>
      </div>
    </>
  );
}

/* ---------- Presentation ---------- */

function SlidesView({ doc }: { doc: ImportedDoc }) {
  const slides = doc.slides ?? [];
  const [i, setI] = useState(0);
  const startX = useRef<number | null>(null);
  const go = (d: number) => setI((x) => Math.min(slides.length - 1, Math.max(0, x + d)));
  const thumbs = useRef<(HTMLButtonElement | null)[]>([]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "ArrowRight") go(1);
      if (e.key === "ArrowLeft") go(-1);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    thumbs.current[i]?.scrollIntoView({ behavior: "smooth", inline: "center", block: "nearest" });
  }, [i]);

  const slide = slides[i];
  return (
    <>
      <div
        className="no-scrollbar min-h-0 flex-1 overflow-y-auto bg-sunken/60 px-4 pt-6"
        onPointerDown={(e: PointerEvent) => (startX.current = e.clientX)}
        onPointerUp={(e: PointerEvent) => {
          if (startX.current === null) return;
          const dx = e.clientX - startX.current;
          if (Math.abs(dx) > 50) go(dx < 0 ? 1 : -1);
          startX.current = null;
        }}
      >
        <div className="mx-auto w-full max-w-[720px]">
          {slide && (
            <SlideCard
              key={i}
              slide={slide}
              index={i + 1}
              total={slides.length}
              className="animate-fade shadow-[0_14px_28px_-22px_var(--sh3)]"
            />
          )}
          {slide && slide.notes.length > 0 && (
            <div className="mt-4 rounded-[16px] border border-line bg-surface p-4">
              <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-muted">
                Konuşmacı notları
              </p>
              <ul className="mt-2 space-y-1.5">
                {slide.notes.map((n, k) => (
                  <li key={k} className="flex gap-2.5 text-[14px] leading-[1.5]">
                    <span className="mt-[8px] size-1 shrink-0 rounded-full bg-ink/50" />
                    {n}
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </div>
      <div
        className="shrink-0 border-t border-line bg-bg"
        style={{ paddingBottom: "var(--safe-bottom)" }}
      >
        <div className="flex items-center justify-between px-4 pt-3">
          <RoundBtn label="Önceki slayt" onClick={() => go(-1)} disabled={i === 0}>
            <ChevronLeft size={18} strokeWidth={1.75} />
          </RoundBtn>
          <span className="font-mono text-[12px] tabular-nums text-ink">
            Slayt {i + 1} / {slides.length}
          </span>
          <RoundBtn label="Sonraki slayt" onClick={() => go(1)} disabled={i === slides.length - 1}>
            <ChevronRight size={18} strokeWidth={1.75} />
          </RoundBtn>
        </div>
        <div className="no-scrollbar flex gap-2 overflow-x-auto px-4 pb-3 pt-3">
          {slides.map((sl, k) => (
            <button
              key={k}
              ref={(el) => void (thumbs.current[k] = el)}
              type="button"
              aria-label={`Slayt ${k + 1}`}
              aria-current={k === i}
              onClick={() => setI(k)}
              className={`w-[112px] shrink-0 rounded-[12px] p-0.5 transition ${k === i ? "ring-1 ring-accent bg-accent/10" : "opacity-70 hover:opacity-100"}`}
            >
              <SlideCard slide={sl} index={k + 1} className="pointer-events-none" />
            </button>
          ))}
        </div>
      </div>
    </>
  );
}

/* ---------- Spreadsheet ---------- */

const isNumeric = (v: string) => /^[−\-+%]?\s?[\d.,]+\s?%?$/.test(v.trim());
const colName = (i: number) => {
  let s = "";
  for (let n = i + 1; n > 0; n = Math.floor((n - 1) / 26))
    s = String.fromCharCode(65 + ((n - 1) % 26)) + s;
  return s;
};

function SheetView({ doc }: { doc: ImportedDoc }) {
  const sheets = doc.sheets ?? [];
  const [si, setSi] = useState(0);
  const sheet = sheets[si];
  const width = Math.max(1, ...(sheet?.rows.map((r) => r.length) ?? [1]));
  return (
    <>
      <div className="no-scrollbar min-h-0 flex-1 overflow-auto bg-surface">
        <table className="border-separate border-spacing-0 text-[13px]">
          <thead>
            <tr>
              <th className="sticky left-0 top-0 z-30 h-7 w-10 border-b border-r border-line bg-sunken" />
              {Array.from({ length: width }, (_, c) => (
                <th
                  key={c}
                  className="sticky top-0 z-20 h-7 border-b border-r border-line bg-sunken px-3 font-mono text-[10.5px] font-medium text-muted"
                >
                  {colName(c)}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {sheet?.rows.map((row, ri) => {
              const header = ri === 0;
              const summary = !!sheet.summaryFrom && ri >= sheet.summaryFrom;
              const zebra = ri % 2 === 0 ? "bg-bg" : "bg-surface";
              return (
                <tr key={ri}>
                  <td className="sticky left-0 z-10 border-b border-r border-line bg-sunken text-center font-mono text-[10.5px] text-muted">
                    {ri + 1}
                  </td>
                  {Array.from({ length: width }, (_, c) => {
                    const v = row[c] ?? "";
                    return (
                      <td
                        key={c}
                        className={`whitespace-nowrap border-b border-r border-line px-3 py-2 ${
                          header
                            ? "sticky top-7 z-10 bg-surface font-semibold"
                            : summary
                              ? "bg-accent/5 font-semibold"
                              : zebra
                        } ${summary && ri === sheet.summaryFrom ? "border-t-2 border-t-ink/25" : ""} ${
                          !header && isNumeric(v)
                            ? "text-right font-mono text-[12.5px] tabular-nums"
                            : ""
                        }`}
                      >
                        {v}
                      </td>
                    );
                  })}
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      <div
        className="no-scrollbar flex shrink-0 gap-1 overflow-x-auto border-t border-line bg-bg px-3 pt-2"
        style={{ paddingBottom: "calc(var(--safe-bottom) + 4px)" }}
        role="tablist"
      >
        {sheets.map((sh, k) => (
          <button
            key={sh.name + k}
            type="button"
            role="tab"
            aria-selected={k === si}
            onClick={() => setSi(k)}
            className={`h-8 shrink-0 rounded-[10px] border px-3 text-[12.5px] font-semibold transition ${
              k === si
                ? "border-line bg-surface text-ink"
                : "border-transparent text-muted hover:text-ink"
            }`}
          >
            {sh.name}
          </button>
        ))}
      </div>
    </>
  );
}

/* ---------- Image ---------- */

function ImageView({ doc }: { doc: ImportedDoc }) {
  const [zoom, setZoom] = useState(1);
  const img = doc.image!;
  return (
    <>
      <div
        className="no-scrollbar grid min-h-0 flex-1 place-items-center overflow-auto bg-sunken/60 p-4 pb-28"
        onDoubleClick={() => setZoom((z) => (z === 1 ? 2 : 1))}
      >
        <img
          src={img.src}
          alt={doc.name}
          className="max-w-none rounded-[6px] border border-line bg-surface transition-[width] duration-200"
          style={{ width: `${zoom * 100}%`, maxWidth: zoom === 1 ? "100%" : "none" }}
          draggable={false}
        />
      </div>
      <div className={bottomBar} style={bottomStyle}>
        <ControlPill>
          <span className="px-3 font-mono text-[11px] text-muted">
            {img.w}×{img.h}
          </span>
          <span className="h-5 w-px bg-line" />
          <Zoom zoom={zoom} setZoom={setZoom} />
          <RoundBtn label="Sığdır" onClick={() => setZoom(1)}>
            <Maximize2 size={15} strokeWidth={1.75} />
          </RoundBtn>
        </ControlPill>
      </div>
    </>
  );
}

/* ---------- Shell ---------- */

export function DocReader({
  doc,
  onClose,
  onImport,
}: {
  doc: ImportedDoc;
  onClose: () => void;
  onImport: () => void;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  return (
    <div
      className="absolute inset-0 z-[75] flex animate-fade flex-col bg-bg"
      role="dialog"
      aria-modal="true"
      aria-label={`${doc.name} okuyucu`}
    >
      <div className="shrink-0 border-b border-line bg-bg/90 pt-safe backdrop-blur-md">
        <div className="flex items-center gap-2 px-3 pb-2">
          <button
            type="button"
            onClick={onClose}
            className="flex h-9 shrink-0 items-center gap-1 rounded-full pl-1.5 pr-3 text-[14px] font-semibold text-ink transition hover:bg-sunken"
          >
            <ChevronLeft size={18} strokeWidth={1.75} />
            Geri
          </button>
          <div className="min-w-0 flex-1 text-center">
            <p className="truncate text-[13px] font-semibold leading-4">{doc.name}</p>
            <p className="font-mono text-[10.5px] leading-4 text-muted">
              {KIND_META[doc.kind].label} · {fmtSize(doc.size)} · salt okunur
            </p>
          </div>
          <button
            type="button"
            onClick={onImport}
            className="flex h-9 shrink-0 items-center gap-1.5 rounded-full border border-accent/35 bg-accent/10 px-3 text-[13px] font-semibold text-accent-ink transition hover:bg-accent/15"
          >
            <FilePlus2 size={15} strokeWidth={1.75} />
            Nota Aktar
          </button>
        </div>
      </div>
      <div className="relative flex min-h-0 flex-1 flex-col">
        {doc.slides ? (
          <SlidesView doc={doc} />
        ) : doc.sheets ? (
          <SheetView doc={doc} />
        ) : doc.image ? (
          <ImageView doc={doc} />
        ) : (
          <PagedView doc={doc} />
        )}
      </div>
    </div>
  );
}
