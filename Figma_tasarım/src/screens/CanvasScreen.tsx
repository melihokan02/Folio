import { useEffect, useRef, useState, type KeyboardEvent } from "react";
import {
  Check,
  ChevronDown,
  ChevronLeft,
  Heading2,
  Lightbulb,
  List,
  MessageCircleQuestion,
  Pilcrow,
  Trash2,
  TriangleAlert,
  Undo2,
} from "lucide-react";
import { AutoTextarea, Eyebrow, IconButton, tint } from "../components/ui";
import { FontOptions } from "../components/FontPicker";
import {
  DrawingLayer,
  NoteDock,
  type InkColor,
  type Stroke,
  type Tool,
} from "../components/DrawingCanvas";
import { arrowHead, wobblyEllipse, wobblyLine } from "../components/sketch";
import { DocFigure, SlideCard } from "../components/DocBlocks";
import type { FigureKey } from "../lib/docTypes";
import {
  PAPER_CLASS,
  PAPER_LABELS,
  uid,
  useApp,
  type Note,
  type NoteBlock,
  type Paper,
} from "../store";

const SWATCH: Record<Paper, string> = {
  dotted: "radial-gradient(circle, var(--muted) 0.8px, transparent 1px) 2px 2px/6px 6px, var(--bg)",
  grid: "linear-gradient(var(--dot) 1px, transparent 1px) 0 0/6px 6px, linear-gradient(90deg, var(--dot) 1px, transparent 1px) 0 0/6px 6px, var(--bg)",
  lined: "repeating-linear-gradient(transparent 0 5px, var(--dot) 5px 6px), var(--bg)",
  cornell:
    "linear-gradient(90deg, transparent 25%, var(--accent) 25% calc(25% + 1px), transparent calc(25% + 1px)), repeating-linear-gradient(transparent 0 5px, var(--dot) 5px 6px), var(--bg)",
  blank: "var(--bg)",
};

const TEXT_TYPES: NoteBlock["type"][] = ["h2", "p", "bullet", "callout", "formula"];

