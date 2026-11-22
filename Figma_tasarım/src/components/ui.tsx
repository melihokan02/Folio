import {
  useEffect,
  useLayoutEffect,
  useRef,
  useState,
  type HTMLAttributes,
  type ReactNode,
  type Ref,
  type TextareaHTMLAttributes,
} from "react";
import {
  BookOpen,
  CalendarDays,
  Check,
  Clock,
  Component,
  Eraser,
  Highlighter,
  Lasso,
  Pen,
  Plus,
  Shapes,
  Star,
  Sun,
  Timer,
  FileUp,
  type LucideIcon,
} from "lucide-react";

/* ---------- Tokens ---------- */

export type Kind = "lecture" | "study" | "personal" | "deadline";
export const KINDS: Record<Kind, { label: string; color: string; ink: string }> = {
  lecture: { label: "Ders", color: "var(--slate)", ink: "var(--slate-ink)" },
  study: { label: "Çalışma", color: "var(--sage)", ink: "var(--sage-ink)" },
  personal: { label: "Kişisel", color: "var(--accent)", ink: "var(--coral-ink)" },
  deadline: { label: "Teslim", color: "var(--ochre)", ink: "var(--amber-ink)" },
};

export const tint = (color: string, pct: number) =>
  `color-mix(in srgb, ${color} ${pct}%, transparent)`;

/* ---------- Bottom sheet ---------- */

export const initials = (name: string) =>
  name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((w) => w[0]?.toLocaleUpperCase("tr") ?? "")
    .join("") || "?";

export function Avatar({ name, color, size = 40 }: { name: string; color: string; size?: number }) {
  return (
    <span
      className="grid shrink-0 place-items-center rounded-full font-bold text-white ring-2 ring-surface"
      style={{ width: size, height: size, background: color, fontSize: size * 0.38 }}
    >
      {initials(name)}
    </span>
  );
}

export function Fab({ onClick, className = "" }: { onClick: () => void; className?: string }) {
  return (
    <button
      type="button"
      aria-label="Hızlı ekle"
      onClick={onClick}
      className={`grid size-14 place-items-center rounded-[20px] bg-accent text-on-accent shadow-float transition hover:brightness-105 active:scale-95 ${className}`}
    >
      <Plus size={24} strokeWidth={1.75} />
    </button>
  );
}

export function Sheet({
  onClose,
  label,
  full = false,
  children,
}: {
  onClose: () => void;
  label: string;
  full?: boolean;
  children: ReactNode;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);
  return (
    <div className="absolute inset-0 z-[70]" role="dialog" aria-modal="true" aria-label={label}>
      <div
        className="absolute inset-0 animate-fade bg-[#191816]/35 backdrop-blur-[2px]"
        onClick={onClose}
      />
      <div
        className={`absolute inset-x-0 bottom-0 flex animate-sheet flex-col rounded-t-[28px] border-t border-line bg-surface shadow-float ${
          full ? "top-[calc(var(--safe-top)_+_8px)]" : "max-h-[calc(100%_-_var(--safe-top)_-_8px)]"
        }`}
      >
        <div className="mx-auto mt-2 h-1 w-10 shrink-0 rounded-full bg-line" />
        {children}
      </div>
    </div>
  );
}

/* ---------- Auto-growing textarea (inline document editing) ---------- */

export function AutoTextarea({
  className = "",
  value,
  ref,
  ...rest
}: TextareaHTMLAttributes<HTMLTextAreaElement> & { ref?: Ref<HTMLTextAreaElement> }) {
  const inner = useRef<HTMLTextAreaElement | null>(null);
  useLayoutEffect(() => {
    const el = inner.current;
    if (!el) return;
    el.style.height = "0px";
    el.style.height = `${el.scrollHeight}px`;
  }, [value]);
  return (
    <textarea
      ref={(el) => {
        inner.current = el;
        if (typeof ref === "function") ref(el);
        else if (ref) ref.current = el;
      }}
      rows={1}
      value={value}
      className={`block w-full resize-none overflow-hidden bg-transparent outline-none placeholder:text-muted/60 ${className}`}
      {...rest}
    />
  );
}

/* ---------- Primitives ---------- */

