import type { ReactNode } from "react";
import type { DocBlock, DocSlide, FigureKey } from "../lib/docTypes";
import { tint } from "./ui";

/* ------------------------------------------------------------------
   Vector figures — theme-aware SVG so they stay sharp at any zoom and
   can be inked over in the note canvas.
   ------------------------------------------------------------------ */

const INK = {
  stroke: "var(--ink)",
  strokeOpacity: 0.85,
  fill: "none",
  strokeLinecap: "round" as const,
};
const tick = "font-mono";

function Axes({
  ox,
  oy,
  w,
  h,
  xl,
  yl,
}: {
  ox: number;
  oy: number;
  w: number;
  h: number;
  xl: string;
  yl: string;
}) {
  return (
    <g>
      <path d={`M${ox} ${oy}H${ox + w}`} {...INK} strokeWidth={1.2} />
      <path
        d={`M${ox + w - 6} ${oy - 4}L${ox + w} ${oy}L${ox + w - 6} ${oy + 4}`}
        {...INK}
        strokeWidth={1.2}
      />
      <path d={`M${ox} ${oy}V${oy - h}`} {...INK} strokeWidth={1.2} />
      <path
        d={`M${ox - 4} ${oy - h + 6}L${ox} ${oy - h}L${ox + 4} ${oy - h + 6}`}
        {...INK}
        strokeWidth={1.2}
      />
      <text
        x={ox + w - 2}
        y={oy + 16}
        fontSize={12}
        className="font-serif"
        fontStyle="italic"
        fill="var(--ink)"
        textAnchor="end"
      >
        {xl}
      </text>
      <text
        x={ox - 10}
        y={oy - h + 10}
        fontSize={12}
        className="font-serif"
        fontStyle="italic"
        fill="var(--ink)"
        textAnchor="end"
      >
        {yl}
      </text>
    </g>
  );
}

const pathOf = (pts: [number, number][]) =>
  pts.map(([x, y], i) => `${i ? "L" : "M"}${x.toFixed(1)} ${y.toFixed(1)}`).join("");

function Integral({ riemann = false }: { riemann?: boolean }) {
  const xs = (x: number) => 40 + x * 72;
  const ys = (y: number) => 186 - y * 14;
  const curve: [number, number][] = [];
  for (let x = 0; x <= 3.35; x += 0.05) curve.push([xs(x), ys(x * x)]);
  const area: [number, number][] = [[xs(1), ys(0)]];
  for (let x = 1; x <= 3.0001; x += 0.05) area.push([xs(x), ys(x * x)]);
  area.push([xs(3), ys(0)]);
  return (
    <svg
      viewBox="0 0 320 210"
      className="block h-auto w-full"
      role="img"
      aria-label={riemann ? "Riemann toplamı grafiği" : "Eğri altındaki alan grafiği"}
    >
      {[1, 2, 3].map((x) => (
        <path key={x} d={`M${xs(x)} ${ys(0)}V${ys(11)}`} stroke="var(--line)" strokeWidth={1} />
      ))}
      {[3, 6, 9].map((y) => (
        <path key={y} d={`M${xs(0)} ${ys(y)}H${xs(3.6)}`} stroke="var(--line)" strokeWidth={1} />
      ))}
      {riemann ? (
        [0, 0.5, 1, 1.5, 2, 2.5].map((x) => {
          const h = (x + 0.5) ** 2;
          return (
            <rect
              key={x}
              x={xs(x)}
              y={ys(h)}
              width={36}
              height={h * 14}
              fill="var(--accent)"
              fillOpacity={0.12}
              stroke="var(--accent)"
              strokeOpacity={0.7}
              strokeWidth={1}
            />
          );
        })
      ) : (
        <path d={pathOf(area) + "Z"} fill="var(--accent)" fillOpacity={0.16} />
      )}
      {!riemann && (
        <>
          <path
            d={`M${xs(1)} ${ys(0)}V${ys(1)}`}
            stroke="var(--accent)"
            strokeWidth={1.2}
            strokeDasharray="3 3"
          />
          <path
            d={`M${xs(3)} ${ys(0)}V${ys(9)}`}
            stroke="var(--accent)"
            strokeWidth={1.2}
            strokeDasharray="3 3"
          />
        </>
      )}
      <Axes ox={40} oy={186} w={270} h={170} xl="x" yl="y" />
      <path
        d={pathOf(curve)}
        stroke="var(--ink)"
        strokeWidth={2}
        fill="none"
        strokeLinecap="round"
      />
      {[1, 2, 3].map((x) => (
        <text
          key={x}
          x={xs(x)}
          y={200}
          fontSize={9}
          textAnchor="middle"
          className={tick}
          fill="var(--muted)"
        >
          {x}
        </text>
      ))}
      {[3, 6, 9].map((y) => (
        <text
          key={y}
          x={33}
          y={ys(y) + 3}
          fontSize={9}
          textAnchor="end"
          className={tick}
          fill="var(--muted)"
        >
          {y}
        </text>
      ))}
      <text
        x={xs(3.05)}
        y={ys(10.6)}
        fontSize={13}
        className="font-serif"
        fontStyle="italic"
        fill="var(--ink)"
      >
        y = x²
      </text>
      {riemann ? (
        <text x={xs(0.15)} y={ys(8.6)} fontSize={11} className="font-mono" fill="var(--accent-ink)">
          n = 6 · Δx = 0,5
        </text>
      ) : (
        <>
          <text
            x={xs(2.25)}
            y={ys(1.6)}
            fontSize={13}
            textAnchor="middle"
            className="font-serif"
            fontStyle="italic"
            fill="var(--accent-ink)"
          >
            A = 26/3
          </text>
          <text
            x={xs(1)}
            y={ys(-0.95)}
            fontSize={10}
            textAnchor="middle"
            className="font-serif"
            fontStyle="italic"
            fill="var(--accent-ink)"
            dy={-3}
          >
            a
          </text>
          <text
            x={xs(3)}
            y={ys(-0.95)}
            fontSize={10}
            textAnchor="middle"
            className="font-serif"
            fontStyle="italic"
            fill="var(--accent-ink)"
            dy={-3}
          >
            b
          </text>
        </>
      )}
    </svg>
  );
}

