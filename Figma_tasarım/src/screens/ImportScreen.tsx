import { useEffect, useMemo, useState, type DragEvent } from "react";
import {
  ArrowUpRight,
  Check,
  Eye,
  FilePlus2,
  FileUp,
  Image as ImageIcon,
  Loader2,
  Lock,
  Plus,
  Sigma,
  Table2,
  X,
  type LucideIcon,
} from "lucide-react";
import { Eyebrow, IconButton, NotebookCover, Sheet } from "../components/ui";
import { ThemeToggle } from "../components/ThemeToggle";
import { FileBadge, SampleRow } from "../components/FileBadge";
import { DocReader } from "./DocReader";
import { SAMPLES } from "../lib/samples";
import { parseFile } from "../lib/parseDoc";
import { docToNote } from "../lib/convert";
import {
  ACCEPT,
  FORMAT_LIST,
  KIND_META,
  baseName,
  docCount,
  fmtSize,
  kindFromExt,
  type ImportedDoc,
} from "../lib/docTypes";
import { CONTENT_FONTS, nowClock, useApp } from "../store";

type Step = "choose" | "read" | "import" | null;

export function ImportScreen() {
  const s = useApp();
  const [doc, setDoc] = useState<ImportedDoc | null>(null);
  const [step, setStep] = useState<Step>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [drag, setDrag] = useState(false);

  const open = (d: ImportedDoc) => {
    setDoc(d);
    setStep("choose");
  };

  const handleFile = async (file: File) => {
    setBusy(file.name);
    try {
      const d = await parseFile(file);
      if (d.remark) s.notify(d.remark);
      open(d);
    } finally {
      setBusy(null);
    }
  };

  // Hand-off from the + quick-action sheet.
  useEffect(() => {
    const inc = s.incoming;
    if (!inc) return;
    s.setIncoming(null);
    if (inc.doc) open(inc.doc);
    else if (inc.file) void handleFile(inc.file);
  }, [s.incoming]); // eslint-disable-line react-hooks/exhaustive-deps

  const onDrop = (e: DragEvent) => {
    e.preventDefault();
    setDrag(false);
    const f = e.dataTransfer.files?.[0];
    if (f) void handleFile(f);
  };

  return (
    <div className="no-scrollbar h-full overflow-y-auto pb-[140px] pt-safe">
      <header className="flex items-start justify-between gap-3 px-4 pb-5 pt-2">
        <div className="min-w-0">
          <Eyebrow>PDF · Sunum · Word · Tablo · Görsel</Eyebrow>
          <h1 className="mt-1 font-serif text-[32px] font-medium leading-10 tracking-[-0.015em]">
            Belge İçe Aktar
          </h1>
          <p className="mt-1 text-[14px] leading-5 text-muted">
            Bir belgeyi okuyucuda aç ya da düzenlenebilir bir nota dönüştür.
          </p>
        </div>
        <ThemeToggle />
      </header>

      <div className="px-4">
        <label
          onDragOver={(e) => {
            e.preventDefault();
            setDrag(true);
          }}
          onDragLeave={() => setDrag(false)}
          onDrop={onDrop}
          className={`relative flex cursor-pointer flex-col items-center overflow-hidden rounded-[22px] border border-dashed px-6 py-8 text-center transition dot-grid ${
            drag ? "border-accent bg-accent/10" : "border-ink/20 bg-surface hover:border-ink/35"
          }`}
        >
          <input
            type="file"
            accept={ACCEPT}
            className="sr-only"
            disabled={!!busy}
            onChange={(e) => {
              const f = e.target.files?.[0];
              e.target.value = "";
              if (f) void handleFile(f);
            }}
          />
          <span className="grid size-14 place-items-center rounded-[18px] border border-accent/25 bg-accent/10 text-accent-ink">
            {busy ? (
              <Loader2 size={24} strokeWidth={1.75} className="animate-spin" />
            ) : (
              <FileUp size={24} strokeWidth={1.75} />
            )}
          </span>
          <p className="mt-4 font-serif text-[20px] font-medium leading-6">
            {busy ? "Çözümleniyor…" : drag ? "Bırak, hemen açalım" : "Dosya seç ya da buraya bırak"}
          </p>
          <p className="mt-1 max-w-[260px] truncate text-[13px] text-muted">
            {busy ?? "Metin, formül, grafik ve tablolar korunarak aktarılır."}
          </p>
          <div className="mt-4 flex flex-wrap justify-center gap-1">
            {FORMAT_LIST.map((f) => (
              <span
                key={f}
                className="rounded-[6px] border border-line bg-bg px-1.5 py-0.5 font-mono text-[10.5px] text-muted"
              >
                {f}
              </span>
            ))}
          </div>
          <span className="mt-4 flex items-center gap-1.5 text-[11.5px] text-muted">
            <Lock size={11} />
            Dosyalar cihazında işlenir, hiçbir yere yüklenmez.
          </span>
        </label>
      </div>

      <section className="mt-8 px-4">
        <div className="mb-3 flex items-baseline justify-between">
          <h2 className="font-serif text-[19px] font-medium">Örnek Dosyalarla Dene</h2>
          <span className="font-mono text-[11px] text-muted">tek dokunuş</span>
        </div>
        <div className="space-y-2">
          {SAMPLES.map((d) => (
            <SampleRow key={d.id} doc={d} onClick={() => open(d)} />
          ))}
        </div>
      </section>

      {s.imports.length > 0 && (
        <section className="mt-8 px-4">
          <div className="mb-3 flex items-baseline justify-between">
            <h2 className="font-serif text-[19px] font-medium">Son Aktarılanlar</h2>
            <span className="font-mono text-[11px] text-muted">{s.imports.length}</span>
          </div>
          <div className="divide-y divide-line rounded-[16px] border border-line bg-surface">
            {s.imports.map((r) => {
              const nb = s.notebooks.find((n) => n.id === r.notebookId);
              const exists = s.notes.some((n) => n.id === r.noteId);
              return (
                <button
                  key={r.id}
                  type="button"
                  disabled={!exists}
                  onClick={() => {
                    s.setActiveNotebookId(r.notebookId);
                    s.openNote(r.noteId);
                  }}
                  className="flex w-full items-center gap-3 px-3 py-3 text-left transition hover:bg-sunken/50 disabled:opacity-50"
                >
                  <FileBadge doc={{ kind: kindFromExt(r.ext), ext: r.ext }} size={36} />
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-[13.5px] font-medium">{r.name}</span>
                    <span className="block truncate font-mono text-[10.5px] text-muted">
                      → {nb?.title ?? "Defter"} · {r.blocks} blok · {r.at}
                    </span>
                  </span>
                  <ArrowUpRight size={15} className="shrink-0 text-muted" />
                </button>
              );
            })}
          </div>
        </section>
      )}

      {doc && step === "choose" && (
        <ChooserSheet
          doc={doc}
          onClose={() => setStep(null)}
          onRead={() => setStep("read")}
          onImport={() => setStep("import")}
        />
      )}
      {doc && step === "read" && (
        <DocReader doc={doc} onClose={() => setStep(null)} onImport={() => setStep("import")} />
      )}
      {doc && step === "import" && (
        <ImportSheet
          doc={doc}
          onClose={() => setStep(null)}
          onDone={() => {
            setStep(null);
            setDoc(null);
          }}
        />
      )}
    </div>
  );
}

