import { useState, type ReactNode } from "react";
import { Plus } from "lucide-react";
import {
  BottomNav,
  DrawingDock,
  Eyebrow,
  NotebookCover,
  PriorityBadge,
  Spec,
  TaskItem,
} from "../components/ui";

const TOKENS = [
  { name: "bg/primary", light: "#FAF8F5", dark: "#121316" },
  { name: "surface/card", light: "#FFFFFF", dark: "#1C1E24" },
  { name: "border", light: "#E8E4DD", dark: "#2A2D35" },
  { name: "text/primary", light: "#1A1A1A", dark: "#F3F4F6" },
  { name: "text/secondary", light: "#6B7280", dark: "#9CA3AF" },
];
const ACCENTS = [
  { name: "accent/ink-blue", hex: "var(--accent)" },
  { name: "tag/amber", hex: "var(--ochre)" },
  { name: "tag/sage", hex: "var(--sage)" },
  { name: "tag/coral", hex: "var(--accent)" },
];

function Panel({
  title,
  children,
  className = "",
}: {
  title: string;
  children: ReactNode;
  className?: string;
}) {
  return (
    <section className={`rounded-[24px] border border-line bg-surface p-6 ${className}`}>
      <Eyebrow className="mb-5">{title}</Eyebrow>
      {children}
    </section>
  );
}