function Box({
  x,
  y,
  w,
  h,
  label,
  hot = false,
  sub,
}: {
  x: number;
  y: number;
  w: number;
  h: number;
  label: string;
  hot?: boolean;
  sub?: string;
}) {
  return (
    <g>
      <rect
        x={x}
        y={y}
        width={w}
        height={h}
        rx={6}
        fill={hot ? "var(--accent)" : "var(--surface)"}
        fillOpacity={hot ? 0.14 : 1}
        stroke={hot ? "var(--accent)" : "var(--ink)"}
        strokeOpacity={hot ? 0.9 : 0.55}
        strokeWidth={1.2}
      />
      <text
        x={x + w / 2}
        y={y + h / 2 + (sub ? -1 : 4)}
        textAnchor="middle"
        fontSize={11}
        className="font-sans"
        fontWeight={600}
        fill="var(--ink)"
      >
        {label}
      </text>
      {sub && (
        <text
          x={x + w / 2}
          y={y + h / 2 + 11}
          textAnchor="middle"
          fontSize={8.5}
          className="font-mono"
          fill="var(--muted)"
        >
          {sub}
        </text>
      )}
    </g>
  );
}

function Arrow({ d, head, accent = false }: { d: string; head: string; accent?: boolean }) {
  const c = accent ? "var(--accent)" : "var(--ink)";
  return (
    <g
      stroke={c}
      strokeOpacity={accent ? 1 : 0.6}
      strokeWidth={1.3}
      fill="none"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <path d={d} />
      <path d={head} />
    </g>
  );
}

function Stack() {
  const vals = ["12", "7", "31", "5"];
  return (
    <svg
      viewBox="0 0 320 210"
      className="block h-auto w-full"
      role="img"
      aria-label="Yığın diyagramı"
    >
      <path
        d="M104 44V188H216V44"
        stroke="var(--ink)"
        strokeOpacity={0.7}
        strokeWidth={1.6}
        fill="none"
      />
      {vals.map((v, i) => (
        <Box key={v} x={112} y={150 - i * 36} w={96} h={30} label={v} hot={i === vals.length - 1} />
      ))}
      <Arrow d="M40 30C70 20 120 18 150 36" head="M141 30L150 36L141 40" accent />
      <text x={34} y={46} fontSize={11} className="font-mono" fill="var(--accent-ink)">
        push(5)
      </text>
      <Arrow d="M172 36C200 18 250 20 282 30" head="M274 24L282 30L273 35" />
      <text x={254} y={46} fontSize={11} className="font-mono" fill="var(--ink)">
        pop()
      </text>
      <Arrow d="M240 57H220" head="M226 52L220 57L226 62" accent />
      <text x={246} y={61} fontSize={10} className="font-mono" fill="var(--accent-ink)">
        TOP
      </text>
    </svg>
  );
}

