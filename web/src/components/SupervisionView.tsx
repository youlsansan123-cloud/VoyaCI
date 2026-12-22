"use client";

import { useEffect, useState } from "react";
import {
  Database,
  Loader2,
  Power,
  PowerOff,
  RefreshCw,
  Server,
  Terminal,
  Wifi,
  WifiOff,
} from "lucide-react";
import { api } from "@/lib/api";
import type { NoeudSupervision, SessionData } from "@/lib/types";

interface Props {
  session: SessionData;
  onNotify: (type: "success" | "error" | "info", text: string) => void;
}

export function SupervisionView({ session, onNotify }: Props) {
  const [noeuds, setNoeuds] = useState<NoeudSupervision[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [filtreLogs, setFiltreLogs] = useState<string>("TOUS");

  const charger = async () => {
    const res = await api.supervision(session.token);
    if (res.succes) setNoeuds(res.donnees);
    setLoading(false);
  };

  useEffect(() => {
    charger();
    const timer = setInterval(charger, 3500);
    return () => clearInterval(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [session.token]);

  const toggleNoeud = async (n: NoeudSupervision) => {
    if (n.id === session.agence.id && n.enLigne) {
      onNotify(
        "error",
        `Vous êtes actuellement connecté à ${n.id}. Simulez plutôt une panne sur une agence partenaire (ex. YAM ou COC).`
      );
      return;
    }
    setBusyId(n.id);
    const res = n.enLigne
      ? await api.arreterAgence(session.token, n.id)
      : await api.demarrerAgence(session.token, n.id);
    setBusyId(null);
    if (res.succes) {
      onNotify("info", res.message);
      charger();
    } else {
      onNotify("error", res.message);
    }
  };

  const journaux = noeuds
    .filter((n) => filtreLogs === "TOUS" || n.id === filtreLogs)
    .flatMap((n) => n.journaux || [])
    .slice(-60);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-bold text-slate-900 dark:text-white">
            Supervision intégrée des 3 serveurs d&apos;agences
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Remplace les 3 fenêtres Swing : surveillez les nœuds et simulez une panne en 1 clic pour tester le mode dégradé.
          </p>
        </div>
        <button
          type="button"
          onClick={charger}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-200"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
          Actualiser
        </button>
      </div>

      {/* Cartes des 3 nœuds */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {noeuds.map((n) => (
          <div
            key={n.id}
            className={`rounded-2xl border p-5 shadow-sm transition ${
              n.enLigne
                ? "border-slate-200/80 bg-white dark:border-slate-800 dark:bg-slate-900"
                : "border-rose-300 bg-rose-50/40 dark:border-rose-900/60 dark:bg-rose-950/20"
            }`}
          >
            <div className="flex items-start justify-between gap-2">
              <div className="flex items-center gap-2.5">
                <span
                  className={`rounded-xl p-2 ${
                    n.enLigne
                      ? "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400"
                      : "bg-rose-500/10 text-rose-600 dark:text-rose-400"
                  }`}
                >
                  <Server className="h-4 w-4" />
                </span>
                <div>
                  <div className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-1.5">
                    {n.nom}
                    {n.coordinatrice && (
                      <span className="rounded bg-blue-100 px-1.5 py-0.5 text-[9px] font-bold text-blue-700 dark:bg-blue-950 dark:text-blue-300">
                        COORD
                      </span>
                    )}
                  </div>
                  <div className="text-xs font-mono text-slate-400">
                    {n.id} · port {n.port}
                  </div>
                </div>
              </div>

              {n.enLigne ? (
                <span className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700 dark:bg-emerald-950/70 dark:text-emerald-300">
                  <Wifi className="h-3 w-3" /> En ligne
                </span>
              ) : (
                <span className="inline-flex items-center gap-1 rounded-full bg-rose-100 px-2.5 py-0.5 text-[11px] font-semibold text-rose-700 dark:bg-rose-950/70 dark:text-rose-300">
                  <WifiOff className="h-3 w-3" /> Hors ligne
                </span>
              )}
            </div>

            <div className="mt-4 grid grid-cols-2 gap-2 text-xs">
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950 p-2.5">
                <div className="text-slate-400">Requêtes</div>
                <div className="font-mono font-bold text-slate-900 dark:text-white">
                  {n.requetesTraitees}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950 p-2.5">
                <div className="text-slate-400">Réservations</div>
                <div className="font-mono font-bold text-slate-900 dark:text-white">
                  {n.nbReservationsLocales >= 0 ? n.nbReservationsLocales : "—"}
                </div>
              </div>
            </div>

            <div className="mt-3 flex items-center gap-1.5 text-[11px] text-slate-400 truncate">
              <Database className="h-3.5 w-3.5 shrink-0" />
              <span className="truncate">{n.persistance || "SQLite JDBC"}</span>
            </div>

            <button
              type="button"
              disabled={busyId === n.id}
              onClick={() => toggleNoeud(n)}
              className={`mt-4 w-full inline-flex items-center justify-center gap-2 rounded-xl px-3.5 py-2 text-xs font-semibold transition ${
                n.enLigne
                  ? "border border-rose-200 bg-rose-50 text-rose-700 hover:bg-rose-600 hover:text-white dark:border-rose-900 dark:bg-rose-950/40 dark:text-rose-300"
                  : "bg-emerald-600 text-white hover:bg-emerald-700"
              }`}
            >
              {busyId === n.id ? (
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
              ) : n.enLigne ? (
                <PowerOff className="h-3.5 w-3.5" />
              ) : (
                <Power className="h-3.5 w-3.5" />
              )}
              {n.enLigne ? "Simuler une panne (Arrêter)" : "Redémarrer le serveur"}
            </button>
          </div>
        ))}
      </div>

      {/* Console de journaux unifiée */}
      <div className="rounded-2xl border border-slate-800 bg-slate-950 text-slate-200 shadow-sm overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-800 px-4 py-3">
          <div className="flex items-center gap-2 text-xs font-semibold text-slate-300">
            <Terminal className="h-4 w-4 text-blue-400" />
            Journaux serveur temps réel
          </div>
          <div className="flex items-center gap-1.5">
            {["TOUS", "PLT", "COC", "YAM"].map((id) => (
              <button
                key={id}
                type="button"
                onClick={() => setFiltreLogs(id)}
                className={`rounded-lg px-2.5 py-1 text-[11px] font-semibold transition ${
                  filtreLogs === id
                    ? "bg-blue-600 text-white"
                    : "bg-slate-900 text-slate-400 hover:text-white"
                }`}
              >
                {id}
              </button>
            ))}
          </div>
        </div>
        <div className="max-h-72 overflow-y-auto p-4 font-mono text-[11px] leading-relaxed space-y-1">
          {journaux.length === 0 ? (
            <div className="text-slate-500">En attente d&apos;événements…</div>
          ) : (
            journaux.map((l, idx) => (
              <div
                key={idx}
                className={
                  l.includes("ERREUR")
                    ? "text-rose-400"
                    : l.includes("ALERTE")
                    ? "text-amber-300"
                    : "text-slate-300"
                }
              >
                {l}
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
