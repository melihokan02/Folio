import { useState, type FormEvent, type ReactNode } from "react";
import { FileText, FileUp, ListChecks, PenLine, Trash2, Undo2, X } from "lucide-react";
import { SampleRow } from "../components/FileBadge";
import { SAMPLES } from "../lib/samples";
import { ACCEPT, FORMAT_LIST } from "../lib/docTypes";
import {
  IconButton,
  KINDS,
  NotebookCover,
  Sheet,
  Switch,
  type Kind,
  type Priority,
} from "../components/ui";
import { SketchPad, type SketchPath } from "../components/sketch";
import {
  PAPER_LABELS,
  TODAY,
  fmtHour,
  nowClock,
  uid,
  useApp,
  type Paper,
  type QuickAddMode,
} from "../store";

const MODES = [
  { id: "task", label: "Görev", icon: ListChecks },
  { id: "sketch", label: "Eskiz", icon: PenLine },
  { id: "note", label: "Ders Notu", icon: FileText },
  { id: "doc", label: "Belge", icon: FileUp },
] as const;

const WEEK = [
  { d: "Pzt", n: 13 },
  { d: "Sal", n: 14 },
  { d: "Çar", n: 15 },
  { d: "Per", n: 16 },
  { d: "Cum", n: 17 },
  { d: "Cmt", n: 18 },
  { d: "Paz", n: 19 },
];

const inputCls =
  "h-12 w-full rounded-[14px] border border-line bg-bg px-4 text-[16px] font-medium outline-none transition placeholder:text-muted/70 focus:border-accent focus:ring-2 focus:ring-accent/20";
const primaryCls =
  "mt-6 h-12 w-full rounded-full bg-accent text-[15px] font-bold text-on-accent transition hover:brightness-110 active:scale-[0.98] disabled:opacity-40 disabled:shadow-none";

function Chip({
  on,
  onClick,
  color,
  children,
}: {
  on: boolean;
  onClick: () => void;
  color?: string;
  children: ReactNode;
}) {
  return (
    <button
      type="button"
      aria-pressed={on}
      onClick={onClick}
      className={`flex h-9 shrink-0 items-center gap-1.5 rounded-full border px-3 text-[13px] font-semibold transition ${
        on ? "border-accent bg-accent/10 text-accent-ink" : "border-line text-muted hover:text-ink"
      }`}
    >
      {color && <span className="size-2 rounded-full" style={{ background: color }} />}
      {children}
    </button>
  );
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="mt-5">
      <p className="mb-2 text-[12px] font-semibold text-muted">{label}</p>
      {children}
    </div>
  );
}

export function QuickAddSheet() {
  const s = useApp();
  const [mode, setMode] = useState<QuickAddMode>(s.quickAdd!.mode);
  return (
    <Sheet onClose={s.closeQuickAdd} label="Hızlı ekle">
      <div className="flex items-center justify-between px-4 pb-3 pt-3">
        <h2 className="text-[20px] font-serif font-medium leading-7">Hızlı Ekle</h2>
        <IconButton icon={X} label="Kapat" size={36} onClick={s.closeQuickAdd} />
      </div>
      <div className="px-4 pb-2">
        <div role="tablist" className="grid grid-cols-4 rounded-full bg-sunken p-1">
          {MODES.map((m) => (
            <button
              key={m.id}
              type="button"
              role="tab"
              aria-selected={mode === m.id}
              onClick={() => setMode(m.id)}
              className={`flex h-9 min-w-0 items-center justify-center gap-1 rounded-full text-[12.5px] font-semibold transition ${
                mode === m.id ? "bg-surface text-ink shadow-soft" : "text-muted hover:text-ink"
              }`}
            >
              <m.icon size={14} className="hidden shrink-0 min-[380px]:block" />
              <span className="truncate">{m.label}</span>
            </button>
          ))}
        </div>
      </div>
      <div className="no-scrollbar min-h-0 flex-1 overflow-y-auto px-4 pb-[calc(var(--safe-bottom)_+_20px)] pt-3">
        {mode === "task" && <TaskForm />}
        {mode === "sketch" && <SketchForm />}
        {mode === "note" && <NoteForm />}
        {mode === "doc" && <DocForm />}
      </div>
    </Sheet>
  );
}

