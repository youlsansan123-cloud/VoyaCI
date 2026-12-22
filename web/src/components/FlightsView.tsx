"use client";

import { useEffect, useMemo, useState } from "react";
import {
  Armchair,
  Clock,
  Loader2,
  Network,
  Plane,
  RefreshCw,
  Search,
  Sparkles,
} from "lucide-react";
import { api, formatDateHeure, formatDuree, formatFcfa } from "@/lib/api";
import type { ResultatRecherche, SessionData, Vol } from "@/lib/types";

interface Props {
  session: SessionData;
  onOpenCabin: (codeVol: string, highlightSeat?: string) => void;
  onNotify: (type: "success" | "error" | "info", text: string) => void;
}

export function FlightsView({ session, onOpenCabin, onNotify }: Props) {
  const [vols, setVols] = useState<Vol[]>([]);
  const [loading, setLoading] = useState(true);
  const [filtre, setFiltre] = useState("");

  // Recherche distribuée
  const [codeVol, setCodeVol] = useState("VC311");
  const [classe, setClasse] = useState("Affaires");
  const [preference, setPreference] = useState("Hublot");
  const [searching, setSearching] = useState(false);
  const [resultat, setResultat] = useState<ResultatRecherche | null>(null);

  const charger = async () => {
    setLoading(true);
    const res = await api.vols(session.token);
    if (res.succes) {
      setVols(res.donnees);
      if (res.donnees.length > 0 && !res.donnees.some((v) => v.code === codeVol)) {
        setCodeVol(res.donnees[0].code);
      }
    } else {
      onNotify("error", res.message);
    }
    setLoading(false);
  };

  useEffect(() => {
    charger();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [session.token]);

  const volsFiltres = useMemo(() => {
    const q = filtre.trim().toLowerCase();
    if (!q) return vols;
    return vols.filter(
      (v) =>
        v.code.toLowerCase().includes(q) ||
        v.libelleTrajet.toLowerCase().includes(q) ||
        v.destination.toLowerCase().includes(q) ||
        v.typeAvion.toLowerCase().includes(q)
    );
  }, [vols, filtre]);

  const lancerRecherche = async () => {
    setSearching(true);
    const res = await api.chercherPlace(session.token, codeVol, classe, preference);
    setSearching(false);
    if (res.succes) {
      setResultat(res.donnees);
    } else {
      onNotify("error", res.message);
    }
  };

  const canReserve = session.utilisateur.role !== "PILOTE";

  return (
    <div className="space-y-6">
      {/* Recherche distribuée inter-agences */}
      {canReserve && (
        <div className="rounded-2xl border border-blue-200/70 bg-gradient-to-br from-blue-50/80 via-white to-indigo-50/50 p-5 sm:p-6 shadow-sm dark:border-blue-900/50 dark:from-blue-950/30 dark:via-slate-900 dark:to-indigo-950/20">
          <div className="flex items-center gap-2 mb-3">
            <span className="rounded-xl bg-blue-600 p-2 text-white">
              <Network className="h-4 w-4" />
            </span>
            <div>
              <h2 className="text-sm font-bold text-slate-900 dark:text-white">
                Recherche distribuée de place libre
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Interroge d&apos;abord {session.agence.id}, puis les agences partenaires en temps réel
              </p>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 mt-4">
            <select
              value={codeVol}
              onChange={(e) => setCodeVol(e.target.value)}
              className="rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm dark:border-slate-700 dark:bg-slate-900"
            >
              {vols.map((v) => (
                <option key={v.code} value={v.code}>
                  {v.code} — {v.libelleTrajet}
                </option>
              ))}
            </select>
            <select
              value={classe}
              onChange={(e) => setClasse(e.target.value)}
              className="rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm dark:border-slate-700 dark:bg-slate-900"
            >
              <option value="Affaires">Classe Affaires</option>
              <option value="Économique">Classe Économique</option>
            </select>
            <select
              value={preference}
              onChange={(e) => setPreference(e.target.value)}
              className="rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm dark:border-slate-700 dark:bg-slate-900"
            >
              <option value="Hublot">Hublot</option>
              <option value="Couloir">Couloir</option>
              <option value="Indifférent">Indifférent</option>
            </select>
            <button
              type="button"
              disabled={searching || vols.length === 0}
              onClick={lancerRecherche}
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-60 transition"
            >
              {searching ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Sparkles className="h-4 w-4" />
              )}
              Chercher sur le réseau
            </button>
          </div>

          {resultat && (
            <div className="mt-4 rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-950/70 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="text-sm">
                  {resultat.trouve ? (
                    <span className="font-semibold text-emerald-700 dark:text-emerald-400">
                      Place {resultat.siege} trouvée chez {resultat.agence} ({resultat.classe} ·{" "}
                      {formatFcfa(resultat.prix)})
                    </span>
                  ) : (
                    <span className="font-semibold text-rose-600 dark:text-rose-400">
                      Aucune place disponible selon ces critères.
                    </span>
                  )}
                </div>
                {resultat.trouve && resultat.siege && (
                  <button
                    type="button"
                    onClick={() => onOpenCabin(codeVol, resultat.siege!)}
                    className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 transition"
                  >
                    <Armchair className="h-3.5 w-3.5" />
                    Ouvrir sur le plan ({resultat.siege})
                  </button>
                )}
              </div>
              <div className="space-y-1 text-xs font-mono text-slate-600 dark:text-slate-300">
                {resultat.trace.map((ligne, idx) => (
                  <div key={idx}>{ligne}</div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* Barre de recherche & rafraîchissement */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="relative flex-1 min-w-[220px] max-w-md">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={filtre}
            onChange={(e) => setFiltre(e.target.value)}
            placeholder="Filtrer par code, destination ou avion…"
            className="w-full rounded-xl border border-slate-200 bg-white pl-10 pr-4 py-2.5 text-sm outline-none focus:border-blue-500 dark:border-slate-800 dark:bg-slate-900"
          />
        </div>
        <button
          type="button"
          onClick={charger}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-200 transition"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
          Actualiser ({volsFiltres.length} vols)
        </button>
      </div>

      {/* Grille responsive de cartes de vols */}
      {loading && vols.length === 0 ? (
        <div className="flex items-center justify-center py-20 text-slate-500 gap-2">
          <Loader2 className="h-5 w-5 animate-spin text-blue-600" />
          Chargement des vols consolidés…
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {volsFiltres.map((v) => {
            const pct =
              v.placesTotales > 0
                ? Math.round((100 * v.placesOccupees) / v.placesTotales)
                : 0;
            const libres = Math.max(0, v.placesTotales - v.placesOccupees);
            return (
              <div
                key={v.code}
                className="flex flex-col justify-between rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm hover:shadow-md hover:border-blue-300 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-blue-800 transition"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="inline-flex items-center gap-1.5 rounded-lg bg-blue-50 px-2.5 py-1 text-xs font-bold text-blue-700 dark:bg-blue-950/70 dark:text-blue-300">
                      <Plane className="h-3.5 w-3.5" />
                      {v.code}
                    </span>
                    <span className="rounded-lg bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600 dark:bg-slate-800 dark:text-slate-300">
                      {v.typeAvion}
                    </span>
                  </div>

                  <h3 className="mt-3 text-base font-bold text-slate-900 dark:text-white">
                    {v.libelleTrajet}
                  </h3>
                  <div className="mt-1 flex items-center gap-3 text-xs text-slate-500 dark:text-slate-400">
                    <span>{formatDateHeure(v.depart)}</span>
                    <span className="inline-flex items-center gap-1">
                      <Clock className="h-3 w-3" />
                      {formatDuree(v.dureeMinutes)}
                    </span>
                  </div>

                  {/* Remplissage */}
                  <div className="mt-4">
                    <div className="flex items-center justify-between text-xs mb-1">
                      <span className="text-slate-500 dark:text-slate-400">
                        {libres} places libres
                      </span>
                      <span className="font-semibold text-slate-700 dark:text-slate-200">
                        {v.placesOccupees}/{v.placesTotales} ({pct}%)
                      </span>
                    </div>
                    <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                      <div
                        className="h-full rounded-full bg-blue-600"
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                </div>

                <div className="mt-5 pt-4 border-t border-slate-100 dark:border-slate-800 flex items-end justify-between gap-3">
                  <div className="text-xs space-y-0.5">
                    <div className="text-slate-500 dark:text-slate-400">
                      Éco :{" "}
                      <strong className="text-slate-900 dark:text-white">
                        {formatFcfa(v.prixEco)}
                      </strong>
                    </div>
                    <div className="text-slate-500 dark:text-slate-400">
                      Affaires :{" "}
                      <strong className="text-orange-600 dark:text-orange-400">
                        {formatFcfa(v.prixAffaires)}
                      </strong>
                    </div>
                  </div>

                  {canReserve && (
                    <button
                      type="button"
                      onClick={() => onOpenCabin(v.code)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-blue-600 dark:bg-blue-600 dark:hover:bg-blue-500 transition"
                    >
                      <Armchair className="h-3.5 w-3.5" />
                      Cabine
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
