import { useState } from "react";
import { FileText, Palette, PenLine, Pin, Plus } from "lucide-react";
import { Eyebrow, IconButton, NotebookCover } from "../components/ui";
import { SketchThumb } from "../components/sketch";
import { ThemeToggle } from "../components/ThemeToggle";
import { PAPER_CLASS, useApp } from "../store";
import { CanvasScreen } from "./CanvasScreen";

export function NotebooksScreen() {
  const s = useApp();
  if (s.openNoteId) return <CanvasScreen key={s.openNoteId} noteId={s.openNoteId} />;
  return <NotebookList />;
}

function NotebookList() {
  const s = useApp();
  const [scope, setScope] = useState<"nb" | "all">("nb");
  const nb = s.notebooks.find((n) => n.id === s.activeNotebookId) ?? s.notebooks[0];
  const list = s.notes
    .filter((n) => scope === "all" || n.notebookId === nb.id)
    .sort((a, b) => b.updated - a.updated);
  const count = (id: string) => s.notes.filter((n) => n.notebookId === id).length;

  return (
    <div className="no-scrollbar h-full overflow-y-auto pb-[180px] pt-safe">
      <header className="flex items-start justify-between px-4 pb-5 pt-2">
        <div>
          <Eyebrow>
            {s.notebooks.length} defter · {s.notes.length} not
          </Eyebrow>
          <h1 className="mt-1 text-[32px] font-serif font-medium leading-10 tracking-[-0.015em]">
            Defterler
          </h1>
        </div>
        <div className="flex gap-2">
          <ThemeToggle />
          <IconButton
            icon={Palette}
            label="Kapağı ve kâğıdı özelleştir"
            onClick={() => s.openStudio("cover")}
          />
        </div>
      </header>

      <div className="no-scrollbar flex gap-3 overflow-x-auto px-4 pb-2 pt-1">
        {s.notebooks.map((n) => {
          const on = scope === "nb" && n.id === nb.id;
          return (
            <button
              key={n.id}
              type="button"
              aria-pressed={on}
              onClick={() => {
                s.setActiveNotebookId(n.id);
                setScope("nb");
              }}
              className="w-[108px] shrink-0 text-left"
            >
              <div
                className={`rounded-[20px] p-1 transition ${on ? "ring-1 ring-accent bg-accent/5" : "hover:-translate-y-0.5"}`}
              >
                <NotebookCover
                  variant={n.cover}
                  title={n.title || "Adsız"}
                  subtitle={n.subtitle}
                  className="w-full"
                />
              </div>
              <p className="mt-2 truncate px-1 font-serif text-[15px] font-medium italic">
                {n.title || "Adsız"}
              </p>
              <p className="px-1 font-mono text-[10px] text-muted">{count(n.id)} not</p>
            </button>
          );
        })}
        <button
          type="button"
          onClick={() => {
            s.addNotebook();
            setScope("nb");
            s.openStudio("cover");
          }}
          className="w-[108px] shrink-0 p-1 text-left"
        >
          <div className="grid aspect-[3/4] place-items-center rounded-[16px] border-2 border-dashed border-line text-muted transition hover:border-accent hover:text-accent-ink">
            <span className="flex flex-col items-center gap-1 text-[12px] font-semibold">
              <Plus size={20} />
              Yeni defter
            </span>
          </div>
        </button>
      </div>

      <div className="mt-6 flex items-center justify-between px-4">
        <h2 className="truncate text-[17px] font-serif font-medium">
          {scope === "all" ? "Tüm notlar" : nb.title || "Adsız"}
        </h2>
        <div className="flex shrink-0 rounded-full bg-sunken p-1">
          {(
            [
              ["nb", "Bu defter"],
              ["all", "Tümü"],
            ] as const
          ).map(([id, l]) => (
            <button
              key={id}
              type="button"
              aria-pressed={scope === id}
              onClick={() => setScope(id)}
              className={`h-7 rounded-full px-3 text-[12px] font-semibold transition ${
                scope === id ? "bg-surface text-ink shadow-soft" : "text-muted"
              }`}
            >
              {l}
            </button>
          ))}
        </div>
      </div>

      <div className="mt-3 space-y-2 px-4">
        {list.map((n) => {
          const book = s.notebooks.find((b) => b.id === n.notebookId);
          const excerpt = n.blocks
            .filter((b) => b.type !== "figure" && b.type !== "h2")
            .map((b) => b.text)
            .join(" ")
            .slice(0, 140);
          return (
            <button
              key={n.id}
              type="button"
              onClick={() => s.openNote(n.id)}
              className="flex w-full gap-3 rounded-[18px] border border-line bg-surface p-3 text-left transition hover:border-ink/20"
            >
              <div
                className={`h-[72px] w-[56px] shrink-0 rounded-[10px] border border-line bg-bg ${PAPER_CLASS[n.paper]}`}
              />
              <div className="min-w-0 flex-1">
                <p className="truncate font-mono text-[10px] text-muted">
                  {n.date}
                  {scope === "all" && book ? ` · ${book.title}` : ""}
                </p>
                <p className="mt-0.5 line-clamp-1 font-serif text-[17px] font-medium leading-6 tracking-[-0.005em]">
                  {n.title || "Adsız not"}
                </p>
                <p className="mt-0.5 line-clamp-2 font-content text-[calc(13.5px*var(--content-scale))] leading-[1.4] text-muted">
                  {excerpt || "Boş not"}
                </p>
                {n.strokes.length > 0 && (
                  <p className="mt-1 flex items-center gap-1 font-mono text-[10px] text-accent-ink">
                    <PenLine size={11} />
                    {n.strokes.length} çizim
                  </p>
                )}
              </div>
            </button>
          );
        })}
        {list.length === 0 && (
          <div className="flex flex-col items-center rounded-[18px] border border-dashed border-line px-6 py-8 text-center">
            <FileText size={22} className="text-muted" />
            <p className="mt-2 font-hand text-[22px] text-muted">bu defter henüz boş</p>
            <button
              type="button"
              onClick={() => s.openQuickAdd({ mode: "note" })}
              className="mt-3 h-10 rounded-full bg-accent px-5 text-[13px] font-semibold text-on-accent"
            >
              İlk notu yaz
            </button>
          </div>
        )}
      </div>

      <div className="mt-8 flex items-baseline justify-between px-4">
        <h2 className="text-[17px] font-serif font-medium">Eskizler</h2>
        <span className="font-mono text-[11px] text-muted">dokun · panoya sabitle</span>
      </div>
      <div className="mt-3 grid grid-cols-2 gap-2 px-4">
        {s.sketches.map((sk) => {
          const pinned = sk.id === s.pinnedSketchId;
          return (
            <button
              key={sk.id}
              type="button"
              onClick={() => {
                s.pinSketch(sk.id);
                s.setWidget("sketch", true);
                s.notify("Bugün panosuna sabitlendi");
              }}
              className={`overflow-hidden rounded-[16px] border bg-surface text-left transition hover:-translate-y-0.5 ${
                pinned ? "border-amber/60" : "border-line"
              }`}
            >
              <div className="relative bg-sunken/60 dot-grid" style={{ aspectRatio: "345 / 200" }}>
                <SketchThumb sketch={sk} />
                {pinned && (
                  <span className="absolute left-2 top-2 flex items-center gap-1 rounded-full border border-amber/30 bg-surface/90 px-2 py-0.5 text-[10px] font-semibold text-amber-ink backdrop-blur">
                    <Pin size={10} />
                    Sabit
                  </span>
                )}
              </div>
              <div className="px-3 py-2">
                <p className="truncate font-serif text-[15px] font-medium">{sk.title}</p>
                <p className="font-mono text-[10px] text-muted">
                  {sk.time} · {sk.paths.length} çizgi
                </p>
              </div>
            </button>
          );
        })}
        <button
          type="button"
          onClick={() => s.openQuickAdd({ mode: "sketch" })}
          className="grid min-h-[132px] place-items-center rounded-[16px] border-2 border-dashed border-line text-muted transition hover:border-accent hover:text-accent-ink"
        >
          <span className="flex flex-col items-center gap-1 text-[12px] font-semibold">
            <Plus size={20} />
            Yeni eskiz
          </span>
        </button>
      </div>
    </div>
  );
}
