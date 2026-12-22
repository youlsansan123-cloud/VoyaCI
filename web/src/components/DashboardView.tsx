"use client";

import { useEffect, useState } from "react";
import {
  Activity,
  ArrowUpRight,
  Banknote,
  CheckCircle2,
  Loader2,
  Plane,
  RefreshCw,
  Server,
  Ticket,
} from "lucide-react";
import { api, formatFcfa } from "@/lib/api";
import type { SessionData, TableauDeBord } from "@/lib/types";

interface Props {
  session: SessionData;
  onOpenCabin: (codeVol: string) => void;
  onNotify: (type: "success" | "error" | "info", text: string) => void;
}

export function DashboardView({ session, onOpenCabin, onNotify }: Props) {
  const [data, setData] = useState<TableauDeBord | null>(null);
  const [loading, setLoading] = useState(true);

  const charger = async () => {
    setLoading(true);
    const res = await api.tableauDeBord(session.token);
    if (res.succes) setData(res.donnees);
    else onNotify("error", res.message);
    setLoading(false);
  };

  useEffect(() => {
    charger();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [session.token]);

  if (loading && !data) {
    return (
      <div className="flex items-center justify-center py-24 text-slate-500 gap-2">
        <Loader2 className="h-5 w-5 animate-spin text-blue-600" />
        Chargement du tableau de bord consolidé…
      </div>
    );
  }

  if (!data) return null;

  const tauxGlobal =
    data.placesTotales > 0
      ? Math.round((100 * data.placesOccupees) / data.placesTotales)
      : 0;

  const kpis = [
    {
      label: "Vols programmés",
      value: String(data.nbVols),
      sub: `${data.placesOccupees} / ${data.placesTotales} sièges (${tauxGlobal}%)`,
      icon: Plane,
      accent: "bg-blue-500/10 text-blue-600 dark:text-blue-400",
    },
    {
      label: "Réservations locales",
      value: String(data.nbReservationsLocales),
      sub: `${data.nbReservationsReseau} sur tout le réseau`,
      icon: Ticket,
      accent: "bg-indigo-500/10 text-indigo-600 dark:text-indigo-400",
    },
    {
      label: "Chiffre d'affaires local",
      value: formatFcfa(data.chiffreAffairesLocal),
      sub: `Quota ${session.agence.id}`,
      icon: Banknote,
      accent: "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400",
    },
    {
      label: "Agences en ligne",
      value: `${data.agencesEnLigne} / ${data.agencesTotal}`,
      sub:
        data.plansTotal > 0
          ? `Plans acceptés : ${data.plansAcceptes}/${data.plansTotal}`
          : "Réseau distribué actif",
      icon: Server,
      accent:
        data.agencesEnLigne === data.agencesTotal
          ? "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400"
          : "bg-amber-500/10 text-amber-600 dark:text-amber-400",
    },
  ];

  const entries = Object.entries(data.tauxRemplissageParVol);

  return (
    <div className="space-y-6">
      {/* Header action */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-slate-900 dark:text-white">
            Vue consolidée du réseau VoyaCI
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Agrégation temps réel depuis {session.agence.nom} et ses agences partenaires
          </p>
        </div>
        <button
          type="button"
          onClick={charger}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800 transition"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
          Actualiser
        </button>
      </div>

      {/* KPIs */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        {kpis.map((k) => {
          const Icon = k.icon;
          return (
            <div
              key={k.label}
              className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                  {k.label}
                </span>
                <span className={`rounded-xl p-2 ${k.accent}`}>
                  <Icon className="h-4 w-4" />
                </span>
              </div>
              <div className="mt-3 text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
                {k.value}
              </div>
              <div className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                {k.sub}
              </div>
            </div>
          );
        })}
      </div>

      {/* Remplissage + Activité récente */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-7 rounded-2xl border border-slate-200/80 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">
              Taux de remplissage par vol
            </h3>
            <span className="text-xs text-slate-400">
              Cliquez sur un vol pour ouvrir sa cabine
            </span>
          </div>
          <div className="space-y-3">
            {entries.map(([code, pct]) => (
              <button
                key={code}
                type="button"
                onClick={() => onOpenCabin(code)}
                className="group w-full text-left rounded-xl p-2 -mx-2 hover:bg-slate-50 dark:hover:bg-slate-800/60 transition"
              >
                <div className="flex items-center justify-between text-xs mb-1.5">
                  <span className="font-semibold text-slate-800 dark:text-slate-200 inline-flex items-center gap-1.5">
                    {code}
                    <ArrowUpRight className="h-3.5 w-3.5 opacity-0 group-hover:opacity-100 text-blue-600 transition" />
                  </span>
                  <span className="font-mono font-semibold text-slate-600 dark:text-slate-300">
                    {pct}%
                  </span>
                </div>
                <div className="h-2.5 w-full rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                  <div
                    className={`h-full rounded-full transition-all ${
                      pct >= 80
                        ? "bg-gradient-to-r from-orange-500 to-rose-500"
                        : pct >= 55
                        ? "bg-gradient-to-r from-blue-500 to-indigo-500"
                        : "bg-gradient-to-r from-emerald-500 to-teal-500"
                    }`}
                    style={{ width: `${Math.min(100, pct)}%` }}
                  />
                </div>
              </button>
            ))}
          </div>
        </div>

        <div className="lg:col-span-5 rounded-2xl border border-slate-200/80 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 flex flex-col">
          <div className="flex items-center gap-2 mb-4">
            <Activity className="h-4 w-4 text-blue-600" />
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">
              Dernières opérations ({session.agence.id})
            </h3>
          </div>
          {data.dernieresOperations.length === 0 ? (
            <div className="flex-1 flex flex-col items-center justify-center py-10 text-center text-xs text-slate-400">
              <CheckCircle2 className="h-8 w-8 mb-2 text-slate-300 dark:text-slate-700" />
              Aucune opération enregistrée depuis le démarrage de cette agence.
            </div>
          ) : (
            <ul className="space-y-2.5 text-xs">
              {data.dernieresOperations.map((op, i) => (
                <li
                  key={i}
                  className="rounded-xl bg-slate-50 dark:bg-slate-800/70 px-3.5 py-2.5 font-mono text-slate-700 dark:text-slate-200 border border-slate-100 dark:border-slate-800"
                >
                  {op}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}
