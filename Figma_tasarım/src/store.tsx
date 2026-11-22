import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useLayoutEffect,
  useState,
  type ReactNode,
} from "react";
import type { CoverVariant, Kind, Priority } from "./components/ui";
import type { Stroke } from "./components/DrawingCanvas";
import type { Sketch } from "./components/sketch";
import type { ImportedDoc } from "./lib/docTypes";

/* ---------- Types ---------- */

export type Theme = "light" | "dark";
export type Tab = "today" | "agenda" | "notebooks" | "focus" | "import";
export type Paper = "dotted" | "grid" | "lined" | "cornell" | "blank";
export type WidgetId = "progress" | "countdown" | "sketch" | "tasks" | "habits" | "weather";
export type StudioTab = "cover" | "paper" | "stickers" | "board";
export type QuickAddMode = "task" | "sketch" | "note" | "doc";
export type QuickAddPreset = { mode: QuickAddMode; start?: number; day?: number };

export type Task = {
  id: string;
  title: string;
  done: boolean;
  kind: Kind;
  priority?: Priority;
  mins: number;
  start?: number;
  day?: number;
  today: boolean;
};

export type NoteBlock = {
  id: string;
  type: "h2" | "p" | "bullet" | "callout" | "figure" | "formula" | "image" | "table" | "slide";
  text: string;
  tone?: string;
  label?: string;
  /** Imported-document payloads (İçe Aktar). */
  figure?: string;
  src?: string;
  rows?: string[][];
  items?: string[];
  caption?: string;
  index?: number;
};

export type ImportRecord = {
  id: string;
  name: string;
  ext: string;
  noteId: string;
  notebookId: string;
  blocks: number;
  at: string;
};

export type Note = {
  id: string;
  notebookId: string;
  title: string;
  date: string;
  paper: Paper;
  blocks: NoteBlock[];
  strokes: Stroke[];
  updated: number;
};

export type Notebook = {
  id: string;
  title: string;
  subtitle: string;
  cover: CoverVariant;
  paper: Paper;
};

export type Session = { id: string; from: string; to: string; title: string; mins: number };

export type Profile = {
  name: string;
  age: number;
  school: string;
  department: string;
  grade: string;
  goal: number;
  color: string;
};

/* ---------- Helpers ---------- */

export const TODAY = 14;
export const NOW = 14.2;
export const TODAY_LABEL = "Salı · 14 Ekim 2025";
export const TODAY_DAY = "Salı, 14 Ekim";
export const TODAY_SUB = "2025 · 42. hafta";

export type ContentFont = "sans" | "serif" | "hand" | "mono" | "soft";
export const CONTENT_FONTS: {
  id: ContentFont;
  label: string;
  family: string;
  scale: number;
  desc: string;
}[] = [
  {
    id: "sans",
    label: "Modern Sans",
    family: '"Plus Jakarta Sans", sans-serif',
    scale: 1,
    desc: "Düzenli, günlük notlar",
  },
  {
    id: "serif",
    label: "Editoryal",
    family: '"Newsreader", Georgia, serif',
    scale: 1.08,
    desc: "Kitap gibi akademik notlar",
  },
  {
    id: "hand",
    label: "El Yazısı",
    family: '"Caveat", cursive',
    scale: 1.15,
    desc: "Doğal planlayıcı hissi",
  },
  {
    id: "mono",
    label: "Teknik / Kod",
    family: '"JetBrains Mono", monospace',
    scale: 1,
    desc: "Formüller ve listeler",
  },
  {
    id: "soft",
    label: "Yumuşak",
    family: '"Nunito", sans-serif',
    scale: 1,
    desc: "Sıcak günlük yazıları",
  },
];