function Queue() {
  const vals = ["3", "8", "1", "6", "4"];
  return (
    <svg
      viewBox="0 0 320 160"
      className="block h-auto w-full"
      role="img"
      aria-label="Kuyruk diyagramı"
    >
      {vals.map((v, i) => (
        <Box key={v} x={52 + i * 44} y={58} w={40} h={40} label={v} hot={i === 0} />
      ))}
      <Arrow d="M50 78H14" head="M20 73L14 78L20 83" accent />
      <text x={14} y={118} fontSize={10} className="font-mono" fill="var(--accent-ink)">
        dequeue()
      </text>
      <Arrow d="M308 78H274" head="M280 73L274 78L280 83" />
      <text x={306} y={118} fontSize={10} textAnchor="end" className="font-mono" fill="var(--ink)">
        enqueue(x)
      </text>
      <text
        x={72}
        y={46}
        fontSize={11}
        textAnchor="middle"
        className="font-serif"
        fontStyle="italic"
        fill="var(--ink)"
      >
        ön
      </text>
      <text
        x={248}
        y={46}
        fontSize={11}
        textAnchor="middle"
        className="font-serif"
        fontStyle="italic"
        fill="var(--ink)"
      >
        arka
      </text>
    </svg>
  );
}

function Complexity() {
  const ox = 36;
  const oy = 186;
  const W = 250;
  const H = 160;
  const series: { label: string; color: string; f: (n: number) => number }[] = [
    { label: "O(1)", color: "var(--sage)", f: () => 0.08 },
    { label: "O(log n)", color: "var(--slate)", f: (n) => (Math.log2(1 + 15 * n) / 4) * 0.42 },
    { label: "O(n)", color: "var(--ink)", f: (n) => n * 0.62 },
    {
      label: "O(n log n)",
      color: "var(--ochre)",
      f: (n) => ((n * Math.log2(1 + 15 * n)) / 4) * 0.8,
    },
    { label: "O(n²)", color: "var(--accent)", f: (n) => n * n * 1.15 },
  ];
  return (
    <svg
      viewBox="0 0 320 210"
      className="block h-auto w-full"
      role="img"
      aria-label="Karmaşıklık eğrileri"
    >
      {[0.25, 0.5, 0.75].map((g) => (
        <path key={g} d={`M${ox} ${oy - g * H}H${ox + W}`} stroke="var(--line)" />
      ))}
      <Axes ox={ox} oy={oy} w={W + 20} h={H + 14} xl="n" yl="işlem" />
      {series.map((s) => {
        const pts: [number, number][] = [];
        let end: [number, number] = [ox, oy];
        for (let n = 0; n <= 1.0001; n += 0.02) {
          const v = s.f(n);
          if (v > 1) break;
          end = [ox + n * W, oy - v * H];
          pts.push(end);
        }
        return (
          <g key={s.label}>
            <path
              d={pathOf(pts)}
              stroke={s.color}
              strokeWidth={1.8}
              fill="none"
              strokeLinecap="round"
            />
            <text
              x={Math.min(end[0] + 4, 300)}
              y={end[1] + (s.label === "O(1)" ? -4 : 3)}
              fontSize={9.5}
              className="font-mono"
              fill={s.color}
              textAnchor={end[0] > 262 ? "end" : "start"}
            >
              {s.label}
            </text>
          </g>
        );
      })}
    </svg>
  );
}

