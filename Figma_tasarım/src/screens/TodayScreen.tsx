import { useEffect, useState } from "react";
import {
  ArrowRight,
  ArrowUpRight,
  Cloud,
  CloudRain,
  CloudSun,
  Flame,
  GraduationCap,
  Palette,
  Pin,
  Plus,
  SlidersHorizontal,
  Sun,
  Trash2,
  Undo2,
} from "lucide-react";
import { Avatar, Card, Eyebrow, IconButton, Ring, TaskItem } from "../components/ui";
import { PvDiagram, SketchPad } from "../components/sketch";
import { ThemeToggle } from "../components/ThemeToggle";
import {
  HALF_WIDGETS,
  TODAY_DAY,
  TODAY_SUB,
  WIDGET_ORDER,
  firstName,
  fmtHour,
  useApp,
  type WidgetId,
} from "../store";

const greeting = () => {
  const h = new Date().getHours();
  return h < 12 ? "Günaydın" : h < 18 ? "İyi günler" : "İyi akşamlar";
};

export function TodayScreen() {
  const s = useApp();
  const todays = s.tasks.filter((t) => t.today);
  const done = todays.filter((t) => t.done).length;
  const left = todays.length - done;
  const visible = WIDGET_ORDER.filter((w) => s.widgets[w]);

  // Half-width widgets pair up in the bento grid; an unpaired one stretches to full width.
  const full: Partial<Record<WidgetId, boolean>> = {};
  let run: WidgetId[] = [];
  const flush = () => {
    if (run.length % 2 === 1) full[run[run.length - 1]] = true;
    run = [];
  };
  visible.forEach((w) => {
    if (HALF_WIDGETS.includes(w)) run.push(w);
    else {
      flush();
      full[w] = true;
    }
  });
  flush();

  const render = (w: WidgetId) => {
    const cls = full[w] ? "col-span-2" : "";
    switch (w) {
      case "progress":
        return <ProgressWidget key={w} className={cls} done={done} total={todays.length} />;
      case "countdown":
        return <CountdownWidget key={w} className={cls} />;
      case "sketch":
        return <SketchWidget key={w} className={cls} />;
      case "tasks":
        return <TasksWidget key={w} className={cls} />;
      case "habits":
        return <HabitsWidget key={w} className={cls} />;
      case "weather":
        return <WeatherWidget key={w} className={cls} />;
    }
  };

  return (
    <div className="no-scrollbar h-full overflow-y-auto pb-[180px] pt-safe">
      <header className="px-4 pb-6 pt-2">
        {/* Top bar: profile + date sit together below the status/island band */}
        <div className="flex items-center justify-between gap-3">
          <button
            type="button"
            onClick={() => s.setProfileOpen(true)}
            aria-label="Profil"
            className="-ml-1 flex min-w-0 items-center gap-3 rounded-full py-1 pl-1 pr-3 text-left transition hover:bg-sunken"
          >
            <Avatar
              name={s.profile?.name ?? "?"}
              color={s.profile?.color ?? "var(--accent)"}
              size={40}
            />
            <span className="min-w-0">
              <span className="block truncate text-[15px] font-bold leading-5">{TODAY_DAY}</span>
              <span className="block truncate font-mono text-[11px] leading-4 text-muted">
                {TODAY_SUB}
              </span>
            </span>
          </button>
          <div className="flex shrink-0 items-center gap-2">
            <ThemeToggle />
            <IconButton
              icon={Palette}
              label="Pano ve görünümü özelleştir"
              onClick={() => s.openStudio("board")}
            />
          </div>
        </div>
        <h1 className="mt-6 text-[34px] font-serif font-medium leading-10 tracking-[-0.015em] [overflow-wrap:anywhere]">
          {greeting()}, {firstName(s.profile?.name ?? "") || "dostum"}
        </h1>
        <p className="mt-1 -rotate-1 font-hand text-[22px] leading-6 text-accent-ink">
          {left > 0
            ? `bugün ${left} görev seni bekliyor`
            : todays.length
              ? "hepsi tamam, harikasın!"
              : "bugün için plan yok"}
        </p>
      </header>

      <div className="flex items-center justify-between px-4 pb-3">
        <Eyebrow>Panom · {visible.length} bileşen</Eyebrow>
        <button
          type="button"
          onClick={() => s.openStudio("board")}
          className="flex items-center gap-1.5 rounded-full px-2 py-1 text-[13px] font-semibold text-accent-ink transition hover:bg-accent/10"
        >
          <SlidersHorizontal size={14} />
          Düzenle
        </button>
      </div>

      <div className="grid grid-cols-2 gap-4 px-4">
        {visible.map(render)}
        {visible.length === 0 && (
          <Card className="col-span-2 flex flex-col items-center px-6 py-10 text-center">
            <p className="font-hand text-[26px] text-muted">panon bomboş</p>
            <p className="mt-1 text-[13px] text-muted">Bileşenleri Düzenle menüsünden aç.</p>
            <button
              type="button"
              onClick={() => s.openStudio("board")}
              className="mt-4 h-10 rounded-full bg-accent px-5 text-[13px] font-semibold text-on-accent"
            >
              Bileşen ekle
            </button>
          </Card>
        )}
      </div>
    </div>
  );
}