/* ---------- Mode choice ---------- */

function ChooserSheet({
  doc,
  onClose,
  onRead,
  onImport,
}: {
  doc: ImportedDoc;
  onClose: () => void;
  onRead: () => void;
  onImport: () => void;
}) {
  const stats = useMemo(() => docToNote(doc).stats, [doc]);
  const facts = [
    stats.text && `${stats.text} metin`,
    stats.formula && `${stats.formula} formül`,
    stats.visual && `${stats.visual} görsel`,
    stats.table && `${stats.table} tablo`,
    stats.slide && `${stats.slide} slayt`,
  ].filter(Boolean);
  return (
    <Sheet onClose={onClose} label="Belge seçenekleri">
      <div className="no-scrollbar overflow-y-auto px-5 pb-[calc(var(--safe-bottom)_+_16px)] pt-3">
        <div className="flex items-start gap-3">
          <FileBadge doc={doc} size={52} />
          <div className="min-w-0 flex-1 pt-0.5">
            <p className="break-all text-[15px] font-semibold leading-5">{doc.name}</p>
            <p className="mt-1 font-mono text-[11px] text-muted">
              {KIND_META[doc.kind].label} · {docCount(doc)} · {fmtSize(doc.size)}
              {doc.modified ? ` · ${doc.modified}` : ""}
            </p>
          </div>
          <IconButton icon={X} label="Kapat" size={36} onClick={onClose} />
        </div>
        {doc.remark && (
          <p className="mt-3 rounded-[12px] border border-amber/25 bg-amber/10 px-3 py-2 text-[12.5px] text-amber-ink">
            {doc.remark}
          </p>
        )}

        <p className="mb-2 mt-6 text-[13px] font-medium text-muted">
          Bu belgeyle ne yapmak istersin?
        </p>
        <div className="space-y-2">
          <button
            type="button"
            onClick={onRead}
            className="flex w-full items-start gap-3 rounded-[18px] border border-line bg-bg p-4 text-left transition hover:border-ink/25"
          >
            <span className="grid size-10 shrink-0 place-items-center rounded-[12px] border border-slate/25 bg-slate/10 text-slate-ink">
              <Eye size={19} strokeWidth={1.75} />
            </span>
            <span className="min-w-0 flex-1">
              <span className="block font-serif text-[18px] font-medium leading-6">
                Sadece Görüntüle
              </span>
              <span className="mt-0.5 block text-[13px] leading-[18px] text-muted">
                Defterlerine dokunmadan, dikkat dağıtmayan okuyucuda aç.
              </span>
            </span>
          </button>
          <button
            type="button"
            onClick={onImport}
            className="flex w-full items-start gap-3 rounded-[18px] border border-accent/40 bg-accent/5 p-4 text-left transition hover:bg-accent/10"
          >
            <span className="grid size-10 shrink-0 place-items-center rounded-[12px] bg-accent text-on-accent">
              <FilePlus2 size={19} strokeWidth={1.75} />
            </span>
            <span className="min-w-0 flex-1">
              <span className="block font-serif text-[18px] font-medium leading-6">
                Nota Ekle (Uyumlu Aktar)
              </span>
              <span className="mt-0.5 block text-[13px] leading-[18px] text-muted">
                Metin, formül, grafik ve tabloları düzenlenebilir bir nota dönüştür; üzerine kalemle
                çiz.
              </span>
              {facts.length > 0 && (
                <span className="mt-2 block font-mono text-[10.5px] text-accent-ink">
                  {facts.join(" · ")}
                </span>
              )}
            </span>
          </button>
        </div>
      </div>
    </Sheet>
  );
}