const PROFILE_KEY = "folio.profile";
const FONT_KEY = "folio.contentFont";
// Profiles saved before the palette change still reference the old saturated hues.
const LEGACY_COLORS: Record<string, string> = {
  "#3B5BDB": "#C45531",
  "#10B981": "#2E5A44",
  "#EC4899": "#3D5E70",
  "#F59E0B": "#B58228",
};
const THEME_KEY = "folio.theme";
const read = <T,>(key: string): T | null => {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : null;
  } catch {
    return null;
  }
};
const write = (key: string, value: unknown) => {
  try {
    if (value == null) localStorage.removeItem(key);
    else localStorage.setItem(key, JSON.stringify(value));
  } catch {
    /* storage unavailable (private mode) */
  }
};
export const firstName = (name: string) => name.trim().split(/\s+/)[0] || "";
export const WIDGET_ORDER: WidgetId[] = [
  "progress",
  "countdown",
  "sketch",
  "tasks",
  "habits",
  "weather",
];
export const HALF_WIDGETS: WidgetId[] = ["progress", "countdown", "habits", "weather"];

export const PAPER_LABELS: Record<Paper, string> = {
  dotted: "Noktalı",
  grid: "Kareli",
  lined: "Çizgili",
  cornell: "Cornell",
  blank: "Boş",
};
export const PAPER_CLASS: Record<Paper, string> = {
  dotted: "dot-grid",
  grid: "grid-paper",
  lined: "lined-paper",
  cornell: "cornell-paper",
  blank: "",
};