function ProgressWidget({
  done,
  total,
  className,
}: {
  done: number;
  total: number;
  className: string;
}) {
  const { sessions, profile } = useApp();
  const focus = sessions.reduce((a, x) => a + x.mins, 0);
  const goal = profile?.goal ?? 120;
  const ratio = total ? done / total : 0;
  return (
    <Card className={`flex flex-col p-4 ${className}`}>
      <div className="flex items-center justify-between">
        <Eyebrow>İlerleme</Eyebrow>
        <span className="font-mono text-[11px] text-muted">bugün</span>
      </div>
      <div className="relative mx-auto my-4 size-[104px]">
        <Ring value={ratio} size={104} stroke={5} />
        <div className="absolute inset-[11px]">
          <Ring value={focus / goal} size={82} stroke={5} color="var(--sage)">
            <span className="font-mono text-[19px] font-medium leading-6 tracking-[-0.04em] tabular-nums">
              {Math.round(ratio * 100)}%
            </span>
          </Ring>
        </div>
      </div>
      <div className="space-y-1 text-[12px] leading-4">
        <div className="flex items-center justify-between">
          <span className="flex items-center gap-1.5 text-muted">
            <span className="size-2 rounded-full bg-accent" />
            Görev
          </span>
          <span className="font-mono font-medium tabular-nums">
            {done}/{total}
          </span>
        </div>
        <div className="flex items-center justify-between">
          <span className="flex items-center gap-1.5 text-muted">
            <span className="size-2 rounded-full bg-sage" />
            Odak
          </span>
          <span className="font-mono font-medium">
            {focus}/{goal} dk
          </span>
        </div>
      </div>
    </Card>
  );
}

function CountdownWidget({ className }: { className: string }) {
  const [target] = useState(() => Date.now() + ((3 * 24 + 14) * 3600 + 22 * 60 + 9) * 1000);
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(id);
  }, []);
  const sec = Math.max(0, Math.floor((target - now) / 1000));
  const units = [
    { v: Math.floor(sec / 86400), l: "gün" },
    { v: Math.floor((sec % 86400) / 3600), l: "saat" },
    { v: Math.floor((sec % 3600) / 60), l: "dk" },
  ];
  return (
    <Card className={`flex flex-col p-4 ${className}`}>
      <div className="flex items-center justify-between">
        <span className="inline-flex items-center gap-1.5 rounded-full border border-amber/25 bg-amber/10 px-2 py-0.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-amber-ink">
          <span className="size-1.5 animate-pulse rounded-full bg-amber" />
          Vize
        </span>
        <GraduationCap size={16} className="text-muted" />
      </div>
      <h3 className="mt-3 text-[18px] font-serif font-medium leading-5">Organik Kimya</h3>
      <p className="mt-0.5 text-[12px] leading-4 text-muted">Cuma · Amfi 3 · 09:30</p>
      <div className="mt-auto grid grid-cols-3 gap-1.5 pt-3">
        {units.map((u) => (
          <div key={u.l} className="rounded-[10px] border border-line bg-bg py-2 text-center">
            <div className="font-mono text-[18px] font-semibold leading-6 tabular-nums">
              {String(u.v).padStart(2, "0")}
            </div>
            <div className="text-[10px] leading-3 text-muted">{u.l}</div>
          </div>
        ))}
      </div>
      <div className="mt-3">
        <div className="flex justify-between text-[11px] leading-4">
          <span className="text-muted">Hazırlık</span>
          <span className="font-mono font-medium">62%</span>
        </div>
        <div className="mt-1 h-1.5 overflow-hidden rounded-full bg-sunken">
          <div className="h-full w-[62%] rounded-full bg-amber" />
        </div>
      </div>
    </Card>
  );
}