export function Card({ className = "", children, ...rest }: HTMLAttributes<HTMLDivElement>) {
  return (
    <div
      className={`rounded-[20px] border border-line bg-surface shadow-soft transition-colors duration-300 ${className}`}
      {...rest}
    >
      {children}
    </div>
  );
}

export function Eyebrow({ children, className = "" }: { children: ReactNode; className?: string }) {
  return (
    <p
      className={`font-mono text-[11px] uppercase leading-4 tracking-[0.14em] text-muted ${className}`}
    >
      {children}
    </p>
  );
}

export function IconButton({
  icon: Icon,
  label,
  onClick,
  size = 40,
  ghost = false,
  className = "",
}: {
  icon: LucideIcon;
  label: string;
  onClick?: () => void;
  size?: number;
  ghost?: boolean;
  className?: string;
}) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      onClick={onClick}
      style={{ width: size, height: size }}
      className={`grid shrink-0 place-items-center rounded-full text-ink transition active:scale-95 ${
        ghost ? "hover:bg-sunken" : "border border-line bg-surface shadow-soft hover:bg-sunken"
      } ${className}`}
    >
      <Icon size={size > 36 ? 18 : 16} strokeWidth={1.85} />
    </button>
  );
}

export function Ring({
  value,
  size,
  stroke,
  color = "var(--accent)",
  track = "var(--line)",
  children,
}: {
  value: number;
  size: number;
  stroke: number;
  color?: string;
  track?: string;
  children?: ReactNode;
}) {
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  return (
    <div className="relative" style={{ width: size, height: size }}>
      <svg width={size} height={size} className="-rotate-90">
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke={track} strokeWidth={stroke} />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke={color}
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={c}
          strokeDashoffset={c * (1 - Math.min(Math.max(value, 0.001), 1))}
          className="transition-[stroke-dashoffset] duration-700 ease-out"
        />
      </svg>
      {children && <div className="absolute inset-0 grid place-items-center">{children}</div>}
    </div>
  );
}

export function Switch({
  on,
  onChange,
  label,
}: {
  on: boolean;
  onChange: (v: boolean) => void;
  label: string;
}) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={on}
      aria-label={label}
      onClick={() => onChange(!on)}
      className={`relative h-7 w-[46px] shrink-0 rounded-full transition-colors duration-200 ${on ? "bg-accent" : "bg-ink/15"}`}
    >
      <span
        className={`absolute left-[3px] top-[3px] size-[22px] rounded-full bg-[#FCFBF8] shadow-[0_1px_2px_rgb(0_0_0/0.2)] transition-transform duration-200 ${
          on ? "translate-x-[18px]" : ""
        }`}
      />
    </button>
  );
}

/* ---------- Task Item ---------- */

export type Priority = "high" | "medium" | "low";
const PRIORITY: Record<Priority, { label: string; color: string; ink: string }> = {
  high: { label: "Yüksek", color: "var(--accent)", ink: "var(--coral-ink)" },
  medium: { label: "Orta", color: "var(--ochre)", ink: "var(--amber-ink)" },
  low: { label: "Düşük", color: "var(--sage)", ink: "var(--sage-ink)" },
};

export type TaskData = {
  id: string;
  title: string;
  done: boolean;
  time?: string;
  priority?: Priority;
  kind?: Kind;
};

/** Low-opacity tinted pill: 10% wash, hairline border, rich ink text. */
export function Pill({
  color,
  ink,
  dot = false,
  className = "",
  children,
}: {
  color: string;
  ink: string;
  dot?: boolean;
  className?: string;
  children: ReactNode;
}) {
  return (
    <span
      className={`inline-flex shrink-0 items-center gap-1.5 rounded-full border px-2 py-0.5 text-[11px] font-semibold leading-4 ${className}`}
      style={{ background: tint(color, 10), borderColor: tint(color, 24), color: ink }}
    >
      {dot && <span className="size-1.5 rounded-full" style={{ background: color }} />}
      {children}
    </span>
  );
}

export function PriorityBadge({ priority }: { priority: Priority }) {
  const p = PRIORITY[priority];
  return (
    <Pill color={p.color} ink={p.ink} dot>
      {p.label}
    </Pill>
  );
}