export const uid = () => Math.random().toString(36).slice(2, 10);
const pad = (n: number) => String(n).padStart(2, "0");
export const fmtHour = (h: number) => {
  const m = Math.round(h * 60);
  return `${pad(Math.floor(m / 60))}:${pad(m % 60)}`;
};
export const nowClock = () => {
  const d = new Date();
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

const b = (type: NoteBlock["type"], text = "", extra: Partial<NoteBlock> = {}): NoteBlock => ({
  id: uid(),
  type,
  text,
  ...extra,
});

/* ---------- Seed data ---------- */

const INITIAL_TASKS: Task[] = [
  {
    id: "t1",
    title: "Termodinamik problem seti 4",
    done: false,
    kind: "study",
    priority: "high",
    mins: 120,
    start: 13.5,
    day: 14,
    today: true,
  },
  {
    id: "t2",
    title: "Lineer Cebir özetini çıkar",
    done: true,
    kind: "study",
    mins: 30,
    start: 9.25,
    day: 14,
    today: true,
  },
  {
    id: "t3",
    title: "Organik Kimya lab raporu",
    done: false,
    kind: "deadline",
    priority: "high",
    mins: 30,
    start: 17.5,
    day: 14,
    today: true,
  },
  {
    id: "t4",
    title: "Vize için flash kart hazırla",
    done: false,
    kind: "study",
    priority: "medium",
    mins: 30,
    today: true,
  },
  {
    id: "t5",
    title: "Annemi ara",
    done: true,
    kind: "personal",
    priority: "low",
    mins: 15,
    today: true,
  },
  { id: "t6", title: "Fizik ödevi 3.2", done: false, kind: "study", mins: 60, today: false },
  {
    id: "t7",
    title: "Proje toplantısı hazırlığı",
    done: false,
    kind: "lecture",
    mins: 45,
    today: false,
  },
  { id: "t8", title: "Spor salonu", done: false, kind: "personal", mins: 60, today: false },
  {
    id: "t9",
    title: "Kütüphane kitap iadesi",
    done: false,
    kind: "personal",
    mins: 15,
    today: false,
  },
];

const INITIAL_NOTEBOOKS: Notebook[] = [
  {
    id: "nb-thermo",
    title: "Termodinamik",
    subtitle: "Hafta 1–14",
    cover: "linen",
    paper: "dotted",
  },
  { id: "nb-linalg", title: "Lineer Cebir", subtitle: "MAT 201", cover: "coral", paper: "lined" },
  { id: "nb-org", title: "Org. Kimya", subtitle: "Lab notları", cover: "sage", paper: "grid" },
  { id: "nb-journal", title: "Günlük", subtitle: "2025", cover: "kraft", paper: "blank" },
];

const INITIAL_NOTES: Note[] = [
  {
    id: "n1",
    notebookId: "nb-thermo",
    title: "Entropi ve Termodinamiğin İkinci Yasası",
    date: "14.10.2025 · 10:04",
    paper: "dotted",
    strokes: [],
    updated: 5,
    blocks: [
      b("h2", "Temel Kavramlar"),
      b(
        "bullet",
        "Entropi (S), bir sistemdeki düzensizliğin ve kullanılamayan enerjinin ölçüsüdür.",
      ),
      b("bullet", "İzole bir sistemde ΔS ≥ 0 — süreçler kendiliğinden bu yönde ilerler."),
      b("bullet", "Tersinir süreç için: dS = δQ / T"),
      b("callout", "Carnot verimi vizede kesin çıkacak: η = 1 − Tc / Th", {
        tone: "var(--ochre)",
        label: "Hoca vurguladı",
      }),
      b("figure"),
      b("h2", "Carnot Çevrimi"),
      b("bullet", "İzotermal genleşme — sıcak kaynaktan Qh alınır."),
      b("bullet", "Adyabatik genleşme — sıcaklık Th → Tc düşer."),
      b("bullet", "İzotermal sıkıştırma — soğuk kaynağa Qc verilir."),
      b("bullet", "Adyabatik sıkıştırma — başlangıç durumuna dönülür."),
      b("callout", "Gerçek motorlar neden Carnot verimine ulaşamaz? → Perşembe ofis saati", {
        tone: "var(--sage)",
        label: "Sorulacak",
      }),
    ],
  },
  {
    id: "n2",
    notebookId: "nb-linalg",
    title: "Özdeğerler ve Özvektörler",
    date: "13.10.2025 · 10:00",
    paper: "lined",
    strokes: [],
    updated: 4,
    blocks: [
      b("h2", "Tanım"),
      b(
        "p",
        "Av = λv eşitliğini sağlayan sıfırdan farklı v vektörlerine özvektör, λ değerlerine özdeğer denir.",
      ),
      b("bullet", "Karakteristik denklem: det(A − λI) = 0"),
      b("bullet", "Köşegenleştirme: A = P D P⁻¹"),
      b("callout", "Simetrik matrislerin özdeğerleri her zaman reeldir.", {
        tone: "var(--ochre)",
        label: "Hoca vurguladı",
      }),
    ],
  },
  {
    id: "n3",
    notebookId: "nb-org",
    title: "Lab 2 · Damıtma Hazırlığı",
    date: "12.10.2025 · 21:40",
    paper: "grid",
    strokes: [],
    updated: 3,
    blocks: [
      b("h2", "Malzemeler"),
      b("bullet", "Yuvarlak dipli balon (250 mL)"),
      b("bullet", "Liebig soğutucu ve kaynama taşları"),
      b("bullet", "Termometre adaptörü"),
      b("callout", "Isıtmaya başlamadan önce soğutucu suyunu aç!", {
        tone: "var(--accent)",
        label: "Güvenlik",
      }),
    ],
  },
  {
    id: "n4",
    notebookId: "nb-thermo",
    title: "Birinci Yasa ve İç Enerji",
    date: "07.10.2025 · 10:02",
    paper: "dotted",
    strokes: [],
    updated: 2,
    blocks: [
      b("h2", "Enerjinin Korunumu"),
      b(
        "p",
        "Kapalı bir sistemde iç enerji değişimi, verilen ısı ile yapılan iş arasındaki farka eşittir.",
      ),
      b("bullet", "ΔU = Q − W"),
      b("bullet", "İç enerji bir hal fonksiyonudur."),
    ],
  },
  {
    id: "n5",
    notebookId: "nb-journal",
    title: "13 Ekim — Uzun bir gün",
    date: "13.10.2025 · 23:05",
    paper: "blank",
    strokes: [],
    updated: 1,
    blocks: [
      b("p", "Kütüphanede 4 pomodoro tamamladım. Yarın sabah koşusunu kaçırmamaya çalışacağım."),
    ],
  },
];

const INITIAL_SKETCHES: Sketch[] = [
  { id: "s1", title: "P–V diyagramı", time: "08:12", w: 345, h: 152, paths: [], seed: true },
];

const INITIAL_SESSIONS: Session[] = [
  { id: "ss1", from: "09:00", to: "09:25", title: "Lineer Cebir · özet çıkarma", mins: 25 },
  { id: "ss2", from: "09:30", to: "09:55", title: "Lineer Cebir · alıştırmalar", mins: 25 },
  { id: "ss3", from: "13:30", to: "13:55", title: "Termodinamik · soru 1–4", mins: 25 },
];

const DEFAULT_WIDGETS: Record<WidgetId, boolean> = {
  progress: true,
  countdown: true,
  sketch: true,
  tasks: true,
  habits: false,
  weather: false,
};

/* ---------- Store ---------- */

function useStoreValue() {
  const [theme, setTheme] = useState<Theme>(() => read<Theme>(THEME_KEY) ?? "light");
  const [profile, setProfile] = useState<Profile | null>(() => {
    const p = read<Profile>(PROFILE_KEY);
    return p ? { ...p, color: LEGACY_COLORS[p.color] ?? p.color } : null;
  });
  const [contentFont, setContentFont] = useState<ContentFont>(
    () => read<ContentFont>(FONT_KEY) ?? "serif",
  );
  const [editingProfile, setEditingProfile] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [tab, setTab] = useState<Tab>("today");
  const [tasks, setTasks] = useState(INITIAL_TASKS);
  const [notebooks, setNotebooks] = useState(INITIAL_NOTEBOOKS);
  const [notes, setNotes] = useState(INITIAL_NOTES);
  const [sketches, setSketches] = useState(INITIAL_SKETCHES);
  const [pinnedSketchId, setPinnedSketchId] = useState("s1");
  const [sessions, setSessions] = useState(INITIAL_SESSIONS);
  const [widgets, setWidgets] = useState(DEFAULT_WIDGETS);
  const [stickerPacks, setStickerPacks] = useState<Record<string, boolean>>({ exam: true });
  const [focusTaskId, setFocusTaskId] = useState<string | null>("t1");
  const [studio, setStudio] = useState<StudioTab | null>(null);
  const [quickAdd, setQuickAdd] = useState<QuickAddPreset | null>(null);
  const [openNoteId, setOpenNoteId] = useState<string | null>(null);
  const [activeNotebookId, setActiveNotebookId] = useState("nb-thermo");
  const [toast, setToast] = useState<{ id: number; msg: string } | null>(null);
  const [imports, setImports] = useState<ImportRecord[]>([]);
  const [incoming, setIncoming] = useState<{ file?: File; doc?: ImportedDoc } | null>(null);

  // Layout effect so canvas/SVG children read the new CSS variables in their own effects.
  useLayoutEffect(() => {
    document.documentElement.dataset.theme = theme;
    write(THEME_KEY, theme);
    // Tints the Android browser bar / iOS standalone status area to match the paper.
    let meta = document.querySelector<HTMLMetaElement>('meta[name="theme-color"]');
    if (!meta) {
      meta = document.createElement("meta");
      meta.name = "theme-color";
      document.head.appendChild(meta);
    }
    meta.content = theme === "light" ? "#F4F1EA" : "#111110";
  }, [theme]);

  useLayoutEffect(() => {
    document.documentElement.dataset.contentFont = contentFont;
    write(FONT_KEY, contentFont);
  }, [contentFont]);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 2400);
    return () => clearTimeout(t);
  }, [toast]);

  const notify = useCallback((msg: string) => setToast({ id: Date.now(), msg }), []);

  return {
    theme,
    setTheme,
    toggleTheme: () => setTheme((t) => (t === "light" ? "dark" : "light")),

    contentFont,
    setContentFont,

    profile,
    saveProfile: (p: Profile) => {
      setProfile(p);
      write(PROFILE_KEY, p);
      setEditingProfile(false);
    },
    signOut: () => {
      setProfile(null);
      write(PROFILE_KEY, null);
      setProfileOpen(false);
      setEditingProfile(false);
      setTab("today");
    },
    editingProfile,
    setEditingProfile,
    profileOpen,
    setProfileOpen,

    tab,
    setTab,

    tasks,
    addTask: (t: Omit<Task, "id">) => {
      const id = uid();
      setTasks((ts) => [{ ...t, id }, ...ts]);
      return id;
    },
    updateTask: (id: string, patch: Partial<Task>) =>
      setTasks((ts) => ts.map((t) => (t.id === id ? { ...t, ...patch } : t))),
    toggleTask: (id: string) =>
      setTasks((ts) => ts.map((t) => (t.id === id ? { ...t, done: !t.done } : t))),
    deleteTask: (id: string) => setTasks((ts) => ts.filter((t) => t.id !== id)),

    notebooks,
    updateNotebook: (id: string, patch: Partial<Notebook>) =>
      setNotebooks((ns) => ns.map((n) => (n.id === id ? { ...n, ...patch } : n))),
    addNotebook: (title = "Yeni Defter") => {
      const covers: CoverVariant[] = ["charcoal", "linen", "kraft", "sage", "coral"];
      const id = uid();
      setNotebooks((ns) => [
        ...ns,
        {
          id,
          title: title.slice(0, 16),
          subtitle: "2025",
          cover: covers[ns.length % covers.length],
          paper: "dotted",
        },
      ]);
      setActiveNotebookId(id);
      return id;
    },
    activeNotebookId,
    setActiveNotebookId,

    notes,
    addNote: (n: Omit<Note, "id" | "updated" | "strokes">) => {
      const id = uid();
      setNotes((ns) => [{ ...n, id, strokes: [], updated: Date.now() }, ...ns]);
      return id;
    },
    updateNote: (id: string, fn: (n: Note) => Note) =>
      setNotes((ns) => ns.map((n) => (n.id === id ? { ...fn(n), updated: Date.now() } : n))),
    deleteNote: (id: string) => setNotes((ns) => ns.filter((n) => n.id !== id)),
    openNoteId,
    openNote: (id: string | null) => {
      setOpenNoteId(id);
      if (id) setTab("notebooks");
    },

    sketches,
    pinnedSketchId,
    pinSketch: setPinnedSketchId,
    addSketch: (s: Omit<Sketch, "id">) => {
      const id = uid();
      setSketches((ss) => [{ ...s, id }, ...ss]);
      setPinnedSketchId(id);
      return id;
    },
    updateSketch: (id: string, fn: (s: Sketch) => Sketch) =>
      setSketches((ss) => ss.map((s) => (s.id === id ? fn(s) : s))),

    sessions,
    addSession: (s: Omit<Session, "id">) => setSessions((ss) => [...ss, { ...s, id: uid() }]),

    widgets,
    setWidget: (id: WidgetId, on: boolean) => setWidgets((w) => ({ ...w, [id]: on })),
    resetWidgets: () => setWidgets(DEFAULT_WIDGETS),

    stickerPacks,
    toggleStickerPack: (id: string) => setStickerPacks((p) => ({ ...p, [id]: !p[id] })),

    focusTaskId,
    setFocusTaskId,
    startFocus: (taskId: string | null) => {
      setFocusTaskId(taskId);
      setTab("focus");
    },

    studio,
    openStudio: (t: StudioTab = "cover") => setStudio(t),
    closeStudio: () => setStudio(null),

    quickAdd,
    openQuickAdd: (p: QuickAddPreset) => setQuickAdd(p),
    closeQuickAdd: () => setQuickAdd(null),

    toast,
    notify,

    imports,
    addImport: (r: Omit<ImportRecord, "id">) =>
      setImports((xs) => [{ ...r, id: uid() }, ...xs].slice(0, 8)),
    incoming,
    setIncoming,
  };
}

export type Store = ReturnType<typeof useStoreValue>;

const Ctx = createContext<Store | null>(null);

export function AppProvider({ children }: { children: ReactNode }) {
  const value = useStoreValue();
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useApp() {
  const v = useContext(Ctx);
  if (!v) throw new Error("useApp must be used inside <AppProvider>");
  return v;
}
