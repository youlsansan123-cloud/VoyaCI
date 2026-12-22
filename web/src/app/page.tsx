"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { SessionData } from "@/lib/types";
import { AppShell, type NavTab, type ToastMessage } from "@/components/AppShell";
import { LoginView } from "@/components/LoginView";
import { DashboardView } from "@/components/DashboardView";
import { FlightsView } from "@/components/FlightsView";
import { CabinView } from "@/components/CabinView";
import { ReservationsView } from "@/components/ReservationsView";
import { FlightPlansView } from "@/components/FlightPlansView";
import { PlanningView } from "@/components/PlanningView";
import { SupervisionView } from "@/components/SupervisionView";

export default function HomePage() {
  const [session, setSession] = useState<SessionData | null>(null);
  const [activeTab, setActiveTab] = useState<NavTab>("dashboard");
  const [selectedFlight, setSelectedFlight] = useState<string>("VC501");
  const [highlightSeat, setHighlightSeat] = useState<string | null>(null);
  const [dark, setDark] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  useEffect(() => {
    const savedTheme = localStorage.getItem("voyaci-theme");
    if (savedTheme === "dark") {
      setDark(true);
      document.documentElement.classList.add("dark");
    }
    const savedSession = sessionStorage.getItem("voyaci-session");
    if (savedSession) {
      try {
        const s = JSON.parse(savedSession) as SessionData;
        setSession(s);
        setActiveTab(defaultTabForRole(s.utilisateur.role));
      } catch {
        sessionStorage.removeItem("voyaci-session");
      }
    }
  }, []);

  const toggleDark = () => {
    setDark((prev) => {
      const next = !prev;
      document.documentElement.classList.toggle("dark", next);
      localStorage.setItem("voyaci-theme", next ? "dark" : "light");
      return next;
    });
  };

  const notify = useCallback(
    (type: ToastMessage["type"], text: string) => {
      const id = Date.now() + Math.random();
      setToasts((prev) => [...prev, { id, type, text }]);
      setTimeout(() => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
      }, 4500);
    },
    []
  );

  const handleLogin = (data: SessionData) => {
    setSession(data);
    sessionStorage.setItem("voyaci-session", JSON.stringify(data));
    setActiveTab(defaultTabForRole(data.utilisateur.role));
    notify("success", `Bienvenue ${data.utilisateur.nomComplet}`);
  };

  const handleLogout = async () => {
    if (session) {
      await api.deconnexion(session.token);
    }
    sessionStorage.removeItem("voyaci-session");
    setSession(null);
    notify("info", "Vous avez été déconnecté.");
  };

  const openCabin = (codeVol: string, seat?: string) => {
    setSelectedFlight(codeVol);
    setHighlightSeat(seat ?? null);
    setActiveTab("cabine");
  };

  if (!session) {
    return <LoginView onSuccess={handleLogin} />;
  }

  return (
    <AppShell
      session={session}
      activeTab={activeTab}
      onSelectTab={(t) => {
        setHighlightSeat(null);
        setActiveTab(t);
      }}
      onLogout={handleLogout}
      dark={dark}
      onToggleDark={toggleDark}
      toasts={toasts}
      onDismissToast={(id) =>
        setToasts((prev) => prev.filter((t) => t.id !== id))
      }
    >
      {activeTab === "dashboard" && (
        <DashboardView
          session={session}
          onOpenCabin={(code) => openCabin(code)}
          onNotify={notify}
        />
      )}
      {activeTab === "vols" && (
        <FlightsView
          session={session}
          onOpenCabin={openCabin}
          onNotify={notify}
        />
      )}
      {activeTab === "cabine" && (
        <CabinView
          session={session}
          initialFlight={selectedFlight}
          highlightSeat={highlightSeat}
          onSelectFlight={setSelectedFlight}
          onNotify={notify}
        />
      )}
      {activeTab === "reservations" && (
        <ReservationsView session={session} onNotify={notify} />
      )}
      {activeTab === "plans" && (
        <FlightPlansView session={session} onNotify={notify} />
      )}
      {activeTab === "planification" && (
        <PlanningView session={session} onNotify={notify} />
      )}
      {activeTab === "supervision" && (
        <SupervisionView session={session} onNotify={notify} />
      )}
    </AppShell>
  );
}

function defaultTabForRole(role: SessionData["utilisateur"]["role"]): NavTab {
  if (role === "AGENT") return "dashboard";
  if (role === "PILOTE") return "plans";
  return "vols";
}