/** Analog checkbox: 6px-radius square that floods with ink when ticked. */
export function InkCheck({
  checked,
  onToggle,
  label,
  className = "",
}: {
  checked: boolean;
  onToggle?: () => void;
  label: string;
  className?: string;
}) {
  return (
    <button
      type="button"
      role="checkbox"
      aria-checked={checked}
      aria-label={label}
      onClick={onToggle}
      className={`relative grid size-[22px] shrink-0 place-items-center overflow-hidden rounded-[6px] border-[1.5px] transition-colors duration-300 active:scale-90 ${
        checked ? "border-ink" : "border-ink/30 hover:border-ink/70"
      } ${className}`}
    >
      <span
        className={`absolute inset-0 origin-bottom-left bg-ink transition-transform duration-300 ease-[cubic-bezier(.3,.9,.3,1.1)] ${
          checked ? "scale-100" : "scale-0"
        }`}
      />
      <Check
        size={14}
        strokeWidth={2.75}
        className={`relative text-bg transition-all duration-200 ${checked ? "scale-100 opacity-100 delay-100" : "scale-50 opacity-0"}`}
      />
    </button>
  );
}

export function TaskItem({
  title,
  done = false,
  onToggle,
  time,
  priority,
  kind,
  className = "",
}: Omit<TaskData, "id"> & { onToggle?: () => void; className?: string }) {
  return (
    <div className={`flex items-start gap-3 py-3 ${className}`}>
      <InkCheck checked={done} onToggle={onToggle} label={title} className="mt-px" />
      <div className={`min-w-0 flex-1 transition-opacity duration-500 ${done ? "opacity-45" : ""}`}>
        <p
          className={`text-[15px] font-medium leading-[22px] text-ink decoration-ink/40 decoration-1 ${
            done ? "line-through" : ""
          }`}
        >
          {title}
        </p>
        {(time || kind) && (
          <div className="mt-1 flex items-center gap-2">
            {time && (
              <span className="inline-flex items-center gap-1 rounded-[6px] border border-line px-1.5 py-px font-mono text-[11px] leading-4 text-muted">
                <Clock size={11} strokeWidth={1.75} />
                {time}
              </span>
            )}
            {kind && (
              <span className="inline-flex items-center gap-1.5 text-[12px] font-medium text-muted">
                <span className="size-1.5 rounded-full" style={{ background: KINDS[kind].color }} />
                {KINDS[kind].label}
              </span>
            )}
          </div>
        )}
      </div>
      {priority && <PriorityBadge priority={priority} />}
    </div>
  );
}

/* ---------- Notebook Cover ---------- */

export type CoverVariant = "linen" | "kraft" | "sage" | "coral" | "charcoal";

export const COVERS: Record<CoverVariant, { name: string; texture: string; background: string }> = {
  linen: {
    name: "Arduvaz Keten",
    texture: "Keten doku",
    background:
      "repeating-linear-gradient(0deg, rgb(255 255 255/0.05) 0 1px, transparent 1px 3px), repeating-linear-gradient(90deg, rgb(0 0 0/0.08) 0 1px, transparent 1px 3px), linear-gradient(160deg, #4E7183, #2C4553)",
  },
  kraft: {
    name: "Okra Kraft",
    texture: "Geri dönüşüm kâğıt",
    background:
      "radial-gradient(rgb(80 45 10/0.2) 0.8px, transparent 1.1px) 0 0/7px 7px, radial-gradient(rgb(255 240 210/0.25) 0.7px, transparent 1px) 3px 4px/9px 9px, linear-gradient(160deg, #CFA367, #A7773F)",
  },
  sage: {
    name: "Botanik Yeşil",
    texture: "Noktalı baskı",
    background:
      "radial-gradient(rgb(255 255 255/0.16) 1.1px, transparent 1.4px) 0 0/12px 12px, linear-gradient(160deg, #3E6F57, #20402F)",
  },
  coral: {
    name: "Terrakota",
    texture: "Çizgili kumaş",
    background:
      "repeating-linear-gradient(135deg, rgb(255 255 255/0.07) 0 6px, transparent 6px 12px), linear-gradient(160deg, #CB6440, #93391D)",
  },
  charcoal: {
    name: "Obsidyen",
    texture: "Mat deri",
    background:
      "radial-gradient(rgb(255 255 255/0.04) 0.7px, transparent 1px) 0 0/4px 4px, linear-gradient(160deg, #34312D, #161513)",
  },
};

