import { useEffect, useMemo, useRef, useState, type DragEvent } from "react";
import {
  Check,
  ChevronDown,
  Clock,
  GripVertical,
  Hand,
  MapPin,
  Minus,
  Play,
  Plus,
  Trash2,
  Undo2,
  X,
} from "lucide-react";
import {
  Eyebrow,
  Fab,
  IconButton,
  KINDS,
  PriorityBadge,
  Sheet,
  tint,
  type Kind,
} from "../components/ui";
import { ThemeToggle } from "../components/ThemeToggle";
import { NOW, TODAY, fmtHour, useApp, type Task } from "../store";

const HOUR = 64;
const START = 8;
const END = 23;
const OFFSET = 12;

type AgendaEvent = {
  id: string;
  day: number;
  title: string;
  start: number;
  end: number;
  kind: Kind;
  meta?: string;
  note?: string;
};

const EVENTS: AgendaEvent[] = [
  {
    id: "e1",
    day: 13,
    title: "Lineer Cebir",
    start: 10,
    end: 11.75,
    kind: "lecture",
    meta: "B204 · Dr. Aydın",
  },
  { id: "e2", day: 13, title: "Fizik Lab", start: 14, end: 16, kind: "lecture", meta: "Lab 1" },
  { id: "e3", day: 13, title: "Spor salonu", start: 18, end: 19, kind: "personal" },
  {
    id: "e4",
    day: 14,
    title: "Sabah koşusu",
    start: 8.25,
    end: 9,
    kind: "personal",
    meta: "Kampüs parkuru",
  },
  {
    id: "e5",
    day: 14,
    title: "Lineer Cebir",
    start: 10,
    end: 11.75,
    kind: "lecture",
    meta: "B204 · Dr. Aydın",
    note: "Özdeğerler konusu · ödev 5 dağıtılacak.",
  },
  {
    id: "e6",
    day: 14,
    title: "Öğle yemeği",
    start: 12,
    end: 13,
    kind: "personal",
    meta: "Zeynep ile",
  },
  {
    id: "e7",
    day: 14,
    title: "Organik Kimya Lab",
    start: 16,
    end: 17.5,
    kind: "lecture",
    meta: "Lab 2",
    note: "Önlük ve gözlük getir.",
  },
  {
    id: "e8",
    day: 14,
    title: "Vize tekrarı",
    start: 19,
    end: 20.5,
    kind: "study",
    meta: "Flash kartlar",
  },
  { id: "e9", day: 14, title: "Kitap okuma", start: 21.5, end: 22.5, kind: "personal" },
  {
    id: "e10",
    day: 15,
    title: "Termodinamik",
    start: 9,
    end: 10.75,
    kind: "lecture",
    meta: "Amfi 1",
  },
  {
    id: "e11",
    day: 15,
    title: "Proje toplantısı",
    start: 13,
    end: 14,
    kind: "study",
    meta: "Kütüphane 3. kat",
  },
  { id: "e12", day: 15, title: "Yoga", start: 18.5, end: 19.5, kind: "personal" },
  {
    id: "e13",
    day: 16,
    title: "Lineer Cebir",
    start: 10,
    end: 11.75,
    kind: "lecture",
    meta: "B204",
  },
  { id: "e14", day: 16, title: "Kütüphane çalışması", start: 14, end: 17, kind: "study" },
  { id: "e15", day: 16, title: "Sinema", start: 20, end: 22, kind: "personal", meta: "Kadıköy" },
  {
    id: "e16",
    day: 17,
    title: "Organik Kimya Vizesi",
    start: 9.5,
    end: 11.5,
    kind: "deadline",
    meta: "Amfi 3",
    note: "Kimlik kartını unutma.",
  },
  { id: "e17", day: 17, title: "Kutlama yemeği", start: 19, end: 21, kind: "personal" },
  { id: "e18", day: 18, title: "Kahvaltı", start: 10, end: 11.5, kind: "personal" },
  { id: "e19", day: 18, title: "Haftalık plan", start: 17, end: 17.5, kind: "study" },
];

