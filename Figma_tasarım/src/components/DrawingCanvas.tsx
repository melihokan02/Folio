import { useCallback, useEffect, useRef, useState, type PointerEvent } from "react";
import { Eraser, Highlighter, Pen, Type } from "lucide-react";

export type DrawTool = "pen" | "highlighter" | "eraser";
export type Tool = "text" | DrawTool;
export type InkColor = "ink" | "clay" | "sage" | "slate" | "ochre";
export type Stroke = {
  tool: DrawTool;
  color: InkColor;
  width: number;
  points: [number, number][];
};

/** Fountain-pen inks; theme-aware so espresso turns to bone on dark paper. */
export const INK: Record<InkColor, { label: string; css: string }> = {
  ink: { label: "Espresso", css: "var(--ink)" },
  clay: { label: "Terrakota", css: "var(--accent)" },
  sage: { label: "Botanik Yeşil", css: "var(--sage)" },
  slate: { label: "Arduvaz", css: "var(--slate)" },
  ochre: { label: "Okra", css: "var(--ochre)" },
};

const WIDTH: Record<DrawTool, number> = { pen: 2.5, highlighter: 18, eraser: 26 };

/** Canvas can't read CSS variables, so theme-dependent inks are resolved at paint time. */
function resolve(color: InkColor) {
  const css = INK[color].css;
  if (!css.startsWith("var(")) return css;
  return (
    getComputedStyle(document.documentElement).getPropertyValue(css.slice(4, -1)).trim() ||
    "#1A1A1A"
  );
}

function paint(ctx: CanvasRenderingContext2D, s: Stroke) {
  const pts = s.points;
  if (!pts.length) return;
  ctx.save();
  ctx.lineCap = "round";
  ctx.lineJoin = "round";
  ctx.lineWidth = s.width;
  if (s.tool === "eraser") {
    ctx.globalCompositeOperation = "destination-out";
    ctx.strokeStyle = "#000";
  } else {
    ctx.strokeStyle = resolve(s.color);
    if (s.tool === "highlighter") ctx.globalAlpha = 0.32;
  }
  ctx.beginPath();
  ctx.moveTo(pts[0][0], pts[0][1]);
  if (pts.length === 1) ctx.lineTo(pts[0][0] + 0.01, pts[0][1]);
  for (let i = 1; i < pts.length - 1; i++) {
    const [x, y] = pts[i];
    const [nx, ny] = pts[i + 1];
    ctx.quadraticCurveTo(x, y, (x + nx) / 2, (y + ny) / 2);
  }
  if (pts.length > 1) {
    const l = pts[pts.length - 1];
    ctx.lineTo(l[0], l[1]);
  }
  ctx.stroke();
  ctx.restore();
}

