import { useState, type FormEvent, type ReactNode } from "react";
import { ArrowRight, Lock, Star } from "lucide-react";
import { Avatar, NotebookCover } from "../components/ui";
import { Logo } from "../components/Logo";
import { ThemeToggle } from "../components/ThemeToggle";
import { firstName, useApp } from "../store";

const GRADES = ["Hazırlık", "1. sınıf", "2. sınıf", "3. sınıf", "4. sınıf", "Yüksek lisans"];
const GOALS = [60, 90, 120, 180];
const COLORS = ["#C45531", "#2E5A44", "#3D5E70", "#B58228"];

const inputCls =
  "h-12 w-full rounded-[14px] border bg-bg px-4 text-[16px] font-medium outline-none transition placeholder:text-muted/70 focus:border-accent focus:ring-2 focus:ring-accent/20";

function Label({ children, htmlFor }: { children: ReactNode; htmlFor?: string }) {
  return (
    <label htmlFor={htmlFor} className="mb-1.5 block text-[12px] font-semibold text-muted">
      {children}
    </label>
  );
}

function Chip({
  on,
  onClick,
  children,
}: {
  on: boolean;
  onClick: () => void;
  children: ReactNode;
}) {
  return (
    <button
      type="button"
      aria-pressed={on}
      onClick={onClick}
      className={`flex h-9 shrink-0 items-center rounded-full border px-3 text-[13px] font-semibold transition ${
        on ? "border-accent bg-accent/10 text-accent-ink" : "border-line text-muted hover:text-ink"
      }`}
    >
      {children}
    </button>
  );
}