export function NotebookCover({
  variant,
  title,
  subtitle,
  compact = false,
  className = "",
}: {
  variant: CoverVariant;
  title?: string;
  subtitle?: string;
  compact?: boolean;
  className?: string;
}) {
  return (
    <div
      className={`@container relative aspect-[3/4] shrink-0 overflow-hidden rounded-l-[5px] rounded-r-[14px] shadow-[inset_0_0_0_1px_rgb(0_0_0/0.12),0_1px_0_rgb(0_0_0/0.06),0_8px_16px_-12px_rgb(0_0_0/0.4)] ${className}`}
      style={{ background: COVERS[variant].background }}
    >
      {/* spine */}
      <div className="absolute inset-y-0 left-0 w-[10%] bg-black/22" />
      <div className="absolute inset-y-0 left-[10%] w-px bg-white/18" />
      {variant === "kraft" && (
        <div className="absolute inset-y-0 right-[13%] w-[4.5%] min-w-[3px] bg-[#2A1E14]/80" />
      )}
      {variant === "sage" && !compact && (
        <div className="absolute bottom-[12%] right-[10%] grid size-[24%] rotate-12 place-items-center rounded-full border-2 border-[#FBF8F1] bg-[#B58228] text-[#FBF8F1]">
          <Star size="52%" fill="currentColor" strokeWidth={0} />
        </div>
      )}
      {!compact && title && (
        <div className="absolute left-[17%] right-[8%] top-[15%] rounded-[4px] bg-[#FBF8F1] px-[7%] py-[6%] shadow-[inset_0_0_0_1px_rgb(0_0_0/0.06)]">
          <p className="line-clamp-2 break-words font-serif text-[13cqw] font-medium italic leading-[1.08] text-[#191816]">
            {title}
          </p>
          {subtitle && (
            <p className="mt-1 truncate font-mono text-[7cqw] uppercase tracking-[0.12em] text-[#6E6A61]">
              {subtitle}
            </p>
          )}
        </div>
      )}
      {!compact && (
        <p className="absolute bottom-[6%] left-[20%] font-mono text-[8px] tracking-[0.18em] text-white/55">
          NO. 03
        </p>
      )}
    </div>
  );
}

/* ---------- Bottom Navigation ---------- */

const NAV = [
  { id: "today", label: "Bugün", icon: Sun },
  { id: "agenda", label: "Ajanda", icon: CalendarDays },
  { id: "notebooks", label: "Defterler", icon: BookOpen },
  { id: "focus", label: "Odak", icon: Timer },
  { id: "import", label: "İçe Aktar", icon: FileUp },
] as const;
export type NavId = (typeof NAV)[number]["id"];

/** Docked, translucent tab bar: hairline top border, thin icons, soft terracotta pill on the active tab. */
export function BottomNav({
  initial = "today",
  active: controlled,
  onChange,
  docked = false,
  className = "",
}: {
  initial?: NavId;
  active?: NavId;
  onChange?: (id: NavId) => void;
  docked?: boolean;
  className?: string;
}) {
  const [local, setLocal] = useState<NavId>(initial);
  const active = controlled ?? local;
  return (
    <nav
      aria-label="Ana gezinme"
      className={`flex items-stretch bg-surface/75 backdrop-blur-xl backdrop-saturate-150 ${
        docked ? "border-t border-line" : "rounded-[20px] border border-line"
      } ${className}`}
      style={docked ? { paddingBottom: "var(--safe-bottom)" } : undefined}
    >
      {NAV.map(({ id, label, icon: Icon }) => {
        const on = id === active;
        return (
          <button
            key={id}
            type="button"
            onClick={() => (onChange ? onChange(id) : setLocal(id))}
            aria-current={on ? "page" : undefined}
            className="group flex h-14 min-w-0 flex-1 flex-col items-center justify-center gap-0.5"
          >
            <span
              className={`grid h-7 w-11 place-items-center rounded-full transition-all duration-300 ease-out ${
                on ? "bg-accent/12 text-accent-ink" : "text-muted group-hover:text-ink"
              }`}
            >
              <Icon size={21} strokeWidth={1.75} />
            </span>
            <span
              className={`truncate text-[10.5px] tracking-[0.01em] transition-colors ${
                on ? "font-semibold text-ink" : "font-medium text-muted"
              }`}
            >
              {label}
            </span>
          </button>
        );
      })}
    </nav>
  );
}