/* ---------- Mode B: smart notebook integration ---------- */

function Badge({ icon: Icon, label, on }: { icon: LucideIcon; label: string; on: boolean }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[12px] font-semibold ${
        on ? "border-sage/30 bg-sage/10 text-sage-ink" : "border-line text-muted/70"
      }`}
    >
      {on ? <Check size={12} strokeWidth={2.5} /> : <Icon size={12} strokeWidth={1.75} />}
      {label}
    </span>
  );
}

function ImportSheet({
  doc,
  onClose,
  onDone,
}: {
  doc: ImportedDoc;
  onClose: () => void;
  onDone: () => void;
}) {
  const s = useApp();
  const preview = useMemo(() => docToNote(doc), [doc]);
  const [target, setTarget] = useState<string>(s.activeNotebookId);
  const [newName, setNewName] = useState(baseName(doc.name).slice(0, 16));
  const font = CONTENT_FONTS.find((f) => f.id === s.contentFont)!;
  const { stats } = preview;

  const confirm = () => {
    const { title, blocks } = docToNote(doc); // fresh block ids per import
    const isNew = target === "new";
    const nbId = isNew ? s.addNotebook(newName.trim() || "İçe Aktarılan") : target;
    const paper = isNew ? "dotted" : (s.notebooks.find((n) => n.id === nbId)?.paper ?? "dotted");
    const id = s.addNote({
      notebookId: nbId,
      title,
      date: `14.10.2025 · ${nowClock()}`,
      paper,
      blocks,
    });
    s.addImport({
      name: doc.name,
      ext: doc.ext,
      noteId: id,
      notebookId: nbId,
      blocks: blocks.length,
      at: nowClock(),
    });
    s.setActiveNotebookId(nbId);
    s.openNote(id);
    s.notify(`Belge nota aktarıldı · ${blocks.length} blok`);
    onDone();
  };

  const previewRows = preview.blocks.slice(0, 6);

  return (
    <Sheet onClose={onClose} label="Nota ekle" full>
      <div className="flex items-start justify-between px-5 pb-3 pt-3">
        <div className="min-w-0">
          <h2 className="font-serif text-[24px] font-medium leading-8">Nota Ekle</h2>
          <p className="truncate font-mono text-[11px] text-muted">{doc.name}</p>
        </div>
        <IconButton icon={X} label="Kapat" size={36} onClick={onClose} />
      </div>

      <div className="no-scrollbar min-h-0 flex-1 overflow-y-auto px-5 pb-6">
        <p className="mb-2 mt-2 text-[12px] font-semibold text-muted">Hedef defter</p>
        <div role="radiogroup" className="space-y-1.5">
          {s.notebooks.map((n) => {
            const on = target === n.id;
            return (
              <button
                key={n.id}
                type="button"
                role="radio"
                aria-checked={on}
                onClick={() => setTarget(n.id)}
                className={`flex w-full items-center gap-3 rounded-[14px] border px-3 py-2 text-left transition ${
                  on ? "border-accent bg-accent/10" : "border-line bg-bg hover:border-ink/20"
                }`}
              >
                <NotebookCover variant={n.cover} compact className="w-7" />
                <span className="min-w-0 flex-1">
                  <span className="block truncate font-serif text-[16px] font-medium italic leading-5">
                    {n.title || "Adsız"}
                  </span>
                  <span className="font-mono text-[10.5px] text-muted">
                    {s.notes.filter((x) => x.notebookId === n.id).length} not
                  </span>
                </span>
                {on && <Check size={16} strokeWidth={2.5} className="text-accent-ink" />}
              </button>
            );
          })}
          <button
            type="button"
            role="radio"
            aria-checked={target === "new"}
            onClick={() => setTarget("new")}
            className={`flex w-full items-center gap-3 rounded-[14px] border border-dashed px-3 py-2.5 text-left transition ${
              target === "new" ? "border-accent bg-accent/10" : "border-ink/20 hover:border-ink/35"
            }`}
          >
            <span className="grid h-[37px] w-7 place-items-center rounded-[4px] border border-dashed border-ink/25 text-muted">
              <Plus size={14} />
            </span>
            <span className="flex-1 text-[14px] font-semibold">Yeni Defter Oluştur</span>
            {target === "new" && <Check size={16} strokeWidth={2.5} className="text-accent-ink" />}
          </button>
          {target === "new" && (
            <input
              autoFocus
              value={newName}
              maxLength={16}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="Defter adı"
              aria-label="Yeni defter adı"
              className="h-11 w-full rounded-[12px] border border-line bg-bg px-3 font-serif text-[17px] italic outline-none transition focus:border-accent focus:ring-2 focus:ring-accent/20"
            />
          )}
        </div>

        <p className="mb-2 mt-6 text-[12px] font-semibold text-muted">Korunacaklar</p>
        <div className="flex flex-wrap gap-1.5">
          <Badge
            icon={Sigma}
            label="Metin & Formüller Korunur"
            on={stats.text + stats.formula > 0}
          />
          <Badge
            icon={ImageIcon}
            label="Grafik & Görseller Korunur"
            on={stats.visual + stats.slide > 0}
          />
          <Badge icon={Table2} label="Tablolar Uyumlu Aktarılır" on={stats.table > 0} />
        </div>

        <p className="mb-2 mt-6 text-[12px] font-semibold text-muted">Önizleme</p>
        <div className="overflow-hidden rounded-[16px] border border-line bg-bg dot-grid">
          <div className="px-4 pb-3 pt-4">
            <p className="font-serif text-[19px] font-medium leading-6">{preview.title}</p>
            <div className="mt-3 space-y-2">
              {previewRows.map((b) => (
                <PreviewRow key={b.id} type={b.type} text={b.text || b.caption || ""} />
              ))}
              {preview.blocks.length > previewRows.length && (
                <p className="font-mono text-[10.5px] text-muted">
                  + {preview.blocks.length - previewRows.length} blok daha
                </p>
              )}
            </div>
          </div>
          <div className="flex items-center justify-between gap-3 border-t border-line bg-surface/80 px-4 py-2.5">
            <span className="text-[12px] text-muted">
              Metinler aktif yazı tipinle:{" "}
              <span
                className="text-ink"
                style={{ fontFamily: font.family, fontSize: 13 * font.scale }}
              >
                {font.label}
              </span>
            </span>
            <span className="shrink-0 font-mono text-[10.5px] text-muted">
              {preview.blocks.length} blok
            </span>
          </div>
        </div>
      </div>

      <div
        className="flex gap-2 border-t border-line bg-surface px-4 pt-3"
        style={{ paddingBottom: "calc(var(--safe-bottom) + 8px)" }}
      >
        <button
          type="button"
          onClick={onClose}
          className="h-12 rounded-full border border-line px-5 text-[14px] font-semibold transition hover:bg-sunken"
        >
          Vazgeç
        </button>
        <button
          type="button"
          onClick={confirm}
          className="flex h-12 flex-1 items-center justify-center gap-2 rounded-full bg-accent text-[15px] font-semibold text-on-accent transition hover:brightness-105 active:scale-[0.98]"
        >
          <FilePlus2 size={17} strokeWidth={1.75} />
          Nota Ekle
        </button>
      </div>
    </Sheet>
  );
}

const TYPE_LABEL: Record<string, string> = {
  h2: "Başlık",
  p: "Metin",
  bullet: "Madde",
  callout: "Not kutusu",
  formula: "Formül",
  figure: "Grafik",
  image: "Görsel",
  table: "Tablo",
  slide: "Slayt",
};

function PreviewRow({ type, text }: { type: string; text: string }) {
  const structured = ["formula", "figure", "image", "table", "slide"].includes(type);
  return (
    <div className="flex items-start gap-2.5">
      <span
        className={`mt-0.5 w-[68px] shrink-0 rounded-[6px] border px-1.5 py-px text-center font-mono text-[9.5px] uppercase tracking-[0.08em] ${
          structured ? "border-accent/30 bg-accent/10 text-accent-ink" : "border-line text-muted"
        }`}
      >
        {TYPE_LABEL[type] ?? type}
      </span>
      <span
        className={`min-w-0 flex-1 truncate ${type === "formula" ? "font-serif italic" : type === "h2" ? "font-serif font-medium" : "font-content"} text-[calc(14px*var(--content-scale))] leading-5 text-ink/85`}
      >
        {text || "—"}
      </span>
    </div>
  );
}