function Arch() {
  return (
    <svg
      viewBox="0 0 320 200"
      className="block h-auto w-full"
      role="img"
      aria-label="Sistem mimarisi diyagramı"
    >
      <Box x={10} y={82} w={80} h={36} label="Mobil Uygulama" sub="iOS · Android" />
      <Box x={120} y={82} w={80} h={36} label="API Geçidi" sub="REST · JWT" hot />
      <Box x={230} y={24} w={80} h={36} label="Etkinlik" sub="servis" />
      <Box x={230} y={88} w={80} h={36} label="Kimlik" sub="servis" />
      <Box x={230} y={152} w={80} h={36} label="PostgreSQL" sub="veritabanı" />
      <Box x={120} y={152} w={80} h={36} label="Bildirim" sub="FCM · APNs" />
      <Arrow d="M90 100H118" head="M112 95L118 100L112 105" accent />
      <Arrow d="M200 94C214 90 214 46 228 43" head="M221 40L228 43L222 48" />
      <Arrow d="M200 104H228" head="M222 99L228 104L222 109" />
      <Arrow d="M270 124V150" head="M265 144L270 150L275 144" />
      <Arrow d="M160 118V150" head="M155 144L160 150L165 144" />
    </svg>
  );
}

export const FIGURE_LABEL: Record<FigureKey, string> = {
  riemann: "Riemann toplamı",
  integral: "Eğri altı alan",
  stack: "Yığın diyagramı",
  queue: "Kuyruk diyagramı",
  complexity: "Karmaşıklık grafiği",
  arch: "Mimari diyagram",
};

export function DocFigure({ k }: { k: string }) {
  switch (k as FigureKey) {
    case "riemann":
      return <Integral riemann />;
    case "integral":
      return <Integral />;
    case "stack":
      return <Stack />;
    case "queue":
      return <Queue />;
    case "complexity":
      return <Complexity />;
    case "arch":
      return <Arch />;
    default:
      return null;
  }
}

/* ------------------------------------------------------------------
   Slide card — sizes in container-query units so the same component
   works as a full slide, a thumbnail and a note block.
   ------------------------------------------------------------------ */

export function SlideCard({
  slide,
  index,
  total,
  className = "",
}: {
  slide: DocSlide;
  index: number;
  total?: number;
  className?: string;
}) {
  const visual = slide.figure ? (
    <DocFigure k={slide.figure} />
  ) : slide.image ? (
    <img src={slide.image} alt="" className="max-h-full w-full object-contain" />
  ) : null;
  return (
    <div
      className={`@container relative aspect-video w-full overflow-hidden rounded-[10px] border border-line bg-surface ${className}`}
    >
      {slide.layout === "title" && !visual ? (
        <div className="flex h-full flex-col justify-center px-[8cqw]">
          <span className="h-[0.6cqw] w-[9cqw] rounded-full bg-accent" />
          <p className="mt-[3cqw] font-serif text-[7cqw] font-medium leading-[1.05] tracking-[-0.01em] text-ink">
            {slide.title}
          </p>
          {slide.bullets[0] && (
            <p className="mt-[2cqw] text-[3cqw] text-muted">{slide.bullets[0]}</p>
          )}
          {slide.bullets[1] && (
            <p className="mt-[1cqw] font-mono text-[2.2cqw] text-muted">{slide.bullets[1]}</p>
          )}
        </div>
      ) : (
        <div className="flex h-full flex-col px-[5cqw] pb-[4cqw] pt-[4.5cqw]">
          <p className="font-mono text-[2cqw] tracking-[0.14em] text-accent-ink">
            {String(index).padStart(2, "0")}
          </p>
          <p className="mt-[0.6cqw] font-serif text-[4.6cqw] font-medium leading-[1.1] text-ink">
            {slide.title}
          </p>
          <div
            className={`mt-[3cqw] grid min-h-0 flex-1 gap-[4cqw] ${visual ? "grid-cols-[1fr_1.15fr]" : "grid-cols-1"}`}
          >
            {slide.bullets.length > 0 && (
              <ul className="space-y-[1.4cqw]">
                {slide.bullets.map((b, i) => (
                  <li key={i} className="flex gap-[1.6cqw] text-[2.5cqw] leading-[1.4] text-ink">
                    <span className="mt-[1.1cqw] size-[0.9cqw] shrink-0 rounded-[0.2cqw] bg-accent" />
                    <span>{b}</span>
                  </li>
                ))}
              </ul>
            )}
            {visual && <div className="flex min-h-0 items-center justify-center">{visual}</div>}
          </div>
        </div>
      )}
      {total !== undefined && (
        <span className="absolute bottom-[2.5cqw] right-[3cqw] font-mono text-[1.8cqw] text-muted">
          {index} / {total}
        </span>
      )}
    </div>
  );
}