/* ---------- Floating Drawing Tool Dock ---------- */

const TOOLS = [
  { id: "pen", label: "Kalem", icon: Pen },
  { id: "highlighter", label: "Fosforlu", icon: Highlighter },
  { id: "eraser", label: "Silgi", icon: Eraser },
  { id: "lasso", label: "Kement", icon: Lasso },
] as const;
const SWATCHES = [
  { c: "var(--ink)", n: "Mürekkep" },
  { c: "var(--accent)", n: "Kraliyet Mavisi" },
  { c: "var(--accent)", n: "Mercan" },
  { c: "var(--ochre)", n: "Kehribar" },
];

export function DrawingDock({
  showStatus = false,
  className = "",
}: {
  showStatus?: boolean;
  className?: string;
}) {
  const [tool, setTool] = useState<(typeof TOOLS)[number]["id"]>("pen");
  const [color, setColor] = useState(1);
  const [snap, setSnap] = useState(true);
  const active = TOOLS.find((t) => t.id === tool)!;
  return (
    <div className={`relative ${className}`}>
      {showStatus && (
        <div className="absolute -top-11 left-1/2 flex -translate-x-1/2 items-center gap-2 whitespace-nowrap rounded-full border border-line bg-surface/90 px-3 py-1.5 font-mono text-[11px] text-muted shadow-soft backdrop-blur">
          <span className="size-2.5 rounded-full" style={{ background: SWATCHES[color].c }} />
          {active.label} · {SWATCHES[color].n}
          {snap && " · Şekil yakalama"}
        </div>
      )}
      <div
        role="toolbar"
        aria-label="Çizim araçları"
        className="flex w-fit items-center rounded-[24px] border border-line bg-surface/90 p-1.5 shadow-float backdrop-blur-xl"
      >
        <div className="flex gap-1">
          {TOOLS.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              type="button"
              aria-label={label}
              title={label}
              aria-pressed={tool === id}
              onClick={() => setTool(id)}
              className={`grid size-9 place-items-center rounded-[14px] transition-all duration-200 ${
                tool === id
                  ? "-translate-y-0.5 bg-accent text-on-accent"
                  : "text-muted hover:bg-sunken hover:text-ink"
              }`}
            >
              <Icon size={18} strokeWidth={1.9} />
            </button>
          ))}
        </div>
        <span className="mx-1.5 h-6 w-px bg-line" />
        <div className="flex gap-1">
          {SWATCHES.map((s, i) => (
            <button
              key={s.n}
              type="button"
              aria-label={s.n}
              title={s.n}
              aria-pressed={color === i}
              onClick={() => setColor(i)}
              className="grid size-6 place-items-center rounded-full"
            >
              <span
                className="size-[18px] rounded-full transition-shadow"
                style={{
                  background: s.c,
                  boxShadow:
                    color === i
                      ? `0 0 0 2px var(--surface), 0 0 0 3.5px ${s.c}`
                      : "inset 0 0 0 1px rgb(0 0 0/0.08)",
                }}
              />
            </button>
          ))}
        </div>
        <span className="mx-1.5 h-6 w-px bg-line" />
        <button
          type="button"
          aria-label="Şekil yakalama"
          title="Şekil yakalama"
          aria-pressed={snap}
          onClick={() => setSnap(!snap)}
          className={`relative grid size-9 place-items-center rounded-[14px] transition-colors ${
            snap ? "bg-accent/12 text-accent-ink" : "text-muted hover:bg-sunken"
          }`}
        >
          <Shapes size={18} strokeWidth={1.9} />
          <span
            className={`absolute right-1.5 top-1.5 size-1.5 rounded-full transition-colors ${snap ? "bg-sage" : "bg-line"}`}
          />
        </button>
      </div>
    </div>
  );
}

/* ---------- Spec label for component sheet ---------- */

export function Spec({
  name,
  children,
  className = "",
}: {
  name: string;
  children: ReactNode;
  className?: string;
}) {
  return (
    <div className={className}>
      <div className="mb-3 flex items-center gap-1.5 font-mono text-[11px] text-accent-ink">
        <Component size={12} strokeWidth={2} />
        {name}
      </div>
      {children}
    </div>
  );
}
