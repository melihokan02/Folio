import { BottomNav, Fab } from "./components/ui";
import { AppProvider, useApp, type Tab } from "./store";
import { TodayScreen } from "./screens/TodayScreen";
import { AgendaScreen } from "./screens/AgendaScreen";
import { NotebooksScreen } from "./screens/NotebooksScreen";
import { FocusScreen } from "./screens/FocusScreen";
import { StudioScreen } from "./screens/StudioScreen";
import { QuickAddSheet } from "./screens/QuickAddSheet";
import { LoginScreen } from "./screens/LoginScreen";
import { ProfileSheet } from "./screens/ProfileSheet";
import { ImportScreen } from "./screens/ImportScreen";

const TABS: Tab[] = ["today", "agenda", "notebooks", "focus", "import"];

function Shell() {
  const s = useApp();
  const editingNote = s.tab === "notebooks" && !!s.openNoteId;
  // Agenda renders its own FAB anchored to the drawer, whose height varies by device.
  const showFab = (s.tab === "today" || s.tab === "notebooks") && !editingNote;
  const signedOut = !s.profile || s.editingProfile;

  return (
    <div
      className="flex h-dvh w-full flex-col overflow-hidden bg-bg text-ink transition-colors duration-300"
      style={{ paddingLeft: "var(--safe-left)", paddingRight: "var(--safe-right)" }}
    >
      <div className="relative mx-auto min-h-0 w-full max-w-[560px] flex-1 overflow-hidden">
        {signedOut ? (
          <LoginScreen />
        ) : (
          <>
            {/* Screens stay mounted so timers, scroll positions and drafts survive tab switches. */}
            {TABS.map((t) => (
              <section
                key={t}
                aria-hidden={s.tab !== t}
                className={`absolute inset-0 transition-opacity duration-200 ${
                  s.tab === t ? "opacity-100" : "pointer-events-none invisible opacity-0"
                }`}
              >
                {t === "today" && <TodayScreen />}
                {t === "agenda" && <AgendaScreen />}
                {t === "notebooks" && <NotebooksScreen />}
                {t === "focus" && <FocusScreen />}
                {t === "import" && <ImportScreen />}
              </section>
            ))}

            {s.tab !== "agenda" && !editingNote && (
              <div className="pointer-events-none absolute inset-x-0 bottom-0 z-30 h-24 bg-gradient-to-t from-bg via-bg/70 to-transparent" />
            )}

            {showFab && (
              <Fab
                className="absolute bottom-[calc(var(--safe-bottom)+72px)] right-4 z-40"
                onClick={() => s.openQuickAdd({ mode: s.tab === "notebooks" ? "note" : "task" })}
              />
            )}

            <div className="absolute inset-x-0 bottom-0 z-40">
              <BottomNav
                docked
                active={s.tab}
                onChange={(t) => {
                  if (t === "notebooks" && s.tab === "notebooks") s.openNote(null);
                  s.setTab(t);
                }}
              />
            </div>

            {s.studio && <StudioScreen />}
            {s.quickAdd && <QuickAddSheet />}
            {s.profileOpen && <ProfileSheet />}
          </>
        )}

        {s.toast && (
          <div
            key={s.toast.id}
            role="status"
            className="pointer-events-none absolute left-1/2 top-(--safe-top) z-[80] max-w-[calc(100%-32px)] -translate-x-1/2 animate-toast truncate rounded-full bg-ink px-4 py-2.5 text-[13px] font-semibold text-bg shadow-float"
          >
            {s.toast.msg}
          </div>
        )}
      </div>
    </div>
  );
}

export default function App() {
  return (
    <AppProvider>
      <Shell />
    </AppProvider>
  );
}
