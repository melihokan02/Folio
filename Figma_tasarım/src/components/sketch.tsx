import { useRef, useState, type PointerEvent, type ReactNode } from "react";

type Pt = [number, number];

const rnd = (i: number, seed: number) => {
  const x = Math.sin(i * 127.1 + seed * 311.7) * 43758.5453;
  return x - Math.floor(x);
};

const f = (n: number) => n.toFixed(1);

/** Quadratic-midpoint smoothing so freehand strokes look like ink, not polylines. */
export function smooth(pts: Pt[]): string {
  if (pts.length === 0) return "";
  if (pts.length < 3) {
    const a = pts[0];
    const b = pts[pts.length - 1];
    return `M${f(a[0])} ${f(a[1])} L${f(b[0] + 0.01)} ${f(b[1])}`;
  }
  let d = `M${f(pts[0][0])} ${f(pts[0][1])}`;
  for (let i = 1; i < pts.length - 1; i++) {
    const [x, y] = pts[i];
    const [nx, ny] = pts[i + 1];
    d += ` Q${f(x)} ${f(y)} ${f((x + nx) / 2)} ${f((y + ny) / 2)}`;
  }
  const last = pts[pts.length - 1];
  return d + ` L${f(last[0])} ${f(last[1])}`;
}

/** Hand-drawn loop that slightly overshoots its start, like a pen circling a word. */
export function wobblyEllipse(
  cx: number,
  cy: number,
  rx: number,
  ry: number,
  seed = 1,
  jitter = 0.05,
) {
  const pts: Pt[] = [];
  const n = 26;
  const start = rnd(0, seed) * Math.PI * 2;
  const sweep = Math.PI * 2 + 0.5;
  for (let i = 0; i <= n; i++) {
    const a = start + (sweep * i) / n;
    const k = 1 + (rnd(i, seed) - 0.5) * jitter * 2 + (i / n) * 0.06;
    pts.push([cx + Math.cos(a) * rx * k, cy + Math.sin(a) * ry * k]);
  }
  return smooth(pts);
}

export function wobblyLine(x1: number, y1: number, x2: number, y2: number, seed = 1, bend = 0) {
  const pts: Pt[] = [];
  const n = 8;
  const dx = x2 - x1;
  const dy = y2 - y1;
  const len = Math.hypot(dx, dy) || 1;
  const px = -dy / len;
  const py = dx / len;
  for (let i = 0; i <= n; i++) {
    const t = i / n;
    const off = bend * Math.sin(Math.PI * t) + (i > 0 && i < n ? (rnd(i, seed) - 0.5) * 2 : 0);
    pts.push([x1 + dx * t + px * off, y1 + dy * t + py * off]);
  }
  return smooth(pts);
}

export function arrowHead(x1: number, y1: number, x2: number, y2: number, s = 8) {
  const a = Math.atan2(y2 - y1, x2 - x1);
  return `M${f(x2 + Math.cos(a + 2.55) * s)} ${f(y2 + Math.sin(a + 2.55) * s)} L${f(x2)} ${f(y2)} L${f(
    x2 + Math.cos(a - 2.55) * s,
  )} ${f(y2 + Math.sin(a - 2.55) * s)}`;
}

export function curve(fn: (x: number) => number, from: number, to: number, step = 12, seed = 1) {
  const pts: Pt[] = [];
  for (let x = from, i = 0; x <= to; x += step, i++)
    pts.push([x, fn(x) + (rnd(i, seed) - 0.5) * 1.6]);
  return smooth(pts);
}