const PAD_COLORS = [
  { c: "var(--accent)", n: "Mavi" },
  { c: "var(--accent)", n: "Mercan" },
  { c: "var(--ink)", n: "Mürekkep" },
];

function SketchWidget({ className }: { className: string }) {
  const s = useApp();
  const [color, setColor] = useState(PAD_COLORS[0].c);
  const sk = s.sketches.find((x) => x.id === s.pinnedSketchId) ?? s.sketches[0];
  if (!sk) return null;
  return (
    <Card className={`overflow-hidden ${className}`}>
      <div className="flex items-center justify-between gap-2 px-4 pb-3 pt-4">
        <div className="flex min-w-0 items-center gap-2">
          <div className="grid size-8 shrink-0 place-items-center rounded-[10px] border border-amber/20 bg-amber/10 text-amber-ink">
            <Pin size={15} strokeWidth={2} />
          </div>
          <div className="min-w-0">
            <h3 className="truncate text-[15px] font-serif font-medium leading-4">{sk.title}</h3>
            <p className="mt-0.5 font-mono text-[10px] leading-3 text-muted">
              sabitlendi · {sk.time}
            </p>
          </div>
        </div>
        <div className="flex shrink-0 items-center gap-0.5">
          {PAD_COLORS.map((p) => (
            <button
              key={p.n}
              type="button"
              aria-label={`${p.n} kalem`}
              aria-pressed={color === p.c}
              onClick={() => setColor(p.c)}
              className="grid size-7 place-items-center"
            >
              <span
                className="size-3.5 rounded-full"
                style={{
                  background: p.c,
                  boxShadow:
                    color === p.c ? `0 0 0 2px var(--surface), 0 0 0 3.5px ${p.c}` : "none",
                }}
              />
            </button>
          ))}
          <IconButton
            icon={Undo2}
            label="Geri al"
            size={32}
            ghost
            onClick={() => s.updateSketch(sk.id, (x) => ({ ...x, paths: x.paths.slice(0, -1) }))}
          />
          <IconButton
            icon={Trash2}
            label="Temizle"
            size={32}
            ghost
            onClick={() => s.updateSketch(sk.id, (x) => ({ ...x, paths: [] }))}
          />
        </div>
      </div>
      <div
        className="relative mx-2 overflow-hidden rounded-[14px] bg-sunken/70 dot-grid"
        style={{ aspectRatio: `${sk.w} / ${sk.h}` }}
      >
        <SketchPad
          viewBox={`0 0 ${sk.w} ${sk.h}`}
          paths={sk.paths}
          color={color}
          label="Hızlı eskiz alanı"
          onAdd={(d) => s.updateSketch(sk.id, (x) => ({ ...x, paths: [...x.paths, { d, color }] }))}
        >
          {sk.seed && <PvDiagram />}
        </SketchPad>
        <span className="pointer-events-none absolute bottom-2 right-3 font-mono text-[10px] text-muted">
          parmağınla çiz
        </span>
      </div>
      <button
        type="button"
        onClick={() => {
          s.openNote(null);
          s.setTab("notebooks");
        }}
        className="flex w-full items-center justify-between px-4 py-3 text-[12px] font-semibold text-muted transition hover:text-ink"
      >
        Tüm eskizler · {s.sketches.length}
        <ArrowUpRight size={14} />
      </button>
    </Card>
  );
}

