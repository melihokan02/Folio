import { GraduationCap, LogOut, Pencil, Target, X } from "lucide-react";
import { Avatar, IconButton, Sheet } from "../components/ui";
import { useApp } from "../store";

export function ProfileSheet() {
  const s = useApp();
  const p = s.profile;
  if (!p) return null;
  const close = () => s.setProfileOpen(false);
  const rows = [
    {
      icon: GraduationCap,
      label: "Okul",
      value: [p.school, p.department].filter(Boolean).join(" · ") || "Belirtilmedi",
    },
    { icon: Target, label: "Günlük odak hedefi", value: `${p.goal} dakika` },
  ];
  return (
    <Sheet onClose={close} label="Profil">
      <div className="no-scrollbar overflow-y-auto px-5 pb-[calc(var(--safe-bottom)_+_16px)] pt-3">
        <div className="flex justify-end">
          <IconButton icon={X} label="Kapat" size={36} onClick={close} />
        </div>
        <div className="-mt-4 flex flex-col items-center text-center">
          <Avatar name={p.name} color={p.color} size={72} />
          <h2 className="mt-3 text-[22px] font-serif font-medium leading-7">{p.name}</h2>
          <p className="mt-0.5 text-[14px] text-muted">
            {p.age} yaş · {p.grade}
          </p>
        </div>
        <div className="mt-5 divide-y divide-line rounded-[16px] border border-line">
          {rows.map((r) => (
            <div key={r.label} className="flex items-center gap-3 px-4 py-3">
              <r.icon size={18} className="shrink-0 text-muted" />
              <div className="min-w-0">
                <p className="text-[12px] text-muted">{r.label}</p>
                <p className="truncate text-[15px] font-semibold">{r.value}</p>
              </div>
            </div>
          ))}
        </div>
        <div className="mt-4 grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => {
              close();
              s.setEditingProfile(true);
            }}
            className="flex h-12 items-center justify-center gap-2 rounded-full border border-line text-[14px] font-semibold transition hover:bg-sunken"
          >
            <Pencil size={15} />
            Düzenle
          </button>
          <button
            type="button"
            onClick={s.signOut}
            className="flex h-12 items-center justify-center gap-2 rounded-full border border-line text-[14px] font-semibold text-coral-ink transition hover:bg-coral/10"
          >
            <LogOut size={15} />
            Çıkış yap
          </button>
        </div>
      </div>
    </Sheet>
  );
}