/* ---------- Read-only blocks for the paginated reader ---------- */

export function DocTable({
  rows,
  caption,
  summaryFrom,
}: {
  rows: string[][];
  caption?: string;
  summaryFrom?: number;
}) {
  return (
    <figure className="my-[1.2em]">
      <div className="overflow-x-auto rounded-[0.5em] border border-line">
        <table className="w-full border-collapse text-[0.86em]">
          <tbody>
            {rows.map((r, i) => (
              <tr
                key={i}
                className={`${i === 0 ? "bg-sunken font-semibold" : i % 2 === 0 ? "bg-sunken/35" : ""} ${
                  summaryFrom && i >= summaryFrom
                    ? "border-t border-ink/20 font-semibold"
                    : "border-t border-line first:border-t-0"
                }`}
              >
                {r.map((c, j) => (
                  <td key={j} className="whitespace-nowrap px-[0.8em] py-[0.5em] text-left">
                    {c}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {caption && (
        <figcaption className="mt-[0.5em] text-[0.78em] italic text-muted">{caption}</figcaption>
      )}
    </figure>
  );
}

export function FormulaView({ text, label }: { text: string; label?: string }) {
  return (
    <div className="my-[1em] rounded-[0.6em] border border-line bg-sunken/40 px-[1em] py-[0.8em] text-center">
      {label && (
        <p className="font-mono text-[0.62em] uppercase tracking-[0.16em] text-muted">{label}</p>
      )}
      <p className="mt-[0.2em] font-serif text-[1.3em] italic leading-snug text-ink">{text}</p>
    </div>
  );
}

export function DocBlockView({
  block,
  variant,
}: {
  block: DocBlock;
  variant: "pdf" | "doc";
}): ReactNode {
  const body = variant === "pdf" ? "font-serif text-[1.06em]" : "font-sans";
  switch (block.t) {
    case "h1":
      return (
        <h2
          className={`mb-[0.6em] font-serif text-[1.85em] font-medium leading-[1.12] tracking-[-0.01em] ${variant === "doc" ? "border-b border-line pb-[0.5em]" : ""}`}
        >
          {block.text}
        </h2>
      );
    case "h2":
      return (
        <h3
          className={`mb-[0.4em] mt-[1.3em] font-serif text-[1.28em] font-medium leading-snug ${variant === "doc" ? "text-accent-ink" : ""}`}
        >
          {block.text}
        </h3>
      );
    case "p":
      return <p className={`my-[0.55em] leading-[1.6] text-ink/90 ${body}`}>{block.text}</p>;
    case "bullet":
      return (
        <p className={`my-[0.35em] flex gap-[0.6em] leading-[1.55] ${body}`}>
          <span className="mt-[0.62em] size-[0.36em] shrink-0 rounded-full bg-ink/60" />
          <span>{block.text}</span>
        </p>
      );
    case "formula":
      return <FormulaView text={block.text} label={block.label} />;
    case "callout":
      return (
        <div
          className="my-[1em] rounded-[0.6em] border px-[1em] py-[0.8em]"
          style={{ background: tint(block.tone, 8), borderColor: tint(block.tone, 26) }}
        >
          <p
            className="font-mono text-[0.62em] uppercase tracking-[0.16em]"
            style={{ color: block.tone }}
          >
            {block.label}
          </p>
          <p className={`mt-[0.2em] leading-[1.55] ${body}`}>{block.text}</p>
        </div>
      );
    case "figure":
      return (
        <figure className="my-[1.1em]">
          <DocFigure k={block.figure} />
          {block.caption && (
            <figcaption className="mt-[0.4em] text-center text-[0.78em] italic text-muted">
              {block.caption}
            </figcaption>
          )}
        </figure>
      );
    case "image":
      return (
        <figure className="my-[1em]">
          <img
            src={block.src}
            alt={block.caption ?? ""}
            className="w-full rounded-[0.4em] border border-line"
          />
          {block.caption && (
            <figcaption className="mt-[0.4em] text-[0.78em] italic text-muted">
              {block.caption}
            </figcaption>
          )}
        </figure>
      );
    case "table":
      return <DocTable rows={block.rows} caption={block.caption} />;
  }
}
