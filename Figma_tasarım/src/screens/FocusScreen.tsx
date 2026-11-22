import { useEffect, useState } from "react";
import {
  BellOff,
  BookOpen,
  Check,
  ChevronDown,
  CircleCheck,
  CloudRain,
  Coffee,
  Pause,
  Play,
  RotateCcw,
  SkipForward,
  Trees,
  Volume2,
  Waves,
  X,
} from "lucide-react";
import { Card, Eyebrow, IconButton, KINDS, Sheet, Switch } from "../components/ui";
import { chime, useAmbient, type SoundId } from "../components/ambient";
import { nowClock, useApp } from "../store";

const MODES = [
  { id: "focus", label: "Odak", mins: 25 },
  { id: "short", label: "Kısa Mola", mins: 5 },
  { id: "long", label: "Uzun Mola", mins: 15 },
] as const;
type Mode = (typeof MODES)[number]["id"];

const SOUNDS: { id: SoundId; label: string; icon: typeof CloudRain }[] = [
  { id: "rain", label: "Yağmur", icon: CloudRain },
  { id: "cafe", label: "Kafe", icon: Coffee },
  { id: "forest", label: "Orman", icon: Trees },
  { id: "noise", label: "Beyaz gürültü", icon: Waves },
];

const SIZE = 248;
const C = SIZE / 2;
const clockAgo = (secs: number) => {
  const d = new Date(Date.now() - secs * 1000);
  return `${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}`;
};