/** HTML5 canvas ink layer that covers its positioned parent. */
export function DrawingLayer({
  strokes,
  onAdd,
  tool,
  color,
  theme,
}: {
  strokes: Stroke[];
  onAdd: (s: Stroke) => void;
  tool: Tool;
  color: InkColor;
  theme: string;
}) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const current = useRef<Stroke | null>(null);
  const [size, setSize] = useState({ w: 0, h: 0 });

  useEffect(() => {
    const el = canvasRef.current?.parentElement;
    if (!el) return;
    const ro = new ResizeObserver(() => setSize({ w: el.clientWidth, h: el.clientHeight }));
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const redraw = useCallback(() => {
    const c = canvasRef.current;
    if (!c) return;
    const ctx = c.getContext("2d");
    if (!ctx) return;
    const dpr = window.devicePixelRatio || 1;
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.clearRect(0, 0, c.width, c.height);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    strokes.forEach((s) => paint(ctx, s));
    if (current.current) paint(ctx, current.current);
  }, [strokes]);

  useEffect(() => {
    const c = canvasRef.current;
    if (!c || !size.w) return;
    const dpr = window.devicePixelRatio || 1;
    c.width = Math.round(size.w * dpr);
    c.height = Math.round(size.h * dpr);
    c.style.width = `${size.w}px`;
    c.style.height = `${size.h}px`;
    redraw();
  }, [size, redraw, theme]);

  const pt = (e: PointerEvent): [number, number] => {
    const r = canvasRef.current!.getBoundingClientRect();
    return [e.clientX - r.left, e.clientY - r.top];
  };
  const drawing = tool !== "text";
  const finish = () => {
    if (current.current) onAdd(current.current);
    current.current = null;
  };

  return (
    <canvas
      ref={canvasRef}
      aria-label="Çizim katmanı"
      className={`absolute left-0 top-0 z-10 ${drawing ? "cursor-crosshair touch-none" : "pointer-events-none"}`}
      onPointerDown={(e) => {
        if (tool === "text") return;
        e.currentTarget.setPointerCapture(e.pointerId);
        current.current = { tool, color, width: WIDTH[tool], points: [pt(e)] };
        redraw();
      }}
      onPointerMove={(e) => {
        if (!current.current) return;
        current.current.points.push(pt(e));
        redraw();
      }}
      onPointerUp={finish}
      onPointerCancel={finish}
    />
  );
}

const TOOLS = [
  { id: "text", label: "Yazı", icon: Type },
  { id: "pen", label: "Kalem", icon: Pen },
  { id: "highlighter", label: "Fosforlu", icon: Highlighter },
  { id: "eraser", label: "Silgi", icon: Eraser },
] as const;

export function NoteDock({
  tool,
  onTool,
  color,
  onColor,
}: {
  tool: Tool;
  onTool: (t: Tool) => void;
  color: InkColor;
  onColor: (c: InkColor) => void;
}) {
  const active = TOOLS.find((t) => t.id === tool)!;
  const status =
    tool === "text"
      ? "Yazı modu · çizmek için kalemi seç"
      : tool === "eraser"
        ? "Silgi · çizimleri siler"
        : `${active.label} · ${INK[color].label}`;
  return (
    <div className="flex flex-col items-center gap-2">
      <div className="flex items-center gap-2 whitespace-nowrap rounded-full border border-line bg-surface/70 px-3 py-1 font-mono text-[10.5px] tracking-[0.02em] text-muted backdrop-blur-md">
        {tool !== "text" && tool !== "eraser" && (
          <span className="size-2.5 rounded-full" style={{ background: INK[color].css }} />
        )}
        {status}
      </div>
      <div
        role="toolbar"
        aria-label="Çizim araçları"
        className="flex items-center rounded-[22px] border border-line bg-surface/70 p-1.5 shadow-float backdrop-blur-md backdrop-saturate-150"
      >
        <div className="flex gap-1">
          {TOOLS.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              type="button"
              aria-label={label}
              title={label}
              aria-pressed={tool === id}
              onClick={() => onTool(id)}
              className={`grid size-9 place-items-center rounded-[14px] transition-all duration-200 ${
                tool === id
                  ? "bg-accent/12 text-accent-ink ring-1 ring-accent/35 ring-inset"
                  : "text-muted hover:bg-sunken hover:text-ink"
              }`}
            >
              <Icon size={18} strokeWidth={1.6} />
            </button>
          ))}
        </div>
        <span className="mx-1.5 h-6 w-px bg-line" />
        <div className="flex gap-1">
          {(Object.keys(INK) as InkColor[]).map((c) => (
            <button
              key={c}
              type="button"
              aria-label={INK[c].label}
              title={INK[c].label}
              aria-pressed={color === c}
              onClick={() => {
                onColor(c);
                if (tool === "text" || tool === "eraser") onTool("pen");
              }}
              className="grid size-6 place-items-center rounded-full"
            >
              <span
                className="size-[18px] rounded-full transition-shadow"
                style={{
                  // a wet-ink highlight so swatches read as bottled fountain-pen ink
                  background: `radial-gradient(circle at 34% 30%, rgb(255 255 255 / 0.38), transparent 46%), ${INK[c].css}`,
                  boxShadow:
                    color === c
                      ? `0 0 0 2px var(--surface), 0 0 0 3.5px ${INK[c].css}`
                      : "inset 0 0 0 1px rgb(0 0 0/0.08)",
                }}
              />
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
