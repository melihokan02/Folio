import { useEffect, useRef, useState } from "react";
import {
  Check,
  CircleDot,
  CloudSun,
  Coffee,
  Flame,
  Heart,
  Leaf,
  ListChecks,
  PenLine,
  Sparkles,
  Star,
  Sun,
  Target,
  Timer,
  X,
  Zap,
  type LucideIcon,
} from "lucide-react";
import {
  COVERS,
  IconButton,
  NotebookCover,
  Sheet,
  Switch,
  tint,
  type CoverVariant,
} from "../components/ui";
import {
  CONTENT_FONTS,
  PAPER_CLASS,
  PAPER_LABELS,
  useApp,
  type Paper,
  type StudioTab,
  type WidgetId,
} from "../store";
import { FontOptions } from "../components/FontPicker";

const TABS: { id: StudioTab; label: string }[] = [
  { id: "cover", label: "Kapak" },
  { id: "paper", label: "Kâğıt" },
  { id: "stickers", label: "Çıkartma" },
  { id: "board", label: "Pano" },
];

const PACKS: {
  id: string;
  name: string;
  count: number;
  stickers: { icon: LucideIcon; c: string; r: number }[];
}[] = [
  {
    id: "exam",
    name: "Sınav Haftası",
    count: 24,
    stickers: [
      { icon: Flame, c: "var(--accent)", r: -10 },
      { icon: Star, c: "var(--ochre)", r: 8 },
      { icon: Target, c: "var(--accent)", r: -4 },
    ],
  },
  {
    id: "coffee",
    name: "Kahve & Odak",
    count: 18,
    stickers: [
      { icon: Coffee, c: "#B8844A", r: 6 },
      { icon: Zap, c: "var(--accent)", r: -8 },
      { icon: Heart, c: "var(--accent)", r: 10 },
    ],
  },
  {
    id: "nature",
    name: "Doğa Defteri",
    count: 30,
    stickers: [
      { icon: Leaf, c: "var(--sage)", r: -6 },
      { icon: Sun, c: "var(--ochre)", r: 12 },
      { icon: Sparkles, c: "var(--accent)", r: -12 },
    ],
  },
];

const WIDGETS: { id: WidgetId; name: string; desc: string; icon: LucideIcon; color: string }[] = [
  {
    id: "progress",
    name: "İlerleme Halkası",
    desc: "Görev + odak süresi",
    icon: CircleDot,
    color: "var(--accent)",
  },
  {
    id: "countdown",
    name: "Sınav Geri Sayımı",
    desc: "Sıradaki teslim tarihi",
    icon: Timer,
    color: "var(--ochre)",
  },
  {
    id: "sketch",
    name: "Hızlı Eskiz",
    desc: "Sabitlenmiş çizim alanı",
    icon: PenLine,
    color: "var(--accent)",
  },
  {
    id: "tasks",
    name: "Öncelikli Görevler",
    desc: "Bugünün kontrol listesi",
    icon: ListChecks,
    color: "var(--sage)",
  },
  {
    id: "habits",
    name: "Alışkanlık Takibi",
    desc: "Haftalık işaretleme",
    icon: Flame,
    color: "var(--accent)",
  },
  {
    id: "weather",
    name: "Hava Durumu",
    desc: "Kampüs · saatlik",
    icon: CloudSun,
    color: "var(--accent)",
  },
];

const PAPERS: Paper[] = ["dotted", "grid", "lined", "cornell", "blank"];

function PaperPreview({ id }: { id: Paper }) {
  const bg: Record<Paper, string> = {
    dotted:
      "radial-gradient(circle, var(--dot) 1.1px, transparent 1.4px) 5px 5px/10px 10px, var(--bg)",
    grid: "linear-gradient(var(--dot) 1px, transparent 1px) 0 0/10px 10px, linear-gradient(90deg, var(--dot) 1px, transparent 1px) 0 0/10px 10px, var(--bg)",
    lined: "repeating-linear-gradient(transparent 0 9px, var(--dot) 9px 10px), var(--bg)",
    cornell:
      "linear-gradient(90deg, transparent 22%, color-mix(in srgb, var(--accent) 55%, transparent) 22% calc(22% + 1px), transparent calc(22% + 1px)), repeating-linear-gradient(transparent 0 9px, var(--dot) 9px 10px), var(--bg)",
    blank: "var(--bg)",
  };
  return (
    <div className="h-[80px] rounded-[10px] border border-line" style={{ background: bg[id] }} />
  );
}