const DAYS = [
  { d: "Pzt", n: 13 },
  { d: "Sal", n: 14 },
  { d: "Çar", n: 15 },
  { d: "Per", n: 16 },
  { d: "Cum", n: 17 },
  { d: "Cmt", n: 18 },
  { d: "Paz", n: 19 },
];
const DAY_NAMES: Record<number, string> = {
  13: "Pazartesi",
  14: "Salı",
  15: "Çarşamba",
  16: "Perşembe",
  17: "Cuma",
  18: "Cumartesi",
  19: "Pazar",
};

type Item = {
  id: string;
  title: string;
  start: number;
  end: number;
  kind: Kind;
  meta?: string;
  task?: Task;
  event?: AgendaEvent;
};

/** Assigns overlapping blocks to side-by-side lanes. */
function layoutLanes(items: Item[]) {
  const sorted = [...items].sort((a, b) => a.start - b.start || b.end - a.end);
  const laneEnds: number[] = [];
  const lane = new Map<Item, number>();
  for (const it of sorted) {
    let l = laneEnds.findIndex((e) => e <= it.start + 1e-6);
    if (l === -1) {
      l = laneEnds.length;
      laneEnds.push(it.end);
    } else laneEnds[l] = it.end;
    lane.set(it, l);
  }
  return sorted.map((it) => {
    const overlapping = sorted.filter((o) => o.start < it.end && o.end > it.start);
    return { it, lane: lane.get(it)!, cols: Math.max(...overlapping.map((o) => lane.get(o)!)) + 1 };
  });
}