function TasksWidget({ className }: { className: string }) {
  const s = useApp();
  const todays = s.tasks.filter((t) => t.today);
  const done = todays.filter((t) => t.done).length;
  return (
    <Card className={`px-4 pt-4 ${className}`}>
      <div className="flex items-center justify-between pb-1">
        <div className="flex items-center gap-2">
          <h3 className="text-[18px] font-serif font-medium leading-6">Bugünün Öncelikleri</h3>
          <span className="rounded-full bg-sunken px-2 py-0.5 font-mono text-[11px] text-muted">
            {done}/{todays.length}
          </span>
        </div>
        <button
          type="button"
          onClick={() => s.setTab("agenda")}
          className="flex items-center gap-1 text-[13px] font-semibold text-accent-ink"
        >
          Ajanda
          <ArrowRight size={14} />
        </button>
      </div>
      <div className="divide-y divide-line">
        {todays.map((t) => (
          <TaskItem
            key={t.id}
            title={t.title}
            done={t.done}
            kind={t.kind}
            priority={t.priority}
            time={t.start != null ? fmtHour(t.start) : undefined}
            onToggle={() => s.toggleTask(t.id)}
          />
        ))}
        {todays.length === 0 && (
          <p className="py-6 text-center font-hand text-[20px] text-muted">bugün için görev yok</p>
        )}
      </div>
      <button
        type="button"
        onClick={() => s.openQuickAdd({ mode: "task" })}
        className="-mx-4 flex w-[calc(100%+32px)] items-center gap-3 border-t border-line px-4 py-3 text-[14px] font-medium text-muted transition hover:bg-sunken/60 hover:text-ink"
      >
        <span className="grid size-[22px] place-items-center rounded-[7px] border-[1.5px] border-dashed border-muted/50">
          <Plus size={13} strokeWidth={2.5} />
        </span>
        Görev ekle
      </button>
    </Card>
  );
}

const HABITS = [
  { name: "Su · 2L", color: "var(--accent)" },
  { name: "Kitap", color: "var(--sage)" },
  { name: "Koşu", color: "var(--accent)" },
];
const WEEK = ["P", "S", "Ç", "P", "C", "C", "P"];

function HabitsWidget({ className }: { className: string }) {
  const [grid, setGrid] = useState<boolean[][]>([
    [true, true, false, false, false, false, false],
    [true, false, false, false, false, false, false],
    [false, true, false, false, false, false, false],
  ]);
  const streak = grid.flat().filter(Boolean).length;
  return (
    <Card className={`flex flex-col p-4 ${className}`}>
      <div className="flex items-center justify-between">
        <Eyebrow>Alışkanlık</Eyebrow>
        <span className="flex items-center gap-1 font-mono text-[11px] text-amber-ink">
          <Flame size={12} />
          {streak}
        </span>
      </div>
      <div className="mt-3 space-y-2.5">
        {HABITS.map((h, r) => (
          <div key={h.name}>
            <p className="text-[12px] font-semibold leading-4">{h.name}</p>
            <div className="mt-1 flex gap-1">
              {WEEK.map((d, c) => (
                <button
                  key={c}
                  type="button"
                  aria-label={`${h.name} · ${d}`}
                  aria-pressed={grid[r][c]}
                  onClick={() =>
                    setGrid((g) =>
                      g.map((row, ri) =>
                        ri === r ? row.map((v, ci) => (ci === c ? !v : v)) : row,
                      ),
                    )
                  }
                  className="size-4 rounded-[5px] transition-colors"
                  style={{
                    background: grid[r][c] ? h.color : "var(--sunken)",
                    outline: c === 1 ? "1px solid var(--line)" : undefined,
                  }}
                />
              ))}
            </div>
          </div>
        ))}
      </div>
    </Card>
  );
}

function WeatherWidget({ className }: { className: string }) {
  const hours = [
    { t: "12:00", icon: Sun, v: 19 },
    { t: "15:00", icon: CloudSun, v: 18 },
    { t: "18:00", icon: Cloud, v: 15 },
    { t: "21:00", icon: CloudRain, v: 12 },
  ];
  return (
    <Card className={`flex flex-col p-4 ${className}`}>
      <div className="flex items-center justify-between">
        <Eyebrow>Hava</Eyebrow>
        <span className="font-mono text-[11px] text-muted">Kampüs</span>
      </div>
      <div className="mt-3 flex items-center gap-2">
        <CloudSun size={36} strokeWidth={1.6} className="text-amber" />
        <span className="font-serif text-[36px] font-normal leading-9 tracking-[-0.02em]">18°</span>
      </div>
      <p className="text-[12px] text-muted">Parçalı bulutlu · akşam yağmur</p>
      <div className="mt-auto grid grid-cols-4 gap-1 pt-3">
        {hours.map((h) => (
          <div key={h.t} className="flex flex-col items-center gap-1 rounded-lg bg-sunken py-1.5">
            <span className="font-mono text-[9px] text-muted">{h.t.slice(0, 2)}</span>
            <h.icon size={14} className="text-muted" />
            <span className="text-[11px] font-semibold">{h.v}°</span>
          </div>
        ))}
      </div>
    </Card>
  );
}