function TaskForm() {
  const s = useApp();
  const preset = s.quickAdd!;
  const [title, setTitle] = useState("");
  const [kind, setKind] = useState<Kind>("study");
  const [priority, setPriority] = useState<Priority | undefined>();
  const [mins, setMins] = useState(30);
  const [scheduled, setScheduled] = useState(preset.start != null);
  const [time, setTime] = useState(fmtHour(preset.start ?? 15));
  const [day, setDay] = useState(preset.day ?? TODAY);
  const [today, setToday] = useState((preset.day ?? TODAY) === TODAY);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    const [hh, mm] = time.split(":").map(Number);
    const start = Math.min(Math.max(hh + Math.round((mm || 0) / 15) / 4, 8), 23 - mins / 60);
    s.addTask({
      title: title.trim(),
      done: false,
      kind,
      priority,
      mins,
      start: scheduled ? start : undefined,
      day: scheduled ? day : undefined,
      today,
    });
    s.closeQuickAdd();
    s.notify(scheduled ? `Görev eklendi · ${fmtHour(start)}` : "Görev eklendi");
  };

  return (
    <form onSubmit={submit}>
      <input
        autoFocus
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        placeholder="Ne yapılacak?"
        aria-label="Görev başlığı"
        className={inputCls}
      />
      <Field label="Kategori">
        <div className="flex flex-wrap gap-2">
          {(Object.keys(KINDS) as Kind[]).map((k) => (
            <Chip key={k} on={kind === k} onClick={() => setKind(k)} color={KINDS[k].color}>
              {KINDS[k].label}
            </Chip>
          ))}
        </div>
      </Field>
      <Field label="Öncelik">
        <div className="flex flex-wrap gap-2">
          {(
            [
              [undefined, "Yok"],
              ["low", "Düşük"],
              ["medium", "Orta"],
              ["high", "Yüksek"],
            ] as const
          ).map(([p, l]) => (
            <Chip key={l} on={priority === p} onClick={() => setPriority(p)}>
              {l}
            </Chip>
          ))}
        </div>
      </Field>
      <Field label="Tahmini süre">
        <div className="no-scrollbar -mx-4 flex gap-2 overflow-x-auto px-4">
          {[15, 30, 45, 60, 90, 120].map((m) => (
            <Chip key={m} on={mins === m} onClick={() => setMins(m)}>
              <span className="font-mono">{m}</span> dk
            </Chip>
          ))}
        </div>
      </Field>

      <div className="mt-6 divide-y divide-line rounded-[16px] border border-line">
        <div className="flex items-center justify-between gap-3 px-4 py-3">
          <div>
            <p className="text-[14px] font-semibold">Ajandaya yerleştir</p>
            <p className="text-[12px] text-muted">
              {scheduled
                ? `${WEEK.find((w) => w.n === day)?.d} ${day} Eki · ${time}`
                : "Planlanmamışlar listesine eklenir"}
            </p>
          </div>
          <Switch on={scheduled} onChange={setScheduled} label="Ajandaya yerleştir" />
        </div>
        {scheduled && (
          <div className="space-y-3 px-4 py-3">
            <div className="grid grid-cols-7 gap-1">
              {WEEK.map((w) => (
                <button
                  key={w.n}
                  type="button"
                  aria-pressed={day === w.n}
                  onClick={() => {
                    setDay(w.n);
                    if (w.n !== TODAY) setToday(false);
                  }}
                  className={`flex flex-col items-center rounded-[12px] py-1.5 transition ${
                    day === w.n ? "bg-ink text-bg" : "hover:bg-sunken"
                  }`}
                >
                  <span
                    className={`font-mono text-[9px] uppercase ${day === w.n ? "text-bg/65" : "text-muted"}`}
                  >
                    {w.d}
                  </span>
                  <span className="text-[14px] font-bold">{w.n}</span>
                </button>
              ))}
            </div>
            <label className="flex items-center justify-between">
              <span className="text-[13px] font-medium text-muted">Başlangıç saati</span>
              <input
                type="time"
                step={900}
                min="08:00"
                max="22:45"
                value={time}
                onChange={(e) => setTime(e.target.value)}
                className="h-10 rounded-[12px] border border-line bg-bg px-3 font-mono text-[16px] outline-none focus:border-accent"
              />
            </label>
          </div>
        )}
        <div className="flex items-center justify-between gap-3 px-4 py-3">
          <p className="text-[14px] font-semibold">Bugünün listesinde göster</p>
          <Switch on={today} onChange={setToday} label="Bugünün listesinde göster" />
        </div>
      </div>

      <button type="submit" disabled={!title.trim()} className={primaryCls}>
        Görevi ekle
      </button>
    </form>
  );
}

