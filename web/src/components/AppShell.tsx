"use client";

import { useState } from "react";
import {
  Activity,
  Armchair,
  CalendarClock,
  ClipboardList,
  Compass,
  LayoutDashboard,
  LogOut,
  Menu,
  Moon,
  Plane,
  Server,
  Sun,
  X,
} from "lucide-react";
import type { SessionData } from "@/lib/types";

export type NavTab =
  | "dashboard"
  | "vols"
  | "cabine"
  | "reservations"
  | "plans"
  | "planification"
  | "supervision";

export interface ToastMessage {
  id: number;
  type: "success" | "error" | "info";
  text: string;
}

interface Props {
  session: SessionData;
  activeTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
  onLogout: () => void;
  dark: boolean;
  onToggleDark: () => void;
  toasts: ToastMessage[];
  onDismissToast: (id: number) => void;
  children: React.ReactNode;
}

interface NavItem {
  id: NavTab;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
  roles: Array<"AGENT" | "CLIENT" | "PILOTE">;
  badge?: string;
}

export function AppShell({
  session,
  activeTab,
  onSelectTab,
  onLogout,
  dark,
  onToggleDark,
  toasts,
  onDismissToast,
  children,
}: Props) {
  const [mobileOpen, setMobileOpen] = useState(false);
  const { utilisateur, agence } = session;

  const allNavItems: NavItem[] = [
    {
      id: "dashboard",
      label: "Tableau de bord",
      icon: LayoutDashboard,
      roles: ["AGENT"],
    },
    {
      id: "vols",
      label: "Vols & Recherche",
      icon: Plane,
      roles: ["AGENT", "CLIENT", "PILOTE"],
    },
    {
      id: "cabine",
      label: "Plan de cabine",
      icon: Armchair,
      roles: ["AGENT", "CLIENT"],
    },
    {
      id: "reservations",
      label:
        utilisateur.role === "CLIENT" ? "Mes réservations" : "Réservations",
      icon: ClipboardList,
      roles: ["AGENT", "CLIENT"],
    },
    {
      id: "plans",
      label:
        utilisateur.role === "PILOTE" ? "Mes plans de vol" : "Plans de vol",
      icon: Compass,
      roles: ["AGENT", "PILOTE"],
    },
    {
      id: "planification",
      label: "Planification pilotes",
      icon: CalendarClock,
      roles: ["AGENT"],
    },
    {
      id: "supervision",
      label: "Réseau & Serveurs",
      icon: Server,
      roles: ["AGENT"],
      badge: "3 nœuds",
    },
  ];
  const navItems = allNavItems.filter((item) =>
    item.roles.includes(utilisateur.role)
  );

  const currentLabel =
    navItems.find((i) => i.id === activeTab)?.label ?? "VoyaCI";

  const sidebarContent = (
    <div className="flex h-full flex-col bg-slate-900 text-slate-100">
      <div className="flex items-center justify-between px-5 py-5 border-b border-slate-800">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-blue-500 to-indigo-600 shadow-md shadow-blue-500/20">
            <Plane className="h-5 w-5 text-white -rotate-45" />
          </div>
          <div>
            <div className="text-base font-bold tracking-tight">VoyaCI</div>
            <div className="text-[11px] text-slate-400">
              {agence.nom} ({agence.id})
            </div>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setMobileOpen(false)}
          className="lg:hidden rounded-lg p-1.5 text-slate-400 hover:bg-slate-800 hover:text-white"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 space-y-1 px-3 py-4 overflow-y-auto">
        {navItems.map((item) => {
          const Icon = item.icon;
          const active = activeTab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => {
                onSelectTab(item.id);
                setMobileOpen(false);
              }}
              className={`w-full flex items-center justify-between rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                active
                  ? "bg-blue-600 text-white shadow-sm shadow-blue-600/30"
                  : "text-slate-300 hover:bg-slate-800 hover:text-white"
              }`}
            >
              <span className="flex items-center gap-3">
                <Icon className="h-4 w-4 shrink-0" />
                {item.label}
              </span>
              {item.badge && (
                <span
                  className={`rounded-md px-1.5 py-0.5 text-[10px] font-semibold ${
                    active
                      ? "bg-white/20 text-white"
                      : "bg-slate-800 text-slate-400"
                  }`}
                >
                  {item.badge}
                </span>
              )}
            </button>
          );
        })}
      </nav>

      {/* Carte utilisateur + déconnexion */}
      <div className="border-t border-slate-800 p-4 space-y-3">
        <div className="flex items-center gap-3 rounded-xl bg-slate-800/70 px-3 py-2.5">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-blue-500 to-orange-500 text-xs font-bold text-white">
            {utilisateur.nomComplet
              .split(" ")
              .map((w) => w[0])
              .slice(0, 2)
              .join("")
              .toUpperCase()}
          </div>
          <div className="min-w-0">
            <div className="truncate text-xs font-semibold text-white">
              {utilisateur.nomComplet}
            </div>
            <div className="truncate text-[11px] text-slate-400">
              {utilisateur.roleLibelle}
            </div>
          </div>
        </div>

        <button
          type="button"
          onClick={onLogout}
          className="w-full inline-flex items-center justify-center gap-2 rounded-xl border border-slate-700 bg-slate-800/50 px-3 py-2 text-xs font-medium text-slate-200 hover:bg-rose-600 hover:border-rose-600 hover:text-white transition"
        >
          <LogOut className="h-3.5 w-3.5" />
          Se déconnecter
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex bg-slate-50 dark:bg-slate-950">
      {/* Sidebar Desktop */}
      <aside className="hidden lg:block lg:w-64 lg:shrink-0 lg:sticky lg:top-0 lg:h-screen">
        {sidebarContent}
      </aside>

      {/* Drawer Mobile */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div
            className="fixed inset-0 bg-slate-950/60 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <div className="relative z-10 w-72 max-w-[85vw] h-full shadow-2xl">
            {sidebarContent}
          </div>
        </div>
      )}

      {/* Contenu principal */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 flex items-center justify-between gap-4 border-b border-slate-200/80 bg-white/85 px-4 sm:px-6 lg:px-8 py-3.5 backdrop-blur dark:border-slate-800/80 dark:bg-slate-900/85">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="lg:hidden rounded-xl border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
              aria-label="Ouvrir le menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="min-w-0">
              <h1 className="truncate text-lg sm:text-xl font-bold text-slate-900 dark:text-white">
                {currentLabel}
              </h1>
              <div className="flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
                <Activity className="h-3.5 w-3.5 text-emerald-500" />
                <span>
                  Connecté à <strong>{agence.nom}</strong> (port {agence.port})
                </span>
              </div>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            <span className="hidden sm:inline-flex items-center gap-1.5 rounded-full bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-700 ring-1 ring-blue-200 dark:bg-blue-950/60 dark:text-blue-300 dark:ring-blue-900">
              {utilisateur.role}
            </span>
            <button
              type="button"
              onClick={onToggleDark}
              className="rounded-xl border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800 transition"
              title={dark ? "Passer en mode clair" : "Passer en mode sombre"}
            >
              {dark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          {children}
        </main>
      </div>

      {/* Toasts */}
      <div className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 max-w-sm w-[calc(100vw-2rem)]">
        {toasts.map((t) => (
          <div
            key={t.id}
            className={`flex items-start justify-between gap-3 rounded-xl px-4 py-3 text-sm shadow-lg ring-1 backdrop-blur ${
              t.type === "success"
                ? "bg-emerald-600 text-white ring-emerald-500"
                : t.type === "error"
                ? "bg-rose-600 text-white ring-rose-500"
                : "bg-slate-900 text-white ring-slate-700"
            }`}
          >
            <span>{t.text}</span>
            <button
              type="button"
              onClick={() => onDismissToast(t.id)}
              className="opacity-75 hover:opacity-100"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