/** Freehand drawing surface; `children` is pre-existing SVG ink. */
export function SketchPad({
  paths,
  onAdd,
  color = "var(--accent)",
  width = 2.5,
  viewBox,
  children,
  label,
}: {
  paths: SketchPath[];
  onAdd: (d: string) => void;
  color?: string;
  width?: number;
  viewBox?: string;
  children?: ReactNode;
  label: string;
}) {
  const svgRef = useRef<SVGSVGElement>(null);
  const current = useRef<Pt[] | null>(null);
  const [live, setLive] = useState("");

  // Convert screen coordinates into the SVG's user space so scaled viewBoxes stay accurate.
  const point = (e: PointerEvent): Pt => {
    const svg = svgRef.current!;
    const m = svg.getScreenCTM();
    if (!m) {
      const r = svg.getBoundingClientRect();
      return [e.clientX - r.left, e.clientY - r.top];
    }
    const p = new DOMPoint(e.clientX, e.clientY).matrixTransform(m.inverse());
    return [p.x, p.y];
  };

  return (
    <svg
      ref={svgRef}
      role="img"
      aria-label={label}
      viewBox={viewBox}
      preserveAspectRatio="xMidYMid meet"
      className="absolute inset-0 h-full w-full cursor-crosshair touch-none"
      onPointerDown={(e) => {
        e.currentTarget.setPointerCapture(e.pointerId);
        current.current = [point(e)];
        setLive(smooth(current.current));
      }}
      onPointerMove={(e) => {
        if (!current.current) return;
        current.current.push(point(e));
        setLive(smooth(current.current));
      }}
      onPointerUp={() => {
        if (current.current) onAdd(smooth(current.current));
        current.current = null;
        setLive("");
      }}
      onPointerCancel={() => {
        current.current = null;
        setLive("");
      }}
    >
      {children}
      <g fill="none" strokeWidth={width} strokeLinecap="round" strokeLinejoin="round">
        {paths.map((p, i) => (
          <path key={i} d={p.d} stroke={p.color} />
        ))}
        {live && <path d={live} stroke={color} />}
      </g>
    </svg>
  );
}

export type SketchPath = { d: string; color: string };
export type Sketch = {
  id: string;
  title: string;
  time: string;
  w: number;
  h: number;
  paths: SketchPath[];
  seed?: boolean;
};

/** Pre-drawn P–V diagram used as the starter quick sketch (designed for a 345×152 viewBox). */
export function PvDiagram() {
  const ink = {
    fill: "none",
    stroke: "var(--ink)",
    strokeWidth: 1.8,
    strokeLinecap: "round" as const,
    opacity: 0.85,
  };
  const pv = (x: number) => 124 - 2288 / (x - 20);
  return (
    <g>
      <path d={wobblyLine(30, 124, 30, 22, 3)} {...ink} />
      <path d={arrowHead(30, 40, 30, 20, 7)} {...ink} />
      <path d={wobblyLine(30, 124, 200, 124, 4)} {...ink} />
      <path d={arrowHead(180, 124, 202, 124, 7)} {...ink} />
      <path
        d={curve(pv, 46, 190, 12, 2)}
        {...ink}
        stroke="var(--accent)"
        strokeWidth={2.2}
        opacity={1}
      />
      <circle cx={62} cy={pv(62)} r={3.5} fill="var(--accent)" />
      <circle cx={154} cy={pv(154)} r={3.5} fill="var(--accent)" />
      <g className="font-hand" fill="var(--ink)" fontSize={18}>
        <text x={12} y={30}>
          P
        </text>
        <text x={194} y={144}>
          V
        </text>
        <text x={68} y={pv(62) - 2} fontSize={16}>
          1
        </text>
        <text x={156} y={pv(154) - 8} fontSize={16}>
          2
        </text>
        <text x={96} y={80} fontSize={17} fill="var(--accent-ink)" transform="rotate(-14 96 80)">
          izotermal
        </text>
      </g>
      <g className="font-hand">
        <text x={232} y={62} fontSize={32} fontWeight={700} fill="var(--accent)">
          ΔS ≥ 0
        </text>
        <path
          d={wobblyLine(230, 72, 318, 69, 7, 2)}
          fill="none"
          stroke="var(--accent)"
          strokeWidth={2}
          strokeLinecap="round"
        />
        <text x={246} y={100} fontSize={20} fill="var(--muted)">
          unutma!
        </text>
      </g>
    </g>
  );
}

export function SketchThumb({ sketch, className = "" }: { sketch: Sketch; className?: string }) {
  return (
    <svg
      viewBox={`0 0 ${sketch.w} ${sketch.h}`}
      preserveAspectRatio="xMidYMid meet"
      className={`pointer-events-none block h-full w-full ${className}`}
      aria-hidden
    >
      {sketch.seed && <PvDiagram />}
      <g fill="none" strokeWidth={2.5} strokeLinecap="round" strokeLinejoin="round">
        {sketch.paths.map((p, i) => (
          <path key={i} d={p.d} stroke={p.color} />
        ))}
      </g>
    </svg>
  );
}