export function LoginScreen() {
  const s = useApp();
  const initial = s.editingProfile ? s.profile : null;
  const [name, setName] = useState(initial?.name ?? "");
  const [age, setAge] = useState(initial ? String(initial.age) : "");
  const [school, setSchool] = useState(initial?.school ?? "");
  const [department, setDepartment] = useState(initial?.department ?? "");
  const [grade, setGrade] = useState(initial?.grade ?? "2. sınıf");
  const [goal, setGoal] = useState(initial?.goal ?? 120);
  const [color, setColor] = useState(initial?.color ?? COLORS[0]);
  const [touched, setTouched] = useState(false);

  const ageNum = Number(age);
  const nameOk = name.trim().length >= 2;
  const ageOk = /^\d+$/.test(age) && ageNum >= 10 && ageNum <= 99;

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!nameOk || !ageOk) {
      setTouched(true);
      return;
    }
    s.saveProfile({
      name: name.trim().replace(/\s+/g, " "),
      age: ageNum,
      school: school.trim(),
      department: department.trim(),
      grade,
      goal,
      color,
    });
    s.notify(initial ? "Profil güncellendi" : `Hoş geldin, ${firstName(name)}!`);
  };

  return (
    <div className="relative flex h-full flex-col overflow-hidden bg-bg">
      {/* Brand area */}
      <div className="relative flex min-h-[176px] flex-1 flex-col items-center justify-center overflow-hidden px-6 pb-8 pt-safe dot-grid">
        <div
          className="pointer-events-none absolute inset-0 [@media(max-height:720px)]:hidden"
          aria-hidden
        >
          <NotebookCover
            variant="linen"
            compact
            className="absolute left-[7%] top-[30%] w-[60px] -rotate-12 opacity-90"
          />
          <NotebookCover
            variant="kraft"
            compact
            className="absolute right-[8%] top-[24%] w-[52px] rotate-[14deg] opacity-90"
          />
          <span className="absolute bottom-[18%] right-[16%] grid size-9 rotate-12 place-items-center rounded-full border-2 border-[#FBF8F1] bg-coral text-[#FBF8F1]">
            <Star size={16} fill="currentColor" strokeWidth={0} />
          </span>
          <span className="absolute bottom-[22%] left-[14%] h-3 w-14 -rotate-6 rounded-sm bg-amber/45" />
        </div>
        <div className="absolute right-4 z-10" style={{ top: "calc(var(--safe-top) + 4px)" }}>
          <ThemeToggle />
        </div>
        {initial && (
          <button
            type="button"
            onClick={() => s.setEditingProfile(false)}
            className="absolute left-4 z-10 h-10 rounded-full border border-line bg-surface px-4 text-[13px] font-semibold shadow-soft"
            style={{ top: "calc(var(--safe-top) + 4px)" }}
          >
            Vazgeç
          </button>
        )}
        <div className="relative">
          <Logo />
        </div>
      </div>

      {/* Session form */}
      <form
        onSubmit={submit}
        noValidate
        className="no-scrollbar relative z-10 max-h-[calc(100%-176px)] shrink-0 overflow-y-auto rounded-t-[32px] border-t border-line bg-surface px-5 pt-6 shadow-[0_-16px_40px_-16px_var(--sh3)]"
        style={{ paddingBottom: "calc(var(--safe-bottom) + 8px)" }}
      >
        <div className="mx-auto w-full max-w-[440px]">
          <h1 className="text-[22px] font-serif font-medium leading-7 tracking-[-0.01em]">
            {initial ? "Profilini düzenle" : "Oturumunu başlat"}
          </h1>
          <p className="mt-1 text-[14px] leading-5 text-muted">
            Planlayıcını sana göre ayarlamak için birkaç bilgi yeterli.
          </p>

          <div className="mt-5 flex items-end gap-3">
            <Avatar name={name || "?"} color={color} size={48} />
            <div className="min-w-0 flex-1">
              <Label htmlFor="name">Ad Soyad</Label>
              <input
                id="name"
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Elif Yılmaz"
                autoComplete="name"
                autoCapitalize="words"
                enterKeyHint="next"
                aria-invalid={touched && !nameOk}
                className={`${inputCls} ${touched && !nameOk ? "border-coral" : "border-line"}`}
              />
            </div>
          </div>

          <div className="mt-4 grid grid-cols-[96px_minmax(0,1fr)] gap-3">
            <div>
              <Label htmlFor="age">Yaş</Label>
              <input
                id="age"
                value={age}
                onChange={(e) => setAge(e.target.value.replace(/\D/g, "").slice(0, 2))}
                placeholder="20"
                inputMode="numeric"
                pattern="[0-9]*"
                enterKeyHint="next"
                aria-invalid={touched && !ageOk}
                className={`${inputCls} text-center font-mono ${touched && !ageOk ? "border-coral" : "border-line"}`}
              />
            </div>
            <div>
              <Label htmlFor="school">Okul / Üniversite</Label>
              <input
                id="school"
                value={school}
                onChange={(e) => setSchool(e.target.value)}
                placeholder="ODTÜ"
                autoComplete="organization"
                enterKeyHint="next"
                className={`${inputCls} border-line`}
              />
            </div>
          </div>

          <div className="mt-4">
            <Label htmlFor="department">Bölüm</Label>
            <input
              id="department"
              value={department}
              onChange={(e) => setDepartment(e.target.value)}
              placeholder="Kimya Mühendisliği"
              enterKeyHint="done"
              className={`${inputCls} border-line`}
            />
          </div>

          <div className="mt-5">
            <Label>Sınıf</Label>
            <div className="no-scrollbar -mx-5 flex gap-2 overflow-x-auto px-5">
              {GRADES.map((g) => (
                <Chip key={g} on={grade === g} onClick={() => setGrade(g)}>
                  {g}
                </Chip>
              ))}
            </div>
          </div>

          <div className="mt-5">
            <Label>Günlük odak hedefi</Label>
            <div className="grid grid-cols-4 gap-2">
              {GOALS.map((g) => (
                <button
                  key={g}
                  type="button"
                  aria-pressed={goal === g}
                  onClick={() => setGoal(g)}
                  className={`flex h-14 flex-col items-center justify-center rounded-[14px] border transition ${
                    goal === g
                      ? "border-accent bg-accent/10 text-accent-ink"
                      : "border-line text-muted hover:text-ink"
                  }`}
                >
                  <span className="font-mono text-[16px] font-semibold leading-5">{g}</span>
                  <span className="text-[10px] font-semibold">dakika</span>
                </button>
              ))}
            </div>
          </div>

          <div className="mt-5 flex items-center justify-between">
            <span className="text-[12px] font-semibold text-muted">Profil rengi</span>
            <div className="flex gap-1">
              {COLORS.map((c) => (
                <button
                  key={c}
                  type="button"
                  aria-label={`Profil rengi ${c}`}
                  aria-pressed={color === c}
                  onClick={() => setColor(c)}
                  className="grid size-9 place-items-center"
                >
                  <span
                    className="size-6 rounded-full transition-shadow"
                    style={{
                      background: c,
                      boxShadow: color === c ? `0 0 0 2px var(--surface), 0 0 0 4px ${c}` : "none",
                    }}
                  />
                </button>
              ))}
            </div>
          </div>

          {touched && (!nameOk || !ageOk) && (
            <p
              role="alert"
              className="mt-4 rounded-[12px] border border-coral/25 bg-coral/10 px-3 py-2 text-[13px] font-medium text-coral-ink"
            >
              {!nameOk ? "Lütfen adını yaz (en az 2 harf)." : "Yaş 10 ile 99 arasında olmalı."}
            </p>
          )}

          <button
            type="submit"
            className="mt-6 flex h-[52px] w-full items-center justify-center gap-2 rounded-full bg-accent text-[16px] font-bold text-on-accent transition hover:brightness-110 active:scale-[0.98]"
          >
            {initial ? "Kaydet" : "Başla"}
            <ArrowRight size={18} strokeWidth={2.5} />
          </button>
          <p className="mt-3 flex items-center justify-center gap-1.5 text-[12px] text-muted">
            <Lock size={12} />
            Bilgilerin yalnızca bu cihazda saklanır.
          </p>
        </div>
      </form>
    </div>
  );
}
