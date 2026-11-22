import { CONTENT_FONTS, type ContentFont } from "../store";

/**
 * The five content typefaces. Every label is set in its own face so the choice is felt, not read.
 * `list` is used in the editor's frosted popover, `cards` in the Studio sheet.
 */
export function FontOptions({
  value,
  onChange,
  variant = "list",
}: {
  value: ContentFont;
  onChange: (f: ContentFont) => void;
  variant?: "list" | "cards";
}) {
  if (variant === "cards")
    return (
      <div
        role="radiogroup"
        aria-label="Varsayılan yazı tipi"
        className="no-scrollbar -mx-4 flex gap-2 overflow-x-auto px-4 pb-1"
      >
        {CONTENT_FONTS.map((f) => {
          const on = f.id === value;
          return (
            <button
              key={f.id}
              type="button"
              role="radio"
              aria-checked={on}
              onClick={() => onChange(f.id)}
              className={`flex h-[104px] w-[108px] shrink-0 flex-col justify-between rounded-[16px] border p-3 text-left transition ${
                on ? "border-accent bg-accent/10" : "border-line bg-bg hover:border-ink/25"
              }`}
            >
              <span
                className={`leading-none ${on ? "text-accent-ink" : "text-ink"}`}
                style={{
                  fontFamily: f.family,
                  fontSize: 30 * f.scale,
                  fontWeight: f.id === "hand" ? 500 : 400,
                }}
              >
                Ağş
              </span>
              <span>
                <span
                  className="block truncate text-ink"
                  style={{
                    fontFamily: f.family,
                    fontSize: 14 * f.scale,
                    fontWeight: f.id === "hand" ? 500 : 500,
                  }}
                >
                  {f.label}
                </span>
                <span className="mt-0.5 block truncate text-[10.5px] text-muted">{f.desc}</span>
              </span>
            </button>
          );
        })}
      </div>
    );

  return (
    <div role="radiogroup" aria-label="Yazı tipi" className="flex flex-col gap-0.5">
      {CONTENT_FONTS.map((f) => {
        const on = f.id === value;
        return (
          <button
            key={f.id}
            type="button"
            role="radio"
            aria-checked={on}
            onClick={() => onChange(f.id)}
            className={`flex items-center gap-3 rounded-[16px] border px-3 py-2 text-left transition ${
              on ? "border-accent bg-accent/10" : "border-transparent hover:bg-sunken/70"
            }`}
          >
            <span
              className={`w-9 shrink-0 text-center leading-none ${on ? "text-accent-ink" : "text-ink"}`}
              style={{ fontFamily: f.family, fontSize: 22 * f.scale }}
            >
              Aa
            </span>
            <span className="min-w-0 flex-1">
              <span
                className="block truncate leading-5 text-ink"
                style={{
                  fontFamily: f.family,
                  fontSize: 16 * f.scale,
                  fontWeight: f.id === "hand" ? 500 : 400,
                }}
              >
                {f.label}
              </span>
              <span className="block truncate text-[11px] leading-4 text-muted">{f.desc}</span>
            </span>
            <span
              aria-hidden
              className={`size-1.5 shrink-0 rounded-full bg-accent transition-opacity ${on ? "opacity-100" : "opacity-0"}`}
            />
          </button>
        );
      })}
    </div>
  );
}