export function ComponentsFrame() {
  const [a, setA] = useState(false);
  const [b, setB] = useState(true);
  const [c, setC] = useState(false);
  const [d, setD] = useState(false);

  return (
    <div className="w-full max-w-[1280px] rounded-[40px] border border-line bg-bg p-6 shadow-soft transition-colors duration-300 md:p-10">
      <div className="mb-8 flex flex-wrap items-end justify-between gap-4">
        <div>
          <Eyebrow>Frame · Components</Eyebrow>
          <h2 className="mt-2 text-[32px] font-extrabold leading-10 tracking-[-0.02em]">
            Bileşen Kütüphanesi
          </h2>
          <p className="mt-2 max-w-[560px] text-[15px] leading-6 text-muted">
            Tüm ekranlar bu parçalardan kurulur. Her bileşen tema tokenlarına bağlıdır, bu yüzden
            Açık/Koyu geçişinde otomatik uyum sağlar. Hepsi etkileşimlidir; deneyin.
          </p>
        </div>
        <p className="font-mono text-[11px] text-muted">8pt ızgara · 16px kenar · 16–20px köşe</p>
      </div>

      <div className="grid gap-6 lg:grid-cols-12">
        <Panel title="Renk Tokenları · Açık / Koyu" className="lg:col-span-7">
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
            {TOKENS.map((t) => (
              <div key={t.name} className="overflow-hidden rounded-[16px] border border-line">
                <div className="flex h-16">
                  <div className="flex-1" style={{ background: t.light }} />
                  <div className="flex-1" style={{ background: t.dark }} />
                </div>
                <div className="px-3 py-2">
                  <p className="text-[12px] font-semibold">{t.name}</p>
                  <p className="font-mono text-[10px] text-muted">
                    {t.light} · {t.dark}
                  </p>
                </div>
              </div>
            ))}
            <div className="overflow-hidden rounded-[16px] border border-line">
              <div className="grid h-16 grid-cols-4">
                {ACCENTS.map((x) => (
                  <div key={x.hex} style={{ background: x.hex }} />
                ))}
              </div>
              <div className="px-3 py-2">
                <p className="text-[12px] font-semibold">accent + tag</p>
                <p className="font-mono text-[10px] text-muted">3B5BDB F59E0B 10B981 EC4899</p>
              </div>
            </div>
          </div>
        </Panel>

        <Panel title="Tipografi" className="lg:col-span-5">
          <div className="space-y-4">
            <div>
              <p className="font-mono text-[10px] text-muted">
                Plus Jakarta Sans · Başlık 30/36 · ExtraBold
              </p>
              <p className="text-[30px] font-extrabold leading-9 tracking-[-0.02em]">
                Günaydın, Elif
              </p>
            </div>
            <div>
              <p className="font-mono text-[10px] text-muted">
                Plus Jakarta Sans · Gövde 15/22 · Medium
              </p>
              <p className="text-[15px] font-medium leading-[22px]">Termodinamik problem seti 4</p>
            </div>
            <div>
              <p className="font-mono text-[10px] text-muted">JetBrains Mono · Meta 11/16</p>
              <p className="font-mono text-[13px]">14.10.2025 · 10:04 · 25 dk</p>
            </div>
            <div>
              <p className="font-mono text-[10px] text-muted">Caveat · Planlayıcı başlığı 22–32</p>
              <p className="font-hand text-[30px] font-semibold leading-8 text-accent-ink">
                bugün de harika olacak
              </p>
            </div>
          </div>
        </Panel>

        <Panel title="Bottom Navigation Bar" className="lg:col-span-6">
          <div className="space-y-6">
            <Spec name="BottomNav / Interactive">
              <div className="max-w-[361px]">
                <BottomNav initial="today" />
              </div>
            </Spec>
            <div className="grid gap-6 sm:grid-cols-2">
              <Spec name="BottomNav / Agenda active">
                <BottomNav initial="agenda" />
              </Spec>
              <Spec name="BottomNav / Focus active">
                <BottomNav initial="focus" />
              </Spec>
            </div>
          </div>
        </Panel>

        <Panel title="Task Item" className="lg:col-span-6">
          <div className="grid gap-x-6 gap-y-2 sm:grid-cols-2">
            <Spec name="TaskItem / Unchecked">
              <div className="rounded-[16px] border border-line bg-bg px-4">
                <TaskItem title="Vize için flash kart hazırla" done={a} onToggle={() => setA(!a)} />
              </div>
            </Spec>
            <Spec name="TaskItem / Checked">
              <div className="rounded-[16px] border border-line bg-bg px-4">
                <TaskItem title="Lineer Cebir dersine katıl" done={b} onToggle={() => setB(!b)} />
              </div>
            </Spec>
            <Spec name="TaskItem / Time tag">
              <div className="rounded-[16px] border border-line bg-bg px-4">
                <TaskItem
                  title="Lab raporunu teslim et"
                  time="17:30"
                  kind="deadline"
                  done={c}
                  onToggle={() => setC(!c)}
                />
              </div>
            </Spec>
            <Spec name="TaskItem / Priority badge">
              <div className="rounded-[16px] border border-line bg-bg px-4">
                <TaskItem
                  title="Problem seti 4"
                  time="13:30"
                  priority="high"
                  kind="study"
                  done={d}
                  onToggle={() => setD(!d)}
                />
              </div>
            </Spec>
          </div>
          <Spec name="PriorityBadge / Variants" className="mt-4">
            <div className="flex gap-2">
              <PriorityBadge priority="high" />
              <PriorityBadge priority="medium" />
              <PriorityBadge priority="low" />
            </div>
          </Spec>
        </Panel>

        <Panel title="Notebook Cover" className="lg:col-span-6">
          <div className="grid grid-cols-3 gap-4 sm:gap-6">
            <Spec name="Cover / Linen">
              <NotebookCover
                variant="linen"
                title="Termodinamik"
                subtitle="Hafta 1–14"
                className="w-full"
              />
            </Spec>
            <Spec name="Cover / Kraft">
              <NotebookCover variant="kraft" title="Günlük" subtitle="2025" className="w-full" />
            </Spec>
            <Spec name="Cover / Sage">
              <NotebookCover
                variant="sage"
                title="Org. Kimya"
                subtitle="Lab notları"
                className="w-full"
              />
            </Spec>
          </div>
        </Panel>

        <Panel title="Floating Drawing Tool Dock · FAB" className="lg:col-span-6">
          <div className="space-y-8">
            <Spec name="DrawingDock / Default">
              <div className="flex rounded-[20px] bg-bg p-6 pt-14 dot-grid">
                <DrawingDock showStatus />
              </div>
            </Spec>
            <div className="flex flex-wrap gap-8">
              <Spec name="FAB / Rest">
                <span className="grid size-14 place-items-center rounded-full bg-accent text-on-accent">
                  <Plus size={26} strokeWidth={2.25} />
                </span>
              </Spec>
              <Spec name="FAB / Open">
                <span className="grid size-14 place-items-center rounded-full bg-accent text-on-accent">
                  <Plus size={26} strokeWidth={2.25} className="rotate-45" />
                </span>
              </Spec>
              <Spec name="Tag / Chip">
                <div className="flex gap-2">
                  <span className="rounded-full bg-accent/12 px-2.5 py-1 text-[12px] font-semibold text-accent-ink">
                    #termodinamik
                  </span>
                  <span className="rounded-full bg-amber/15 px-2.5 py-1 text-[12px] font-semibold text-amber-ink">
                    #vize
                  </span>
                </div>
              </Spec>
            </div>
          </div>
        </Panel>
      </div>
    </div>
  );
}
