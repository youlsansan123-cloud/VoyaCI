"use client";

import { useEffect, useState } from "react";
import {
  CalendarOff,
  CheckCircle2,
  Loader2,
  Play,
  Plus,
  Sparkles,
  Trash2,
} from "lucide-react";
import { api, formatDateHeure } from "@/lib/api";
import type {
  Indisponibilite,
  Pilote,
  ResultatPlanning,
  SessionData,
} from "@/lib/types";

interface Props {
  session: SessionData;
  onNotify: (type: "success" | "error" | "info", text: string) => void;
}

export function PlanningView({ session, onNotify }: Props) {
  const [pilotes, setPilotes] = useState<Pilote[]>([]);
  const [indispos, setIndispos] = useState<Indisponibilite[]>([]);
  const [consulterPartenaires, setConsulterPartenaires] = useState(true);
  const [resultat, setResultat] = useState<ResultatPlanning | null>(null);
  const [running, setRunning] = useState(false);
  const [applying, setApplying] = useState(false);

  // Formulaire nouvelle indisponibilité
  const [matricule, setMatricule] = useState("P001");
  const [debut, setDebut] = useState("2026-12-16");
  const [fin, setFin] = useState("2026-12-16");
  const [motif, setMotif] = useState("Formation sécurité");

  const charger = async () => {
    const [rp, ri] = await Promise.all([
      api.pilotes(session.token),
      api.indisponibilites(session.token),
    ]);
    if (rp.succes) setPilotes(rp.donnees);
    if (ri.succes) setIndispos(ri.donnees);
  };

  useEffect(() => {
    charger();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [session.token]);

  const ajouterIndispo = async (e: React.FormEvent) => {
    e.preventDefault();
    const res = await api.ajouterIndisponibilite(session.token, {
      matricule,
      debut,
      fin,
      motif,
    });
    if (res.succes) {
      onNotify("success", res.message);
      charger();
    } else {
      onNotify("error", res.message);
    }
  };

  const supprimerIndispo = async (id: string) => {
    const res = await api.supprimerIndisponibilite(session.token, id);
    if (res.succes) {
      onNotify("success", res.message);
      charger();
    } else {
      onNotify("error", res.message);
    }
  };

  const optimiser = async () => {
    setRunning(true);
    const res = await api.optimiserPlanning(session.token, consulterPartenaires);
    setRunning(false);
    if (res.succes) {
      setResultat(res.donnees);
      onNotify(
        "success",
        `Optimisation terminée en ${res.donnees.dureeCalculMs} ms (σ = ${res.donnees.ecartTypeHeures} h)`
      );
    } else {
      onNotify("error", res.message);
    }
  };

  const appliquer = async () => {
    setApplying(true);
    const res = await api.appliquerPlanning(session.token);
    setApplying(false);
    if (res.succes) {
      onNotify("success", res.message);
    } else {
      onNotify("error", res.message);
    }
  };

  return (
    <div className="space-y-6">
      {/* Bandeau de lancement de l'optimiseur */}
      <div className="rounded-2xl border border-indigo-200/70 bg-gradient-to-br from-indigo-50/70 via-white to-blue-50/50 p-5 sm:p-6 shadow-sm dark:border-indigo-900/50 dark:from-indigo-950/30 dark:via-slate-900 dark:to-blue-950/20">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-indigo-600" />
              Optimiseur d&apos;équipages (Backtracking + Équité)
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Contraintes C1–C5 : qualification avion, grade CDB, indisponibilités multi-agences, repos 10 h, plafond 36 h.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <label className="inline-flex items-center gap-2 text-xs font-medium text-slate-700 dark:text-slate-300 cursor-pointer">
              <input
                type="checkbox"
                checked={consulterPartenaires}
                onChange={(e) => setConsulterPartenaires(e.target.checked)}
                className="rounded border-slate-300 text-blue-600"
              />
              Consulter les indisponibilités partenaires
            </label>
            <button
              type="button"
              disabled={running}
              onClick={optimiser}
              className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 shadow-sm"
            >
              {running ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Play className="h-4 w-4" />
              )}
              Lancer l&apos;optimisation
            </button>
            {resultat && (
              <button
                type="button"
                disabled={applying}
                onClick={appliquer}
                className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
              >
                {applying ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <CheckCircle2 className="h-4 w-4" />
                )}
                Appliquer aux plans de vol
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Résultats de l'optimisation */}
      {resultat && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Tableau des affectations */}
          <div className="lg:col-span-7 rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <div className="flex flex-wrap items-center justify-between gap-2 mb-4">
              <h3 className="text-sm font-bold text-slate-900 dark:text-white">
                Affectations calculées ({resultat.affectations.length} vols)
              </h3>
              <div className="flex flex-wrap gap-2 text-[11px] font-mono">
                <span className="rounded bg-blue-50 px-2 py-0.5 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300">
                  σ = {resultat.ecartTypeHeures} h
                </span>
                <span className="rounded bg-slate-100 px-2 py-0.5 text-slate-600 dark:bg-slate-800 dark:text-slate-300">
                  {resultat.noeudsExplores} nœuds · {resultat.dureeCalculMs} ms
                </span>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="text-[11px] uppercase text-slate-400 border-b border-slate-100 dark:border-slate-800">
                  <tr>
                    <th className="py-2 pr-3">Vol</th>
                    <th className="py-2 pr-3">Service</th>
                    <th className="py-2 pr-3">CDB</th>
                    <th className="py-2">OPL</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {resultat.affectations.map((a) => (
                    <tr key={a.codeVol}>
                      <td className="py-2.5 pr-3">
                        <div className="font-bold text-slate-900 dark:text-white">
                          {a.codeVol}
                        </div>
                        <div className="text-[11px] text-slate-400">
                          {a.typeAvion}
                        </div>
                      </td>
                      <td className="py-2.5 pr-3 text-slate-600 dark:text-slate-300 whitespace-nowrap">
                        {formatDateHeure(a.debutService)}
                      </td>
                      <td className="py-2.5 pr-3 font-mono font-semibold text-blue-700 dark:text-blue-400">
                        {a.commandant}
                      </td>
                      <td className="py-2.5 font-mono font-semibold text-emerald-700 dark:text-emerald-400">
                        {a.copilote}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Charge horaire par pilote */}
          <div className="lg:col-span-5 rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900 space-y-4">
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">
              Équité — Heures de vol par pilote (max 36 h)
            </h3>
            <div className="space-y-2.5">
              {Object.entries(resultat.heuresParPilote).map(([mat, h]) => (
                <div key={mat}>
                  <div className="flex items-center justify-between text-xs mb-1">
                    <span className="truncate text-slate-700 dark:text-slate-300">
                      <strong className="font-mono">{mat}</strong> ·{" "}
                      {resultat.nomsPilotes[mat]}
                    </span>
                    <span className="font-mono font-semibold">{h} h</span>
                  </div>
                  <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                    <div
                      className="h-full rounded-full bg-gradient-to-r from-indigo-500 to-blue-500"
                      style={{ width: `${Math.min(100, (h / 36) * 100)}%` }}
                    />
                  </div>
                </div>
              ))}
            </div>

            <div className="pt-3 border-t border-slate-100 dark:border-slate-800 text-[11px] font-mono text-slate-500 space-y-1">
              <div>
                Agences consultées : {resultat.agencesConsultees.join(", ")}
              </div>
              {resultat.journal.map((j, i) => (
                <div key={i}>{j}</div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Indisponibilités multi-agences */}
      <div className="rounded-2xl border border-slate-200/80 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 space-y-4">
        <div className="flex items-center gap-2">
          <CalendarOff className="h-4 w-4 text-orange-500" />
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">
            Indisponibilités déclarées sur le réseau ({indispos.length})
          </h3>
        </div>

        <form
          onSubmit={ajouterIndispo}
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-2.5"
        >
          <select
            value={matricule}
            onChange={(e) => setMatricule(e.target.value)}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-950"
          >
            {pilotes.map((p) => (
              <option key={p.matricule} value={p.matricule}>
                {p.matricule} — {p.nomComplet}
              </option>
            ))}
          </select>
          <input
            type="date"
            required
            value={debut}
            onChange={(e) => setDebut(e.target.value)}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-950"
          />
          <input
            type="date"
            required
            value={fin}
            onChange={(e) => setFin(e.target.value)}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-950"
          />
          <input
            required
            placeholder="Motif (congé, simulateur…)"
            value={motif}
            onChange={(e) => setMotif(e.target.value)}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-950"
          />
          <button
            type="submit"
            className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-slate-900 px-3 py-2 text-xs font-semibold text-white hover:bg-blue-600 dark:bg-blue-600"
          >
            <Plus className="h-3.5 w-3.5" />
            Ajouter ({session.agence.id})
          </button>
        </form>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
          {indispos.map((i) => (
            <div
              key={i.id}
              className="flex items-center justify-between gap-2 rounded-xl border border-slate-100 bg-slate-50 px-3.5 py-2.5 text-xs dark:border-slate-800 dark:bg-slate-950"
            >
              <div className="min-w-0">
                <div className="font-semibold text-slate-900 dark:text-white">
                  {i.matricule} · {i.motif}
                </div>
                <div className="text-[11px] text-slate-400">
                  {i.debut} → {i.fin} · Agence {i.agence}
                </div>
              </div>
              {i.agence === session.agence.id && (
                <button
                  type="button"
                  onClick={() => supprimerIndispo(i.id)}
                  className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/50"
                  title="Supprimer"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              )}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