export function AgendaScreen() {
  const s = useApp();
  const [day, setDay] = useState(TODAY);
  const [events, setEvents] = useState(EVENTS);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [dragId, setDragId] = useState<string | null>(null);
  const [hover, setHover] = useState<number | null>(null);
  const [detailId, setDetailId] = useState<string | null>(null);
  // Short screens (iPhone SE, compact Androids) start with the drawer folded to keep the timeline usable.
  const [collapsed, setCollapsed] = useState(() => window.innerHeight < 700);
  const scrollRef = useRef<HTMLDivElement>(null);
  const gridRef = useRef<HTMLDivElement>(null);

  const loose = s.tasks.filter((t) => t.start == null && !t.done);
  const pending = s.tasks.find((t) => t.id === (dragId ?? selectedId));

  const itemsFor = (n: number): Item[] => [
    ...events
      .filter((e) => e.day === n)
      .map((e) => ({
        id: e.id,
        title: e.title,
        start: e.start,
        end: e.end,
        kind: e.kind,
        meta: e.meta,
        event: e,
      })),
    ...s.tasks
      .filter((t) => t.start != null && t.day === n)
      .map((t) => ({
        id: t.id,
        title: t.title,
        start: t.start!,
        end: t.start! + t.mins / 60,
        kind: t.kind,
        task: t,
      })),
  ];
  const items = useMemo(() => itemsFor(day), [events, s.tasks, day]); // eslint-disable-line react-hooks/exhaustive-deps
  const laid = layoutLanes(items);
  const detail = items.find((i) => i.id === detailId) ?? null;

  useEffect(() => {
    const el = scrollRef.current;
    if (!el) return;
    const first = day === TODAY ? NOW - 1.25 : Math.min(9, ...items.map((i) => i.start)) - 0.5;
    el.scrollTo({ top: Math.max(0, (first - START) * HOUR), behavior: "smooth" });
  }, [day]); // eslint-disable-line react-hooks/exhaustive-deps

  const hourAt = (clientY: number) => {
    const r = gridRef.current!.getBoundingClientRect();
    const h = START + (clientY - r.top - OFFSET) / HOUR;
    const dur = (pending?.mins ?? 60) / 60;
    return Math.min(Math.max(Math.floor(h * 4) / 4, START), END - dur);
  };

  const schedule = (task: Task, start: number) => {
    s.updateTask(task.id, { start, day });
    setSelectedId(null);
    setHover(null);
    s.notify(`${fmtHour(start)} · ${task.title} planlandı`);
  };

  const shift = (it: Item, delta: number) => {
    const dur = it.end - it.start;
    const start = Math.min(Math.max(it.start + delta, START), END - dur);
    if (it.task) s.updateTask(it.task.id, { start });
    else setEvents((es) => es.map((e) => (e.id === it.id ? { ...e, start, end: start + dur } : e)));
  };

  return (
    <div className="flex h-full flex-col pt-safe">
      <header className="flex items-end justify-between px-4 pb-4 pt-2">
        <div>
          <Eyebrow>Ekim 2025 · 42. hafta</Eyebrow>
          <h1 className="mt-1 flex items-center gap-2 text-[30px] font-serif font-medium leading-10 tracking-[-0.015em]">
            {DAY_NAMES[day]}
            {day === TODAY && (
              <span className="rounded-full border border-coral/25 bg-coral/10 px-2 py-0.5 font-sans text-[11px] font-semibold tracking-normal text-coral-ink">
                Bugün
              </span>
            )}
          </h1>
        </div>
        <div className="flex gap-2">
          {day !== TODAY && (
            <button
              type="button"
              onClick={() => setDay(TODAY)}
              className="h-10 rounded-full border border-line bg-surface px-4 text-[13px] font-semibold shadow-soft transition hover:bg-sunken"
            >
              Bugün
            </button>
          )}
          <ThemeToggle />
        </div>
      </header>

      <div className="grid grid-cols-7 gap-1 px-4" role="tablist" aria-label="Hafta">
        {DAYS.map((d) => {
          const on = d.n === day;
          const kinds = [...new Set(itemsFor(d.n).map((i) => i.kind))].slice(0, 3);
          return (
            <button
              key={d.n}
              type="button"
              role="tab"
              aria-selected={on}
              onClick={() => setDay(d.n)}
              className={`flex flex-col items-center gap-1 rounded-2xl py-2 transition-all duration-200 ${
                on ? "bg-ink text-bg" : "hover:bg-sunken"
              }`}
            >
              <span
                className={`font-mono text-[10px] uppercase tracking-wider ${on ? "text-bg/65" : "text-muted"}`}
              >
                {d.d}
              </span>
              <span className="font-serif text-[19px] font-medium leading-6">{d.n}</span>
              <span className="flex h-1.5 gap-[3px]">
                {kinds.map((k) => (
                  <span
                    key={k}
                    className="size-1.5 rounded-full"
                    style={{ background: on ? "var(--bg)" : KINDS[k].color }}
                  />
                ))}
              </span>
            </button>
          );
        })}
      </div>

      <div className="flex items-center gap-4 px-4 pb-2 pt-4">
        {(["lecture", "study", "personal", "deadline"] as Kind[]).map((k) => (
          <span key={k} className="flex items-center gap-1.5 text-[12px] font-medium text-muted">
            <span className="size-2 rounded-[3px]" style={{ background: KINDS[k].color }} />
            {KINDS[k].label}
          </span>
        ))}
      </div>

      <div ref={scrollRef} className="no-scrollbar relative min-h-0 flex-1 overflow-y-auto">
        {items.length === 0 && (
          <p className="pointer-events-none sticky top-3 z-20 mx-auto w-fit rounded-full border border-line bg-surface px-4 py-1.5 font-hand text-[18px] text-muted shadow-soft">
            boş bir gün · eklemek için bir saate dokun
          </p>
        )}
        <div
          ref={gridRef}
          className="relative cursor-copy"
          style={{ height: (END - START) * HOUR + OFFSET * 2 }}
          onClick={(e) => {
            const h = hourAt(e.clientY);
            const sel = s.tasks.find((t) => t.id === selectedId);
            if (sel) schedule(sel, h);
            else s.openQuickAdd({ mode: "task", start: h, day });
          }}
          onPointerMove={(e) =>
            selectedId && e.pointerType === "mouse" && setHover(hourAt(e.clientY))
          }
          onPointerLeave={() => !dragId && setHover(null)}
          onDragOver={(e: DragEvent) => {
            e.preventDefault();
            setHover(hourAt(e.clientY));
          }}
          onDragLeave={() => setHover(null)}
          onDrop={(e) => {
            e.preventDefault();
            const t = s.tasks.find((x) => x.id === dragId);
            if (t) schedule(t, hourAt(e.clientY));
            setDragId(null);
          }}
        >
          {Array.from({ length: END - START + 1 }, (_, i) => {
            const top = OFFSET + i * HOUR;
            return (
              <div key={i} className="pointer-events-none">
                <span
                  className="absolute left-4 w-10 -translate-y-1/2 font-mono text-[11px] text-muted"
                  style={{ top }}
                >
                  {fmtHour(START + i)}
                </span>
                <div
                  className="absolute left-[60px] right-0 border-t border-line"
                  style={{ top }}
                />
                {i < END - START && (
                  <div
                    className="absolute left-[60px] right-0 border-t border-dashed border-line/70"
                    style={{ top: top + HOUR / 2 }}
                  />
                )}
              </div>
            );
          })}

          {laid.map(({ it, lane, cols }) => {
            const k = KINDS[it.kind];
            const h = (it.end - it.start) * HOUR - 3;
            const short = it.end - it.start <= 0.5;
            const done = it.task?.done;
            return (
              <button
                key={it.id}
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  setDetailId(it.id);
                }}
                className={`absolute overflow-hidden rounded-l-[3px] rounded-r-[10px] border-l-[3px] px-3 text-left transition hover:brightness-[0.98] active:scale-[0.99] ${
                  short ? "flex items-center gap-2" : "py-2"
                } ${done ? "opacity-60" : ""}`}
                style={{
                  top: OFFSET + (it.start - START) * HOUR + 1.5,
                  height: h,
                  left: `calc(64px + (100% - 80px) * ${lane / cols})`,
                  width: `calc((100% - 80px) / ${cols} - 4px)`,
                  borderLeftColor: k.color,
                  background: tint(k.color, 12),
                }}
              >
                <p
                  className={`flex min-w-0 items-center gap-1 text-[13px] font-semibold leading-[18px] ${short ? "flex-1" : ""}`}
                >
                  {it.task && (
                    <span
                      className="grid size-3.5 shrink-0 place-items-center rounded-[4px] border"
                      style={{ borderColor: k.color, background: done ? k.color : "transparent" }}
                    >
                      {done && <Check size={10} strokeWidth={3} className="text-bg" />}
                    </span>
                  )}
                  <span className={`truncate ${done ? "line-through" : ""}`}>{it.title}</span>
                </p>
                <p className="truncate font-mono text-[11px] leading-4" style={{ color: k.ink }}>
                  {fmtHour(it.start)}–{fmtHour(it.end)}
                </p>
                {!short && it.meta && h > 64 && (
                  <p className="mt-1 flex items-center gap-1 truncate text-[11px] text-muted">
                    <MapPin size={11} className="shrink-0" />
                    {it.meta}
                  </p>
                )}
              </button>
            );
          })}

          {day === TODAY && (
            <div
              className="pointer-events-none absolute left-2 right-0 z-10 flex items-center"
              style={{ top: OFFSET + (NOW - START) * HOUR }}
            >
              <span className="-translate-y-px rounded-md bg-coral px-1 py-px font-mono text-[10px] font-semibold text-on-accent">
                {fmtHour(NOW)}
              </span>
              <span className="size-2 rounded-full bg-coral" />
              <span className="h-px flex-1 bg-coral" />
            </div>
          )}

          {hover !== null && pending && (
            <div
              className="pointer-events-none absolute left-[64px] right-4 z-20 flex items-start rounded-[12px] border-2 border-dashed px-3 py-1.5 font-mono text-[11px] font-medium"
              style={{
                top: OFFSET + (hover - START) * HOUR,
                height: (pending.mins / 60) * HOUR - 2,
                borderColor: KINDS[pending.kind].color,
                color: KINDS[pending.kind].ink,
                background: tint(KINDS[pending.kind].color, 10),
              }}
            >
              Buraya bırak · {fmtHour(hover)}
            </div>
          )}
        </div>
      </div>

      <section
        aria-label="Planlanmamış görevler"
        className="relative z-20 shrink-0 rounded-t-[28px] border-t border-line bg-surface pt-2 shadow-[0_-12px_32px_-12px_var(--sh2)]"
        style={{ paddingBottom: "calc(var(--safe-bottom) + 64px)" }}
      >
        <Fab
          className="absolute bottom-[calc(100%+16px)] right-4"
          onClick={() => s.openQuickAdd({ mode: "task", day })}
        />
        <div className="mx-auto h-1 w-10 rounded-full bg-line" />
        <div className="flex items-center justify-between gap-2 px-4 pb-3 pt-3">
          <button
            type="button"
            aria-expanded={!collapsed}
            onClick={() => setCollapsed((c) => !c)}
            className="flex items-center gap-2"
          >
            <h3 className="text-[17px] font-serif font-medium leading-5">Planlanmamış</h3>
            <span className="rounded-full bg-sunken px-2 py-0.5 font-mono text-[11px] text-muted">
              {loose.length}
            </span>
            <ChevronDown
              size={16}
              className={`text-muted transition-transform ${collapsed ? "rotate-180" : ""}`}
            />
          </button>
          {selectedId ? (
            <button
              type="button"
              onClick={() => {
                setSelectedId(null);
                setHover(null);
              }}
              className="flex items-center gap-1 font-mono text-[11px] font-medium text-accent-ink"
            >
              çizelgede bir saate dokun
              <X size={12} />
            </button>
          ) : (
            <span className="flex items-center gap-1 font-mono text-[11px] text-muted">
              <Hand size={12} />
              sürükle ya da seç
            </span>
          )}
        </div>
        <div
          className={`no-scrollbar flex gap-2 overflow-x-auto px-4 pb-1 pt-1 ${collapsed ? "hidden" : ""}`}
        >
          {loose.length === 0 && (
            <p className="flex h-[92px] w-full items-center justify-center rounded-2xl border border-dashed border-line font-hand text-[20px] text-muted">
              her şey planlandı!
            </p>
          )}
          {loose.map((l) => {
            const sel = selectedId === l.id;
            return (
              <button
                key={l.id}
                type="button"
                draggable
                aria-pressed={sel}
                onDragStart={(e) => {
                  e.dataTransfer.setData("text/plain", l.id);
                  e.dataTransfer.effectAllowed = "move";
                  setDragId(l.id);
                }}
                onDragEnd={() => {
                  setDragId(null);
                  setHover(null);
                }}
                onClick={() => {
                  setSelectedId(sel ? null : l.id);
                  setHover(null);
                }}
                className={`w-[136px] shrink-0 cursor-grab rounded-2xl border p-3 text-left transition active:cursor-grabbing ${
                  sel
                    ? "-translate-y-0.5 border-accent bg-accent/10 shadow-soft"
                    : "border-line bg-bg hover:-translate-y-0.5 hover:shadow-soft"
                } ${dragId === l.id ? "opacity-40" : ""}`}
              >
                <div className="flex items-center justify-between">
                  <span
                    className="h-1 w-6 rounded-full"
                    style={{ background: KINDS[l.kind].color }}
                  />
                  {sel ? (
                    <Check size={14} strokeWidth={3} className="text-accent-ink" />
                  ) : (
                    <GripVertical size={14} className="text-muted" />
                  )}
                </div>
                <p className="mt-2 line-clamp-2 h-9 text-[13px] font-semibold leading-[18px]">
                  {l.title}
                </p>
                <p className="mt-1 font-mono text-[11px] text-muted">
                  {l.mins} dk · {KINDS[l.kind].label}
                </p>
              </button>
            );
          })}
        </div>
      </section>

      {detail && (
        <Sheet onClose={() => setDetailId(null)} label={detail.title}>
          <div className="no-scrollbar overflow-y-auto px-5 pb-[calc(var(--safe-bottom)_+_24px)] pt-3">
            <div className="flex items-center justify-between">
              <span
                className="inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[12px] font-semibold"
                style={{
                  background: tint(KINDS[detail.kind].color, 10),
                  borderColor: tint(KINDS[detail.kind].color, 24),
                  color: KINDS[detail.kind].ink,
                }}
              >
                <span
                  className="size-2 rounded-full"
                  style={{ background: KINDS[detail.kind].color }}
                />
                {KINDS[detail.kind].label}
                {detail.task && " · Görev"}
              </span>
              <IconButton icon={X} label="Kapat" size={36} onClick={() => setDetailId(null)} />
            </div>
            <h2
              className={`mt-3 text-[24px] font-serif font-medium leading-8 tracking-[-0.01em] ${
                detail.task?.done ? "text-muted line-through" : ""
              }`}
            >
              {detail.title}
            </h2>
            <div className="mt-3 space-y-2 text-[14px]">
              <p className="flex items-center gap-2 text-muted">
                <Clock size={15} />
                {DAY_NAMES[day]} ·{" "}
                <span className="font-mono text-ink">
                  {fmtHour(detail.start)}–{fmtHour(detail.end)}
                </span>
                <span className="font-mono text-[12px]">
                  ({Math.round((detail.end - detail.start) * 60)} dk)
                </span>
              </p>
              {detail.meta && (
                <p className="flex items-center gap-2 text-muted">
                  <MapPin size={15} />
                  {detail.meta}
                </p>
              )}
              {detail.task?.priority && <PriorityBadge priority={detail.task.priority} />}
              {detail.event?.note && (
                <p className="rounded-[14px] bg-sunken px-3 py-2.5 text-[14px] leading-[22px]">
                  {detail.event.note}
                </p>
              )}
            </div>

            <div className="mt-5 flex items-center justify-between rounded-[16px] border border-line p-2 pl-4">
              <span className="text-[13px] font-semibold">Zamanı kaydır</span>
              <div className="flex gap-1">
                <button
                  type="button"
                  onClick={() => shift(detail, -0.25)}
                  className="flex h-9 items-center gap-1 rounded-full bg-sunken px-3 font-mono text-[12px] font-medium transition hover:bg-line"
                >
                  <Minus size={13} /> 15 dk
                </button>
                <button
                  type="button"
                  onClick={() => shift(detail, 0.25)}
                  className="flex h-9 items-center gap-1 rounded-full bg-sunken px-3 font-mono text-[12px] font-medium transition hover:bg-line"
                >
                  <Plus size={13} /> 15 dk
                </button>
              </div>
            </div>

            {detail.task ? (
              <div className="mt-3 grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => s.toggleTask(detail.task!.id)}
                  className="flex h-12 items-center justify-center gap-2 rounded-full border border-line text-[14px] font-semibold transition hover:bg-sunken"
                >
                  <Check size={16} />
                  {detail.task.done ? "Geri al" : "Tamamlandı"}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    s.startFocus(detail.task!.id);
                    setDetailId(null);
                  }}
                  className="flex h-12 items-center justify-center gap-2 rounded-full bg-accent text-[14px] font-semibold text-on-accent transition hover:brightness-110"
                >
                  <Play size={15} fill="currentColor" strokeWidth={0} />
                  Odakta başlat
                </button>
                <button
                  type="button"
                  onClick={() => {
                    s.updateTask(detail.task!.id, { start: undefined, day: undefined });
                    setDetailId(null);
                    s.notify("Görev planlanmamışlara taşındı");
                  }}
                  className="col-span-2 flex h-11 items-center justify-center gap-2 rounded-full text-[13px] font-semibold text-muted transition hover:bg-sunken hover:text-ink"
                >
                  <Undo2 size={15} />
                  Plandan çıkar
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => {
                  setEvents((es) => es.filter((e) => e.id !== detail.id));
                  setDetailId(null);
                  s.notify("Etkinlik silindi");
                }}
                className="mt-3 flex h-12 w-full items-center justify-center gap-2 rounded-full border border-line text-[14px] font-semibold text-coral-ink transition hover:bg-coral/10"
              >
                <Trash2 size={16} />
                Etkinliği sil
              </button>
            )}
          </div>
        </Sheet>
      )}
    </div>
  );
}
