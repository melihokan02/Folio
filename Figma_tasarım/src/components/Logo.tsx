/** Folio mark: a dotted page with a folded corner and a hand-inked "f". */
export function LogoMark({ size = 64 }: { size?: number }) {
  const dots = [];
  for (let y = 0; y < 4; y++) for (let x = 0; x < 3; x++) dots.push([22 + x * 7, 24 + y * 7]);
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" role="img" aria-label="Folio">
      <defs>
        <linearGradient id="folio-bg" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#D06A45" />
          <stop offset="1" stopColor="#9E3F21" />
        </linearGradient>
      </defs>
      <rect width="64" height="64" rx="18" fill="url(#folio-bg)" />
      <rect
        x="17"
        y="12"
        width="30"
        height="40"
        rx="5"
        fill="#fff"
        opacity="0.28"
        transform="rotate(-9 32 32)"
      />
      <path d="M20 13h19l8 8v27a3 3 0 0 1-3 3H20a3 3 0 0 1-3-3V16a3 3 0 0 1 3-3z" fill="#FBF8F1" />
      <path d="M39 13v5.5a2.5 2.5 0 0 0 2.5 2.5H47z" fill="#E2DDD2" />
      {dots.map(([cx, cy]) => (
        <circle key={`${cx}-${cy}`} cx={cx} cy={cy} r="0.9" fill="#D3CCBE" />
      ))}
      <path
        d="M26 45c1.6-7 2.8-15.5 6.4-20.2 2.2-2.9 5.6-3 6.4-1.2"
        fill="none"
        stroke="#191816"
        strokeWidth="3.2"
        strokeLinecap="round"
      />
      <path
        d="M25 33.5l11.5-1.2"
        fill="none"
        stroke="#191816"
        strokeWidth="3.2"
        strokeLinecap="round"
      />
      <circle cx="42.5" cy="43.5" r="3.6" fill="#C45531" />
    </svg>
  );
}

export function Logo({ size = 72 }: { size?: number }) {
  return (
    <div className="flex flex-col items-center text-center">
      <div className="rounded-[22px] shadow-float">
        <LogoMark size={size} />
      </div>
      <p className="mt-4 font-serif text-[40px] font-medium italic leading-10 tracking-[-0.02em]">
        Folio
      </p>
      <p className="-rotate-1 font-hand text-[22px] leading-6 text-accent-ink">
        dijital kırtasiye, modüler planlayıcı
      </p>
    </div>
  );
}