export function FocusScreen() {
  const s = useApp();
  const [mode, setMode] = useState<Mode>("focus");
  const total = MODES.find((m) => m.id === mode)!.mins * 60;
  const [left, setLeft] = useState(18 * 60 + 42);
  const [running, setRunning] = useState(false);
  const [sound, setSound] = useState<SoundId>("rain");
  const [soundOn, setSoundOn] = useState(true);
  const [volume, setVolume] = useState(50);
  const [picker, setPicker] = useState(false);

  useAmbient(running && soundOn, sound, (volume / 100) * 0.35);

  const task = s.tasks.find((t) => t.id === s.focusTaskId);

  const switchMode = (m: Mode) => {
    setMode(m);
    setLeft(MODES.find((x) => x.id === m)!.mins * 60);
    setRunning(false);
  };

  useEffect(() => {
    if (!running) return;
    const id = setInterval(() => setLeft((l) => Math.max(0, l - 1)), 1000);
    return () => clearInterval(id);
  }, [running]);

  useEffect(() => {
    if (left > 0 || !running) return;
    chime();
    if (mode === "focus") {
      s.addSession({
        from: clockAgo(total),
        to: nowClock(),
        title: task?.title ?? "Serbest odak",
        mins: total / 60,
      });
      s.notify("Oturum tamamlandı · mola zamanı");
      switchMode("short");
    } else {
      s.notify("Mola bitti · odağa dönelim");
      switchMode("focus");
    }
  }, [left, running]); // eslint-disable-line react-hooks/exhaustive-deps

  const progress = 1 - left / total;
  const r = 104;
  const circ = 2 * Math.PI * r;
  const angle = progress * Math.PI * 2 - Math.PI / 2;
  const isBreak = mode !== "focus";
  const color = isBreak ? "var(--sage)" : "var(--accent)";
  const round = s.sessions.length % 4;
  const totalMins = s.sessions.reduce((a, x) => a + x.mins, 0);
  const candidates = s.tasks.filter((t) => !t.done && (t.today || t.start != null));

  return (
    <div className="no-scrollbar relative h-full overflow-y-auto pb-[128px] pt-safe">
      <div
        className="pointer-events-none absolute inset-x-0 top-0 h-[560px] transition-[background] duration-500"
        style={{
          background: `radial-gradient(circle at 50% 52%, color-mix(in srgb, ${color} 16%, transparent), transparent 62%)`,
        }}
      />

      <div className="relative flex items-center justify-between px-4 py-2">
        <IconButton icon={X} label="Odaktan çık" onClick={() => s.setTab("today")} />
        <span className="flex items-center gap-1.5 rounded-full border border-line bg-surface/70 px-3 py-1.5 font-mono text-[11px] text-muted backdrop-blur">
          <BellOff size={12} />
          {running ? "Rahatsız Etme açık" : "Odak modu"}
        </span>
        <div className="w-10" />
      </div>

      <div className="relative px-4 pt-2">
        <button type="button" onClick={() => setPicker(true)} className="block w-full text-left">
          <Card className="flex items-center gap-3 p-3 transition hover:border-accent/50">
            <span className="grid size-10 shrink-0 place-items-center rounded-[12px] bg-sage/15 text-sage-ink">
              <BookOpen size={18} strokeWidth={2} />
            </span>
            <div className="min-w-0 flex-1">
              <Eyebrow className="!text-[10px]">
                Bağlı görev{task ? ` · ${KINDS[task.kind].label}` : ""}
              </Eyebrow>
              <p className="flex items-center gap-1 truncate text-[15px] font-semibold leading-5">
                <span className="truncate">{task?.title ?? "Görevsiz serbest odak"}</span>
                <ChevronDown size={14} className="shrink-0 text-muted" />
              </p>
            </div>
            <div className="text-right">
              <div className="flex gap-1">
                {[0, 1, 2, 3].map((i) => (
                  <span
                    key={i}
                    className={`size-2 rounded-full ${i < round ? "bg-accent" : i === round ? "bg-accent/40" : "bg-line"}`}
                  />
                ))}
              </div>
              <p className="mt-1 font-mono text-[10px] text-muted">{round + 1}/4</p>
            </div>
          </Card>
        </button>
      </div>

      <div className="relative mt-6 flex justify-center">
        <div role="tablist" className="flex rounded-full bg-sunken p-1">
          {MODES.map((m) => (
            <button
              key={m.id}
              type="button"
              role="tab"
              aria-selected={mode === m.id}
              onClick={() => switchMode(m.id)}
              className={`h-8 rounded-full px-3.5 text-[12px] font-semibold transition ${
                mode === m.id ? "bg-surface text-ink shadow-soft" : "text-muted hover:text-ink"
              }`}
            >
              {m.label} <span className="font-mono font-normal opacity-60">{m.mins}</span>
            </button>
          ))}
        </div>
      </div>

      <div className="relative mx-auto mt-6" style={{ width: SIZE, height: SIZE }}>
        <svg width={SIZE} height={SIZE} aria-hidden>
          {Array.from({ length: 60 }, (_, i) => {
            const a = (i / 60) * Math.PI * 2 - Math.PI / 2;
            const major = i % 5 === 0;
            const passed = i / 60 < progress;
            return (
              <line
                key={i}
                x1={C + Math.cos(a) * 122}
                y1={C + Math.sin(a) * 122}
                x2={C + Math.cos(a) * (major ? 114 : 118)}
                y2={C + Math.sin(a) * (major ? 114 : 118)}
                stroke={passed ? color : "var(--muted)"}
                strokeOpacity={passed ? 0.9 : major ? 0.5 : 0.25}
                strokeWidth={major ? 1.6 : 1}
                strokeLinecap="round"
              />
            );
          })}
          <circle cx={C} cy={C} r={r} fill="none" stroke="var(--line)" strokeWidth={4} />
          <circle
            cx={C}
            cy={C}
            r={r}
            fill="none"
            stroke={color}
            strokeWidth={4}
            strokeLinecap="round"
            strokeDasharray={circ}
            strokeDashoffset={circ * (1 - progress)}
            transform={`rotate(-90 ${C} ${C})`}
            className="transition-[stroke-dashoffset] duration-1000 ease-linear"
          />
          <circle
            cx={C + Math.cos(angle) * r}
            cy={C + Math.sin(angle) * r}
            r={7}
            fill="var(--surface)"
            stroke={color}
            strokeWidth={2.5}
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <Eyebrow>{isBreak ? "Mola" : running ? "Odaklanıyor" : "Duraklatıldı"}</Eyebrow>
          <p
            className="mt-1 font-mono text-[56px] font-normal leading-[64px] tracking-[-0.05em] tabular-nums"
            role="timer"
            aria-live="off"
          >
            {String(Math.floor(left / 60)).padStart(2, "0")}:{String(left % 60).padStart(2, "0")}
          </p>
          <p className="mt-1 font-hand text-[19px] text-muted">
            {isBreak ? "biraz esne, su iç" : "bir soru daha, sonra çay"}
          </p>
        </div>
      </div>

      <div className="relative mt-6 flex items-center justify-center gap-6">
        <IconButton
          icon={RotateCcw}
          label="Sıfırla"
          size={52}
          onClick={() => {
            setLeft(total);
            setRunning(false);
          }}
        />
        <button
          type="button"
          aria-label={running ? "Duraklat" : "Başlat"}
          onClick={() => setRunning(!running)}
          className="grid size-[72px] place-items-center rounded-full text-on-accent shadow-float transition active:scale-95"
          style={{ background: color }}
        >
          {running ? (
            <Pause size={28} fill="currentColor" strokeWidth={0} />
          ) : (
            <Play size={28} fill="currentColor" strokeWidth={0} className="translate-x-0.5" />
          )}
        </button>
        <IconButton
          icon={SkipForward}
          label="Sonraki oturum"
          size={52}
          onClick={() => switchMode(mode === "focus" ? "short" : "focus")}
        />
      </div>

      <section className="relative mt-8 px-4">
        <div className="mb-3 flex items-center justify-between">
          <div>
            <h3 className="text-[17px] font-serif font-medium leading-5">Ortam Sesi</h3>
            <p className="text-[12px] text-muted">Sayaç çalışırken çalar</p>
          </div>
          <Switch on={soundOn} onChange={setSoundOn} label="Ortam sesi" />
        </div>
        <div
          className={`grid grid-cols-4 gap-2 transition-opacity ${soundOn ? "" : "pointer-events-none opacity-40"}`}
        >
          {SOUNDS.map((x) => {
            const on = sound === x.id;
            return (
              <button
                key={x.id}
                type="button"
                aria-pressed={on}
                onClick={() => setSound(x.id)}
                className={`relative flex h-[72px] flex-col items-center justify-center gap-1.5 rounded-[16px] border text-[11px] font-semibold leading-3 transition ${
                  on
                    ? "border-accent bg-accent/10 text-accent-ink"
                    : "border-line bg-surface text-muted hover:text-ink"
                }`}
              >
                <x.icon size={20} strokeWidth={1.9} />
                <span className="px-1 text-center">{x.label}</span>
                {on && running && soundOn && (
                  <span className="absolute right-2 top-2 size-1.5 animate-pulse rounded-full bg-accent" />
                )}
              </button>
            );
          })}
        </div>
        <div
          className={`mt-3 flex items-center gap-3 transition-opacity ${soundOn ? "" : "opacity-40"}`}
        >
          <Volume2 size={16} className="text-muted" />
          <input
            type="range"
            min={0}
            max={100}
            value={volume}
            onChange={(e) => setVolume(+e.target.value)}
            aria-label="Ses düzeyi"
            disabled={!soundOn}
            className="h-1 flex-1 accent-accent"
          />
          <span className="w-8 text-right font-mono text-[11px] text-muted">{volume}%</span>
        </div>
      </section>

      <section className="relative mt-8 px-4">
        <Card className="p-4">
          <div className="flex items-baseline justify-between">
            <h3 className="text-[17px] font-serif font-medium leading-5">Bugünkü Oturumlar</h3>
            <span className="font-mono text-[11px] text-muted">
              toplam {Math.floor(totalMins / 60) ? `${Math.floor(totalMins / 60)} sa ` : ""}
              {totalMins % 60} dk
            </span>
          </div>
          <div className="mt-3 flex h-10 items-end gap-1.5">
            {[40, Math.min(125, totalMins), 30, 80, 55, 90, 62].map((h, i) => (
              <div key={i} className="flex flex-1 flex-col items-center">
                <div
                  className={`w-full rounded-[4px] transition-[height] duration-500 ${i === 1 ? "bg-accent" : "bg-sunken"}`}
                  style={{ height: `${Math.max(4, h * 0.32)}px` }}
                />
              </div>
            ))}
          </div>
          <div className="mt-1 flex justify-between font-mono text-[9px] text-muted">
            {["Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pa"].map((d) => (
              <span key={d} className="flex-1 text-center">
                {d}
              </span>
            ))}
          </div>
          <ul className="mt-3 divide-y divide-line">
            {[...s.sessions]
              .reverse()
              .slice(0, 5)
              .map((l) => (
                <li key={l.id} className="flex items-center gap-3 py-2.5">
                  <CircleCheck size={16} className="shrink-0 text-sage" />
                  <span className="w-[84px] shrink-0 font-mono text-[11px] text-muted">
                    {l.from}–{l.to}
                  </span>
                  <span className="min-w-0 flex-1 truncate text-[13px] font-medium">{l.title}</span>
                  <span className="font-mono text-[11px] text-muted">{l.mins} dk</span>
                </li>
              ))}
          </ul>
        </Card>
      </section>

      {picker && (
        <Sheet onClose={() => setPicker(false)} label="Görev seç">
          <div className="flex items-center justify-between px-5 pb-2 pt-3">
            <h2 className="text-[20px] font-serif font-medium">Neye odaklanıyorsun?</h2>
            <IconButton icon={X} label="Kapat" size={36} onClick={() => setPicker(false)} />
          </div>
          <ul className="no-scrollbar overflow-y-auto px-3 pb-[calc(var(--safe-bottom)_+_24px)]">
            {[...candidates, null].map((t) => {
              const on = (t?.id ?? null) === s.focusTaskId;
              return (
                <li key={t?.id ?? "free"}>
                  <button
                    type="button"
                    onClick={() => {
                      s.setFocusTaskId(t?.id ?? null);
                      setPicker(false);
                    }}
                    className={`flex w-full items-center gap-3 rounded-[14px] px-3 py-3 text-left transition ${
                      on ? "bg-accent/10" : "hover:bg-sunken"
                    }`}
                  >
                    <span
                      className="size-2.5 shrink-0 rounded-full"
                      style={{ background: t ? KINDS[t.kind].color : "var(--muted)" }}
                    />
                    <span className="min-w-0 flex-1 truncate text-[15px] font-medium">
                      {t?.title ?? "Görevsiz serbest odak"}
                    </span>
                    {on && <Check size={16} strokeWidth={3} className="text-accent-ink" />}
                  </button>
                </li>
              );
            })}
          </ul>
        </Sheet>
      )}
    </div>
  );
}