const SKETCH_COLORS = [
  { c: "var(--ink)", n: "Mürekkep" },
  { c: "var(--accent)", n: "Mavi" },
  { c: "var(--accent)", n: "Mercan" },
  { c: "var(--ochre)", n: "Kehribar" },
  { c: "var(--sage)", n: "Adaçayı" },
];

function SketchForm() {
  const s = useApp();
  const [title, setTitle] = useState("Hızlı eskiz");
  const [paths, setPaths] = useState<SketchPath[]>([]);
  const [color, setColor] = useState(SKETCH_COLORS[1].c);

  const save = () => {
    s.addSketch({ title: title.trim() || "Hızlı eskiz", time: nowClock(), w: 345, h: 220, paths });
    s.setWidget("sketch", true);
    s.closeQuickAdd();
    s.setTab("today");
    s.notify("Eskiz Bugün panosuna sabitlendi");
  };

  return (
    <div>
      <input
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        placeholder="Eskiz adı"
        aria-label="Eskiz adı"
        className={inputCls}
      />
      <div
        className="relative mt-4 w-full overflow-hidden rounded-[18px] border border-line bg-sunken/60 dot-grid"
        style={{ aspectRatio: "345 / 220" }}
      >
        <SketchPad
          viewBox="0 0 345 220"
          paths={paths}
          color={color}
          label="Eskiz alanı"
          onAdd={(d) => setPaths((p) => [...p, { d, color }])}
        />
        {paths.length === 0 && (
          <p className="pointer-events-none absolute inset-0 grid place-items-center font-hand text-[24px] text-muted">
            buraya çiz
          </p>
        )}
      </div>
      <div className="mt-3 flex items-center justify-between">
        <div className="flex gap-1">
          {SKETCH_COLORS.map((p) => (
            <button
              key={p.n}
              type="button"
              aria-label={p.n}
              aria-pressed={color === p.c}
              onClick={() => setColor(p.c)}
              className="grid size-8 place-items-center"
            >
              <span
                className="size-5 rounded-full"
                style={{
                  background: p.c,
                  boxShadow:
                    color === p.c
                      ? `0 0 0 2px var(--surface), 0 0 0 4px ${p.c}`
                      : "inset 0 0 0 1px rgb(0 0 0/0.08)",
                }}
              />
            </button>
          ))}
        </div>
        <div className="flex gap-1">
          <IconButton
            icon={Undo2}
            label="Geri al"
            size={36}
            onClick={() => setPaths((p) => p.slice(0, -1))}
          />
          <IconButton icon={Trash2} label="Temizle" size={36} onClick={() => setPaths([])} />
        </div>
      </div>
      <button type="button" disabled={paths.length === 0} onClick={save} className={primaryCls}>
        Kaydet ve panoya sabitle
      </button>
    </div>
  );
}

