import { ChevronRight } from "lucide-react";
import { KIND_META, docCount, fmtSize, type ImportedDoc } from "../lib/docTypes";
import { tint } from "./ui";

/** Dog-eared document chip carrying the file extension in mono. */
export function FileBadge({
  doc,
  size = 44,
}: {
  doc: Pick<ImportedDoc, "kind" | "ext">;
  size?: number;
}) {
  const m = KIND_META[doc.kind];
  return (
    <span
      className="relative grid shrink-0 place-items-center overflow-hidden rounded-[10px] rounded-tr-[4px] border font-mono font-semibold uppercase"
      style={{
        width: size * 0.84,
        height: size,
        background: tint(m.color, 10),
        borderColor: tint(m.color, 28),
        color: m.ink,
        fontSize: Math.max(8.5, size * 0.22),
      }}
    >
      <span
        aria-hidden
        className="absolute right-0 top-0 size-[28%]"
        style={{
          background: `linear-gradient(225deg, var(--surface) 50%, ${tint(m.color, 30)} 50%)`,
        }}
      />
      <span className="mt-[18%]">{doc.ext.slice(0, 4)}</span>
    </span>
  );
}

export function SampleRow({ doc, onClick }: { doc: ImportedDoc; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex w-full items-center gap-3 rounded-[16px] border border-line bg-surface p-3 text-left transition hover:border-ink/20 active:scale-[0.99]"
    >
      <FileBadge doc={doc} />
      <span className="min-w-0 flex-1">
        <span className="block truncate text-[14px] font-medium leading-5 text-ink">
          {doc.name}
        </span>
        <span className="mt-0.5 block truncate font-mono text-[11px] text-muted">
          {KIND_META[doc.kind].label} · {docCount(doc)} · {fmtSize(doc.size)}
        </span>
      </span>
      <ChevronRight size={16} className="shrink-0 text-muted" />
    </button>
  );
}