export function StudioScreen() {
  const s = useApp();
  const nb = s.notebooks.find((n) => n.id === s.activeNotebookId) ?? s.notebooks[0];
  const [tab, setTab] = useState<StudioTab>(s.studio ?? "cover");
  const scrollRef = useRef<HTMLDivElement>(null);
  const refs = useRef<Partial<Record<StudioTab, HTMLElement | null>>>({});

  const jump = (id: StudioTab, smooth = true) => {
    setTab(id);
    const el = refs.current[id];
    if (el && scrollRef.current)
      scrollRef.current.scrollTo({ top: el.offsetTop - 8, behavior: smooth ? "smooth" : "auto" });
  };

  useEffect(() => {
    if (s.studio && s.studio !== "cover") jump(s.studio, false);
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const onScroll = () => {
    const c = scrollRef.current;
    if (!c) return;
    let current: StudioTab = "cover";
    for (const t of TABS) {
      const el = refs.current[t.id];
      if (el && el.offsetTop - 40 <= c.scrollTop) current = t.id;
    }
    if (c.scrollTop + c.clientHeight >= c.scrollHeight - 4) current = "board";
    setTab(current);
  };

  return (
    <Sheet full onClose={s.closeStudio} label="Şablon Stüdyosu">
      <div className="flex items-start justify-between px-4 pb-4 pt-3">
        <div>
          <h2 className="text-[22px] font-serif font-medium leading-7 tracking-[-0.01em]">
            Şablon Stüdyosu
          </h2>
          <p className="mt-0.5 font-mono text-[11px] text-muted">defter · {nb.title || "adsız"}</p>
        </div>
        <IconButton icon={X} label="Kapat" size={36} onClick={s.closeStudio} />
      </div>

      <div className="px-4 pb-3">
        <div role="tablist" className="grid grid-cols-4 rounded-full bg-sunken p-1">
          {TABS.map((t) => (
            <button
              key={t.id}
              type="button"
              role="tab"
              aria-selected={tab === t.id}
              onClick={() => jump(t.id)}
              className={`h-8 rounded-full text-[13px] font-semibold transition-all duration-200 ${
                tab === t.id ? "bg-surface text-ink shadow-soft" : "text-muted hover:text-ink"
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>
      </div>

      <div
        ref={scrollRef}
        onScroll={onScroll}
        className="no-scrollbar relative min-h-0 flex-1 overflow-y-auto px-4 pb-6"
      >
        <section ref={(el) => void (refs.current.cover = el)} className="pt-2">
          <SectionTitle title="Defter Kapağı" hint={`${s.notebooks.length} defter`} />
          <div className="no-scrollbar -mx-4 mb-3 flex gap-2 overflow-x-auto px-4">
            {s.notebooks.map((n) => (
              <button
                key={n.id}
                type="button"
                onClick={() => s.setActiveNotebookId(n.id)}
                className={`h-8 shrink-0 rounded-full border px-3 text-[12px] font-semibold transition ${
                  n.id === nb.id
                    ? "border-ink bg-ink text-bg"
                    : "border-line text-muted hover:text-ink"
                }`}
              >
                {n.title || "Adsız"}
              </button>
            ))}
          </div>
          <div className="flex gap-4 rounded-[20px] bg-sunken p-4">
            <NotebookCover
              variant={nb.cover}
              title={nb.title || "Adsız"}
              subtitle={nb.subtitle}
              className="w-[112px]"
            />
            <div className="flex min-w-0 flex-1 flex-col justify-center">
              <p className="text-[15px] font-bold leading-5">{COVERS[nb.cover].name}</p>
              <p className="font-mono text-[11px] text-muted">{COVERS[nb.cover].texture}</p>
              <label className="mt-4 block">
                <span className="text-[11px] font-semibold text-muted">Kapak başlığı</span>
                <input
                  value={nb.title}
                  maxLength={16}
                  onChange={(e) => s.updateNotebook(nb.id, { title: e.target.value })}
                  className="mt-1 h-10 w-full rounded-[12px] border border-line bg-surface px-3 font-hand text-[20px] outline-none transition focus:border-accent focus:ring-2 focus:ring-accent/20"
                />
              </label>
            </div>
          </div>
          <div className="mt-3 grid grid-cols-5 gap-2">
            {(Object.keys(COVERS) as CoverVariant[]).map((v) => (
              <button
                key={v}
                type="button"
                aria-label={COVERS[v].name}
                aria-pressed={nb.cover === v}
                onClick={() => s.updateNotebook(nb.id, { cover: v })}
                className={`relative mx-auto w-full max-w-[60px] rounded-[12px] p-1 transition ${nb.cover === v ? "ring-1 ring-accent bg-accent/5" : "hover:bg-sunken"}`}
              >
                <NotebookCover variant={v} compact className="w-full" />
                {nb.cover === v && (
                  <span className="absolute -right-1.5 -top-1.5 grid size-5 place-items-center rounded-full bg-accent text-on-accent ring-2 ring-surface">
                    <Check size={12} strokeWidth={3} />
                  </span>
                )}
              </button>
            ))}
          </div>
        </section>

        <section ref={(el) => void (refs.current.paper = el)} className="pt-8">
          <SectionTitle title="Kâğıt Şablonu" hint="yeni notlar için" />
          <div className="grid grid-cols-5 gap-1.5">
            {PAPERS.map((p) => (
              <button
                key={p}
                type="button"
                aria-pressed={nb.paper === p}
                onClick={() => s.updateNotebook(nb.id, { paper: p })}
                className="group text-center"
              >
                <div
                  className={`relative rounded-[12px] p-1 transition ${nb.paper === p ? "ring-1 ring-accent bg-accent/5" : "group-hover:bg-sunken"}`}
                >
                  <PaperPreview id={p} />
                  {nb.paper === p && (
                    <span className="absolute right-1.5 top-1.5 grid size-4 place-items-center rounded-full bg-accent text-on-accent">
                      <Check size={10} strokeWidth={3} />
                    </span>
                  )}
                </div>
                <span
                  className={`mt-1.5 block text-[11px] font-semibold ${nb.paper === p ? "text-accent-ink" : "text-muted"}`}
                >
                  {PAPER_LABELS[p]}
                </span>
              </button>
            ))}
          </div>
          <div className="mt-8">
            <SectionTitle title="Varsayılan Yazı Tipi" hint="tüm notlar" />
            <div
              className={`mb-3 overflow-hidden rounded-[16px] border border-line bg-bg px-4 py-4 ${PAPER_CLASS[nb.paper]}`}
            >
              <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-muted">
                Önizleme · {CONTENT_FONTS.find((f) => f.id === s.contentFont)?.label}
              </p>
              <p className="note-body mt-2 text-ink">
                Bugünkü ders notları ve haftalık planlama hedefleri.
              </p>
            </div>
            <FontOptions variant="cards" value={s.contentFont} onChange={s.setContentFont} />
          </div>
        </section>

        <section ref={(el) => void (refs.current.stickers = el)} className="pt-8">
          <SectionTitle
            title="Çıkartma Paketleri"
            hint={`${Object.values(s.stickerPacks).filter(Boolean).length} eklendi`}
          />
          <div className="space-y-2">
            {PACKS.map((pk) => {
              const added = !!s.stickerPacks[pk.id];
              return (
                <div
                  key={pk.id}
                  className="flex items-center gap-3 rounded-[16px] border border-line p-3"
                >
                  <div className="flex w-[92px] shrink-0 pl-1">
                    {pk.stickers.map((st, i) => (
                      <span
                        key={i}
                        className="-ml-2 grid size-10 place-items-center rounded-full border-[3px] border-[#FBF8F1] text-[#FBF8F1] shadow-[0_1px_2px_rgb(0_0_0/0.18)] first:ml-0"
                        style={{ background: st.c, transform: `rotate(${st.r}deg)` }}
                      >
                        <st.icon
                          size={18}
                          strokeWidth={2.4}
                          fill={i === 1 ? "currentColor" : "none"}
                        />
                      </span>
                    ))}
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-[14px] font-bold leading-5">{pk.name}</p>
                    <p className="font-mono text-[11px] text-muted">{pk.count} çıkartma</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => s.toggleStickerPack(pk.id)}
                    className={`flex h-8 items-center gap-1 rounded-full px-3 text-[12px] font-semibold transition ${
                      added
                        ? "bg-sunken text-muted"
                        : "bg-accent text-on-accent hover:brightness-110"
                    }`}
                  >
                    {added && <Check size={12} strokeWidth={3} />}
                    {added ? "Eklendi" : "Ekle"}
                  </button>
                </div>
              );
            })}
          </div>
        </section>

        <section ref={(el) => void (refs.current.board = el)} className="pt-8">
          <SectionTitle title="Görünüm" hint="tüm uygulama" />
          <div className="grid grid-cols-2 gap-2">
            {(
              [
                {
                  id: "light",
                  name: "Sıcak Kâğıt",
                  bg: "#F4F1EA",
                  card: "#FCFBF8",
                  line: "#E2DDD2",
                  ink: "#191816",
                },
                {
                  id: "dark",
                  name: "Kömür Mürekkep",
                  bg: "#111110",
                  card: "#1A1917",
                  line: "#2C2A26",
                  ink: "#F2EFE9",
                },
              ] as const
            ).map((t) => (
              <button
                key={t.id}
                type="button"
                aria-pressed={s.theme === t.id}
                onClick={() => s.setTheme(t.id)}
                className={`rounded-[16px] p-1 text-left transition ${s.theme === t.id ? "ring-1 ring-accent bg-accent/5" : "hover:bg-sunken"}`}
              >
                <div
                  className="flex h-[72px] gap-1.5 rounded-[12px] p-2"
                  style={{ background: t.bg, border: `1px solid ${t.line}` }}
                >
                  <div
                    className="flex-1 rounded-[8px] p-1.5"
                    style={{ background: t.card, border: `1px solid ${t.line}` }}
                  >
                    <div className="h-1.5 w-8 rounded-full" style={{ background: t.ink }} />
                    <div
                      className="mt-1 h-1 w-5 rounded-full opacity-40"
                      style={{ background: t.ink }}
                    />
                    <div className="mt-2 size-5 rounded-full border-[3px] border-accent" />
                  </div>
                  <div className="flex w-6 flex-col gap-1.5">
                    <div
                      className="flex-1 rounded-[6px]"
                      style={{ background: t.card, border: `1px solid ${t.line}` }}
                    />
                    <div className="h-3 rounded-[6px] bg-[var(--ochre)]" />
                  </div>
                </div>
                <p className="flex items-center justify-between px-1 pt-1.5 text-[13px] font-semibold">
                  {t.name}
                  {s.theme === t.id && (
                    <Check size={14} strokeWidth={3} className="text-accent-ink" />
                  )}
                </p>
              </button>
            ))}
          </div>

          <div className="mt-6">
            <SectionTitle
              title="Pano Bileşenleri"
              hint={`${WIDGETS.filter((w) => s.widgets[w.id]).length}/${WIDGETS.length} görünür`}
            />
          </div>
          <div className="divide-y divide-line rounded-[16px] border border-line">
            {WIDGETS.map((w) => (
              <div key={w.id} className="flex items-center gap-3 px-3 py-3">
                <span
                  className="grid size-9 shrink-0 place-items-center rounded-[10px]"
                  style={{ background: tint(w.color, 14), color: w.color }}
                >
                  <w.icon size={17} strokeWidth={2} />
                </span>
                <div
                  className={`min-w-0 flex-1 transition-opacity ${s.widgets[w.id] ? "" : "opacity-55"}`}
                >
                  <p className="truncate text-[14px] font-semibold leading-5">{w.name}</p>
                  <p className="truncate text-[12px] text-muted">{w.desc}</p>
                </div>
                <Switch
                  on={s.widgets[w.id]}
                  label={w.name}
                  onChange={(v) => s.setWidget(w.id, v)}
                />
              </div>
            ))}
          </div>
        </section>
      </div>

      <div className="flex gap-2 border-t border-line bg-surface px-4 pb-[calc(var(--safe-bottom)_+_20px)] pt-3">
        <button
          type="button"
          onClick={() => {
            s.resetWidgets();
            s.notify("Pano varsayılana döndü");
          }}
          className="h-12 rounded-full border border-line px-5 text-[14px] font-semibold transition hover:bg-sunken"
        >
          Sıfırla
        </button>
        <button
          type="button"
          onClick={() => {
            s.closeStudio();
            s.notify("Değişiklikler kaydedildi");
          }}
          className="h-12 flex-1 rounded-full bg-accent text-[15px] font-bold text-on-accent transition hover:brightness-110 active:scale-[0.98]"
        >
          Uygula
        </button>
      </div>
    </Sheet>
  );
}

function SectionTitle({ title, hint }: { title: string; hint: string }) {
  return (
    <div className="mb-3 flex items-baseline justify-between">
      <h3 className="text-[18px] font-serif font-medium leading-6">{title}</h3>
      <span className="font-mono text-[11px] text-muted">{hint}</span>
    </div>
  );
}