function NoteForm() {
  const s = useApp();
  const [title, setTitle] = useState("");
  const [nbId, setNbId] = useState(s.activeNotebookId);
  const nb = s.notebooks.find((n) => n.id === nbId) ?? s.notebooks[0];
  const [paper, setPaper] = useState<Paper>(nb.paper);
  const [first, setFirst] = useState("");

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const id = s.addNote({
      notebookId: nb.id,
      title: title.trim() || "Adsız not",
      date: `14.10.2025 · ${nowClock()}`,
      paper,
      blocks: [{ id: uid(), type: "p", text: first }],
    });
    s.setActiveNotebookId(nb.id);
    s.closeQuickAdd();
    s.openNote(id);
    s.notify("Ders notu oluşturuldu");
  };

  return (
    <form onSubmit={submit}>
      <input
        autoFocus
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        placeholder="Ders konusu (ör. Hafta 6 · Gibbs Enerjisi)"
        aria-label="Not başlığı"
        className={inputCls}
      />
      <Field label="Defter">
        <div className="no-scrollbar -mx-4 flex gap-2 overflow-x-auto px-4">
          {s.notebooks.map((n) => (
            <button
              key={n.id}
              type="button"
              aria-pressed={n.id === nb.id}
              onClick={() => {
                setNbId(n.id);
                setPaper(n.paper);
              }}
              className={`flex h-11 shrink-0 items-center gap-2 rounded-[14px] border pl-1.5 pr-3 text-[13px] font-semibold transition ${
                n.id === nb.id
                  ? "border-accent bg-accent/10 text-accent-ink"
                  : "border-line text-muted hover:text-ink"
              }`}
            >
              <NotebookCover variant={n.cover} compact className="w-6" />
              {n.title || "Adsız"}
            </button>
          ))}
        </div>
      </Field>
      <Field label="Kâğıt">
        <div className="flex flex-wrap gap-2">
          {(Object.keys(PAPER_LABELS) as Paper[]).map((p) => (
            <Chip key={p} on={paper === p} onClick={() => setPaper(p)}>
              {PAPER_LABELS[p]}
            </Chip>
          ))}
        </div>
      </Field>
      <Field label="İlk satır (isteğe bağlı)">
        <textarea
          value={first}
          onChange={(e) => setFirst(e.target.value)}
          rows={3}
          placeholder="Hocanın ilk cümlesi, bir tanım, bir soru…"
          className="w-full resize-none rounded-[14px] border border-line bg-bg px-4 py-3 note-body outline-none transition placeholder:text-muted/70 focus:border-accent focus:ring-2 focus:ring-accent/20"
        />
      </Field>
      <button type="submit" className={primaryCls}>
        Notu oluştur ve aç
      </button>
    </form>
  );
}

/** Hands a file or sample off to the İçe Aktar screen, which runs the view/import flow. */
function DocForm() {
  const s = useApp();
  const pick = (inc: { file?: File; doc?: (typeof SAMPLES)[number] }) => {
    s.setIncoming(inc);
    s.closeQuickAdd();
    s.setTab("import");
  };
  return (
    <div>
      <label className="flex cursor-pointer items-center gap-3 rounded-[18px] border border-dashed border-ink/20 bg-bg p-4 transition hover:border-ink/35">
        <input
          type="file"
          accept={ACCEPT}
          className="sr-only"
          onChange={(e) => {
            const f = e.target.files?.[0];
            if (f) pick({ file: f });
          }}
        />
        <span className="grid size-11 shrink-0 place-items-center rounded-[14px] border border-accent/25 bg-accent/10 text-accent-ink">
          <FileUp size={20} strokeWidth={1.75} />
        </span>
        <span className="min-w-0">
          <span className="block font-serif text-[17px] font-medium leading-6">Belge seç</span>
          <span className="block truncate font-mono text-[10.5px] text-muted">
            {FORMAT_LIST.join(" ")}
          </span>
        </span>
      </label>
      <p className="mb-2 mt-5 text-[12px] font-semibold text-muted">Örnek Dosyalarla Dene</p>
      <div className="space-y-2">
        {SAMPLES.map((d) => (
          <SampleRow key={d.id} doc={d} onClick={() => pick({ doc: d })} />
        ))}
      </div>
    </div>
  );
}