/** Editable native table for imported spreadsheets and document tables. */
function EditableTable({
  rows,
  caption,
  onChange,
}: {
  rows: string[][];
  caption?: string;
  onChange: (rows: string[][]) => void;
}) {
  const widths = (rows[0] ?? []).map((_, c) =>
    Math.min(26, Math.max(6, ...rows.map((r) => (r[c] ?? "").length + 2))),
  );
  const set = (ri: number, ci: number, v: string) =>
    onChange(rows.map((row, r) => (r === ri ? row.map((x, c) => (c === ci ? v : x)) : row)));
  return (
    <figure className="!my-5">
      <div className="no-scrollbar overflow-x-auto rounded-[12px] border border-line bg-surface/85">
        <table className="w-full border-collapse">
          <tbody>
            {rows.map((row, ri) => (
              <tr
                key={ri}
                className={`border-t border-line first:border-t-0 ${ri === 0 ? "bg-sunken" : ri % 2 === 0 ? "bg-bg/60" : ""}`}
              >
                {row.map((cell, ci) => (
                  <td key={ci} className="border-l border-line p-0 first:border-l-0">
                    <input
                      value={cell}
                      onChange={(e) => set(ri, ci, e.target.value)}
                      aria-label={`Hücre ${ri + 1}, ${ci + 1}`}
                      style={{ width: `${widths[ci]}ch` }}
                      className={`block min-w-full bg-transparent px-2.5 py-2 text-[16px] leading-5 tabular-nums outline-none transition focus:bg-accent/5 ${
                        ri === 0 ? "font-semibold" : ""
                      }`}
                    />
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="mt-2 flex items-center justify-between gap-3">
        <figcaption className="min-w-0 truncate font-serif text-[13px] italic text-muted">
          {caption}
        </figcaption>
        <button
          type="button"
          onClick={() => onChange([...rows, (rows[0] ?? [""]).map(() => "")])}
          className="h-8 shrink-0 rounded-full border border-line bg-surface/80 px-3 text-[12px] font-semibold text-muted transition hover:text-ink"
        >
          + Satır
        </button>
      </div>
    </figure>
  );
}

function MindMap() {
  const ink = {
    fill: "none",
    stroke: "var(--ink)",
    strokeWidth: 1.8,
    strokeLinecap: "round" as const,
  };
  return (
    <figure className="my-4">
      <svg
        viewBox="0 0 345 232"
        className="block h-auto w-full"
        role="img"
        aria-label="Entropi zihin haritası"
      >
        <path
          d={wobblyLine(226, 194, 334, 192, 9)}
          stroke="var(--ochre)"
          strokeOpacity={0.45}
          strokeWidth={18}
          strokeLinecap="round"
          fill="none"
        />
        <path
          d={wobblyEllipse(172, 116, 56, 28, 3)}
          {...ink}
          strokeWidth={2.2}
          stroke="var(--accent)"
        />
        <path d={wobblyEllipse(54, 32, 44, 19, 5)} {...ink} />
        <path d={wobblyLine(128, 100, 84, 50, 2, 6)} {...ink} />
        <path d={arrowHead(98, 64, 84, 50, 7)} {...ink} />
        <path d={wobblyLine(216, 100, 262, 54, 4, -6)} {...ink} />
        <path d={arrowHead(250, 64, 262, 54, 7)} {...ink} />
        <path d={wobblyLine(130, 136, 86, 182, 6, -5)} {...ink} />
        <path d={arrowHead(96, 170, 86, 182, 7)} {...ink} />
        <path d={wobblyLine(214, 136, 254, 176, 8, 5)} {...ink} />
        <path d={arrowHead(244, 168, 254, 178, 7)} {...ink} />
        <path d={wobblyLine(242, 50, 330, 48, 11, 1)} {...ink} strokeWidth={1.4} opacity={0.6} />
        <g className="font-hand" fill="var(--ink)" textAnchor="middle">
          <text x={172} y={124} fontSize={27} fontWeight={700} fill="var(--accent-ink)">
            Entropi
          </text>
          <text x={54} y={38} fontSize={21}>
            Isı (Q)
          </text>
          <text x={286} y={42} fontSize={21}>
            Sıcaklık (T)
          </text>
          <text x={64} y={204} fontSize={21}>
            Tersinirlik
          </text>
          <text x={280} y={200} fontSize={21} fontWeight={700}>
            Evren ΔS ≥ 0
          </text>
          <text x={40} y={128} fontSize={16} fill="var(--accent)" transform="rotate(-8 40 128)">
            dS = δQ/T
          </text>
          <text x={300} y={128} fontSize={16} fill="var(--muted)" transform="rotate(6 300 128)">
            hep artar!
          </text>
        </g>
      </svg>
      <figcaption className="mt-2 font-mono text-[10px] text-muted">
        Şekil 1 · kalemle çizildi · 10:31
      </figcaption>
    </figure>
  );
}

const calloutIcon = (tone?: string) =>
  tone === "var(--sage)"
    ? MessageCircleQuestion
    : tone === "var(--accent)"
      ? TriangleAlert
      : Lightbulb;

export function CanvasScreen({ noteId }: { noteId: string }) {
  const s = useApp();
  const note = s.notes.find((n) => n.id === noteId);
  const [tool, setTool] = useState<Tool>("text");
  const [color, setColor] = useState<InkColor>("clay");
  const [paperOpen, setPaperOpen] = useState(false);
  const [fontOpen, setFontOpen] = useState(false);
  const [cleared, setCleared] = useState<Stroke[] | null>(null);
  const [focusId, setFocusId] = useState<string | null>(null);
  const lastFocused = useRef<string | null>(null);
  const refs = useRef<Record<string, HTMLTextAreaElement | null>>({});

  useEffect(() => {
    if (!focusId) return;
    const el = refs.current[focusId];
    if (el) {
      el.focus();
      el.setSelectionRange(el.value.length, el.value.length);
    }
    setFocusId(null);
  }, [focusId, note?.blocks]);

  if (!note) return null;
  const nb = s.notebooks.find((b) => b.id === note.notebookId);
  const update = (fn: (n: Note) => Note) => s.updateNote(note.id, fn);

  const setBlock = (id: string, text: string) =>
    update((n) => ({ ...n, blocks: n.blocks.map((b) => (b.id === id ? { ...b, text } : b)) }));
  const patchBlock = (id: string, patch: Partial<NoteBlock>) =>
    update((n) => ({ ...n, blocks: n.blocks.map((b) => (b.id === id ? { ...b, ...patch } : b)) }));

  const insertAfter = (afterId: string | null, block: NoteBlock) => {
    update((n) => {
      const blocks = [...n.blocks];
      const i = afterId ? blocks.findIndex((b) => b.id === afterId) : blocks.length - 1;
      blocks.splice(i + 1, 0, block);
      return { ...n, blocks };
    });
    setFocusId(block.id);
  };

  const removeBlock = (id: string) => {
    const i = note.blocks.findIndex((b) => b.id === id);
    const prev = note.blocks
      .slice(0, i)
      .reverse()
      .find((b) => TEXT_TYPES.includes(b.type));
    update((n) => ({ ...n, blocks: n.blocks.filter((b) => b.id !== id) }));
    if (prev) setFocusId(prev.id);
  };

  const onKey = (e: KeyboardEvent<HTMLTextAreaElement>, b: NoteBlock) => {
    if (e.key === "Enter" && !e.shiftKey && b.type !== "callout") {
      e.preventDefault();
      if (b.type === "bullet" && b.text === "")
        update((n) => ({
          ...n,
          blocks: n.blocks.map((x) => (x.id === b.id ? { ...x, type: "p" } : x)),
        }));
      else insertAfter(b.id, { id: uid(), type: b.type === "bullet" ? "bullet" : "p", text: "" });
    } else if (e.key === "Backspace" && b.text === "" && note.blocks.length > 1) {
      e.preventDefault();
      removeBlock(b.id);
    }
  };

  const addBlock = (type: NoteBlock["type"], extra: Partial<NoteBlock> = {}) => {
    const anchor =
      lastFocused.current && note.blocks.some((b) => b.id === lastFocused.current)
        ? lastFocused.current
        : null;
    insertAfter(anchor, { id: uid(), type, text: "", ...extra });
  };

  const undo = () => {
    if (note.strokes.length) update((n) => ({ ...n, strokes: n.strokes.slice(0, -1) }));
    else if (cleared) {
      update((n) => ({ ...n, strokes: cleared }));
      setCleared(null);
    }
  };

  const clear = () => {
    if (!note.strokes.length) return;
    setCleared(note.strokes);
    update((n) => ({ ...n, strokes: [] }));
    s.notify("Çizimler temizlendi · Geri Al ile geri getir");
  };

  const field = (b: NoteBlock) => ({
    ref: (el: HTMLTextAreaElement | null) => {
      refs.current[b.id] = el;
    },
    value: b.text,
    onChange: (e: React.ChangeEvent<HTMLTextAreaElement>) => setBlock(b.id, e.target.value),
    onKeyDown: (e: KeyboardEvent<HTMLTextAreaElement>) => onKey(e, b),
    onFocus: () => {
      lastFocused.current = b.id;
    },
  });

  let h2n = 0;

  return (
    <div className="flex h-full flex-col">
      <div className="relative z-30 shrink-0 border-b border-line/60 bg-bg/90 pt-safe backdrop-blur-md">
        <div className="flex items-center justify-between gap-2 px-3 pb-2">
          <div className="flex min-w-0 items-center gap-1">
            <IconButton
              icon={ChevronLeft}
              label="Defterlere dön"
              ghost
              size={36}
              onClick={() => s.openNote(null)}
            />
            <p className="truncate font-mono text-[11px] text-muted">
              {nb?.title ?? "Defter"} <span className="opacity-50">/</span>{" "}
              <span className="text-ink">Not</span>
            </p>
          </div>
          <div className="flex shrink-0 items-center gap-1">
            <button
              type="button"
              onClick={() => {
                setFontOpen((o) => !o);
                setPaperOpen(false);
              }}
              aria-expanded={fontOpen}
              aria-label="Yazı tipi"
              title="Yazı tipi"
              className={`grid h-9 min-w-9 place-items-center rounded-full border px-2 font-content text-[17px] leading-none transition ${
                fontOpen
                  ? "border-accent bg-accent/10 text-accent-ink"
                  : "border-line bg-surface hover:bg-sunken"
              }`}
            >
              Aa
            </button>
            <button
              type="button"
              onClick={() => {
                setPaperOpen((o) => !o);
                setFontOpen(false);
              }}
              aria-expanded={paperOpen}
              aria-label="Kâğıt arka planı"
              className="flex h-9 items-center gap-1.5 rounded-full border border-line bg-surface px-2.5 text-[12px] font-semibold transition hover:bg-sunken"
            >
              <span
                className="size-4 rounded-[4px] border border-line"
                style={{ background: SWATCH[note.paper] }}
              />
              <span className="hidden min-[390px]:inline">{PAPER_LABELS[note.paper]}</span>
              <ChevronDown
                size={13}
                className={`transition-transform ${paperOpen ? "rotate-180" : ""}`}
              />
            </button>
            <IconButton icon={Undo2} label="Çizimi geri al" ghost size={36} onClick={undo} />
            <IconButton icon={Trash2} label="Çizimleri temizle" ghost size={36} onClick={clear} />
          </div>
        </div>
        {fontOpen && (
          <>
            <div className="fixed inset-0" onClick={() => setFontOpen(false)} />
            <div className="absolute right-3 top-full z-10 mt-1.5 w-[264px] animate-fade rounded-[22px] border border-line bg-surface/80 p-1.5 shadow-float backdrop-blur-xl backdrop-saturate-150">
              <p className="px-3 pb-1 pt-1.5 font-mono text-[10px] uppercase tracking-[0.14em] text-muted">
                Not yazı tipi
              </p>
              <FontOptions
                value={s.contentFont}
                onChange={(f) => {
                  s.setContentFont(f);
                  setFontOpen(false);
                }}
              />
            </div>
          </>
        )}
        {paperOpen && (
          <>
            <div className="fixed inset-0" onClick={() => setPaperOpen(false)} />
            <div className="absolute right-3 top-full z-10 mt-1.5 w-[208px] animate-fade rounded-[22px] border border-line bg-surface/80 p-1.5 shadow-float backdrop-blur-xl backdrop-saturate-150">
              {(Object.keys(PAPER_LABELS) as Paper[]).map((p) => (
                <button
                  key={p}
                  type="button"
                  onClick={() => {
                    update((n) => ({ ...n, paper: p }));
                    setPaperOpen(false);
                  }}
                  className="flex w-full items-center gap-3 rounded-[12px] px-2.5 py-2 text-left text-[14px] font-medium transition hover:bg-sunken"
                >
                  <span
                    className="size-8 rounded-[8px] border border-line"
                    style={{ background: SWATCH[p] }}
                  />
                  {PAPER_LABELS[p]}
                  {note.paper === p && (
                    <Check size={16} strokeWidth={3} className="ml-auto text-accent-ink" />
                  )}
                </button>
              ))}
            </div>
          </>
        )}
      </div>

      <div className="no-scrollbar relative min-h-0 flex-1 overflow-y-auto">
        <div className={`relative min-h-full ${PAPER_CLASS[note.paper]}`}>
          <article
            className="relative px-6 pt-6"
            style={{ paddingBottom: "calc(var(--safe-bottom) + 220px)" }}
          >
            <Eyebrow>
              {nb?.title ?? "Defter"} · {note.date}
            </Eyebrow>
            <AutoTextarea
              value={note.title}
              onChange={(e) => update((n) => ({ ...n, title: e.target.value }))}
              placeholder="Başlık"
              aria-label="Not başlığı"
              className="mt-2 font-serif text-[30px] font-medium leading-[36px] tracking-[-0.015em]"
            />
            <div className="mt-4 space-y-2">
              {note.blocks.map((b) => {
                if (b.type === "figure")
                  return b.figure ? (
                    <figure
                      key={b.id}
                      className="!my-5 rounded-[14px] border border-line bg-surface/70 p-3"
                    >
                      <DocFigure k={b.figure} />
                      {b.caption && (
                        <figcaption className="mt-2 text-center font-serif text-[13px] italic text-muted">
                          {b.caption}
                        </figcaption>
                      )}
                    </figure>
                  ) : (
                    <MindMap key={b.id} />
                  );
                if (b.type === "formula")
                  return (
                    <div
                      key={b.id}
                      className="!my-4 rounded-[14px] border border-line bg-surface/70 px-4 py-3 text-center"
                    >
                      <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-muted">
                        Formül{b.label ? ` · ${b.label}` : ""}
                      </p>
                      <AutoTextarea
                        {...field(b)}
                        placeholder="Formül"
                        className="mt-1 text-center font-serif text-[20px] italic leading-[1.4]"
                      />
                    </div>
                  );
                if (b.type === "image")
                  return (
                    <figure key={b.id} className="!my-5">
                      <img
                        src={b.src}
                        alt={b.caption ?? ""}
                        className="w-full rounded-[12px] border border-line bg-surface"
                        draggable={false}
                      />
                      <AutoTextarea
                        value={b.caption ?? ""}
                        onChange={(e) => patchBlock(b.id, { caption: e.target.value })}
                        placeholder="Açıklama ekle…"
                        aria-label="Görsel açıklaması"
                        className="mt-2 text-center font-serif text-[16px] italic text-muted"
                      />
                    </figure>
                  );
                if (b.type === "table")
                  return (
                    <EditableTable
                      key={b.id}
                      rows={b.rows ?? [[""]]}
                      caption={b.caption}
                      onChange={(rows) => patchBlock(b.id, { rows })}
                    />
                  );
                if (b.type === "slide")
                  return (
                    <div key={b.id} className="!mb-1 !mt-7">
                      <p className="mb-1.5 font-mono text-[10px] uppercase tracking-[0.16em] text-muted">
                        Slayt {b.index}
                      </p>
                      <SlideCard
                        slide={{
                          title: b.text,
                          bullets: b.items ?? [],
                          figure: b.figure as FigureKey | undefined,
                          image: b.src,
                          notes: [],
                          layout: b.label === "title" ? "title" : "content",
                        }}
                        index={b.index ?? 1}
                      />
                      <p className="mt-3 font-mono text-[10px] uppercase tracking-[0.16em] text-muted">
                        Ders notları
                      </p>
                    </div>
                  );
                if (b.type === "h2") {
                  h2n += 1;
                  return (
                    <div key={b.id} className="flex items-baseline gap-2 pt-5">
                      <span className="font-mono text-[12px] font-medium text-accent-ink">
                        {String(h2n).padStart(2, "0")}
                      </span>
                      <AutoTextarea {...field(b)} placeholder="Başlık" className="note-h2" />
                    </div>
                  );
                }
                if (b.type === "bullet")
                  return (
                    <div key={b.id} className="flex gap-3">
                      <span className="mt-[calc(16px*var(--content-scale)*var(--content-leading)/2_-_3px)] size-1.5 shrink-0 rounded-full bg-accent" />
                      <AutoTextarea {...field(b)} placeholder="Madde" className="note-body" />
                    </div>
                  );
                if (b.type === "callout") {
                  const tone = b.tone ?? "var(--ochre)";
                  const Icon = calloutIcon(tone);
                  return (
                    <aside
                      key={b.id}
                      className="!my-5 flex gap-3 rounded-[16px] border p-4"
                      style={{
                        background: tint(tone, 8),
                        borderColor: tint(tone, 24),
                      }}
                    >
                      <div
                        className="grid size-8 shrink-0 place-items-center rounded-[10px] border"
                        style={{
                          background: tint(tone, 12),
                          borderColor: tint(tone, 26),
                          color: tone,
                        }}
                      >
                        <Icon size={16} strokeWidth={1.75} />
                      </div>
                      <div className="min-w-0 flex-1">
                        <p
                          className="font-mono text-[10.5px] font-medium uppercase leading-5 tracking-[0.12em]"
                          style={{ color: tone }}
                        >
                          {b.label ?? "Not"}
                        </p>
                        <AutoTextarea
                          {...field(b)}
                          placeholder="Önemli bir not…"
                          className="mt-0.5 note-body text-ink/85"
                        />
                      </div>
                    </aside>
                  );
                }
                return (
                  <AutoTextarea
                    key={b.id}
                    {...field(b)}
                    placeholder="Yazmaya başla…"
                    className="note-body"
                  />
                );
              })}
            </div>

            {tool === "text" && (
              <div className="mt-6 flex flex-wrap gap-2">
                {(
                  [
                    { icon: Heading2, label: "Başlık", run: () => addBlock("h2") },
                    { icon: List, label: "Madde", run: () => addBlock("bullet") },
                    { icon: Pilcrow, label: "Paragraf", run: () => addBlock("p") },
                    {
                      icon: Lightbulb,
                      label: "Not kutusu",
                      run: () => addBlock("callout", { tone: "var(--ochre)", label: "Not" }),
                    },
                  ] as const
                ).map((a) => (
                  <button
                    key={a.label}
                    type="button"
                    onClick={a.run}
                    className="flex h-9 items-center gap-1.5 rounded-full border border-line bg-surface/80 px-3 text-[12px] font-semibold text-muted backdrop-blur transition hover:text-ink"
                  >
                    <a.icon size={14} />
                    {a.label}
                  </button>
                ))}
              </div>
            )}
          </article>
          <DrawingLayer
            strokes={note.strokes}
            onAdd={(st) => {
              setCleared(null);
              update((n) => ({ ...n, strokes: [...n.strokes, st] }));
            }}
            tool={tool}
            color={color}
            theme={s.theme}
          />
        </div>
      </div>

      <div
        className="pointer-events-none absolute inset-x-0 z-30 flex justify-center [&>*]:pointer-events-auto"
        style={{ bottom: "calc(var(--safe-bottom) + 68px)" }}
      >
        <NoteDock tool={tool} onTool={setTool} color={color} onColor={setColor} />
      </div>
    </div>
  );
}
