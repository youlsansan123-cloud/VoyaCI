"use client";

import { useEffect, useState } from "react";
import {
  CheckCircle2,
  Compass,
  Fuel,
  Gauge,
  Loader2,
  RefreshCw,
  Route,
  Save,
} from "lucide-react";
import { api, formatDuree } from "@/lib/api";
import type { Pilote, PlanDeVol, SessionData } from "@/lib/types";

interface Props {
  session: SessionData;
  onNotify: (type: "success" | "error" | "info", text: string) => void;
}

export function FlightPlansView({ session, onNotify }: Props) {
  const [plans, setPlans] = useState<PlanDeVol[]>([]);
  const [pilotes, setPilotes] = useState<Pilote[]>([]);
  const [selectedCode, setSelectedCode] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  // Édition (agent)
  const [niveauVol, setNiveauVol] = useState(330);
  const [commandant, setCommandant] = useState("");
  const [copilote, setCopilote] = useState("");
  const [remarques, setRemarques] = useState("");

  const charger = async () => {
    setLoading(true);
    const [rp, rpil] = await Promise.all([
      api.plans(session.token),
      api.pilotes(session.token),
    ]);
    if (rp.succes) {
      setPlans(rp.donnees);
      if (rp.donnees.length > 0) {
        const cur =
          rp.donnees.find((p) => p.codeVol === selectedCode) ?? rp.donnees[0];
        selectPlan(cur);
      }
    } else {
      onNotify("error", rp.message);
    }
    if (rpil.succes) setPilotes(rpil.donnees);
    setLoading(false);
  };

  const selectPlan = (p: PlanDeVol) => {
    setSelectedCode(p.codeVol);
    setNiveauVol(p.niveauVol);
    setCommandant(p.commandant || "");
    setCopilote(p.copilote || "");
    setRemarques(p.remarques || "");
  };

  useEffect(() => {
    charger();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [session.token]);

  const current = plans.find((p) => p.codeVol === selectedCode) ?? null;
  const isAgent = session.utilisateur.role === "AGENT";
  const isCdtOfPlan =
    session.utilisateur.role === "PILOTE" &&
    current &&
    session.utilisateur.matriculePilote === current.commandant;

  const sauvegarder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!current) return;
    setSaving(true);
    const res = await api.majPlan(session.token, current.codeVol, {
      niveauVol,
      commandant,
      copilote,
      remarques,
    });
    setSaving(false);
    if (res.succes) {
      onNotify("success", res.message);
      charger();
    } else {
      onNotify("error", res.message);
    }
  };

  const accepter = async () => {
    if (!current) return;
    setSaving(true);
    const res = await api.accepterPlan(session.token, current.codeVol);
    setSaving(false);
    if (res.succes) {
      onNotify("success", res.message);
      charger();
    } else {
      onNotify("error", res.message);
    }
  };

  const nomPilote = (mat: string | null) => {
    if (!mat) return "Non affecté";
    const p = pilotes.find((x) => x.matricule === mat);
    return p ? `${p.matricule} — ${p.nomComplet} (${p.grade})` : mat;
  };

  if (loading && plans.length === 0) {
    return (
      <div className="flex items-center justify-center py-20 text-slate-500 gap-2">
        <Loader2 className="h-5 w-5 animate-spin text-blue-600" />
        Chargement des plans de vol…
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
      {/* Liste des plans */}
      <div className="lg:col-span-4 space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="text-sm font-bold text-slate-900 dark:text-white">
            Plans de vol ({plans.length})
          </h2>
          <button
            type="button"
            onClick={charger}
            className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-slate-600 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-300"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
            Maj
          </button>
        </div>

        {plans.length === 0 ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-6 text-xs text-slate-500 dark:border-slate-800 dark:bg-slate-900">
            Aucun plan de vol ne vous est encore affecté. Demandez à un agent de lancer la planification.
          </div>
        ) : (
          <div className="space-y-2 max-h-[640px] overflow-y-auto pr-1">
            {plans.map((p) => {
              const active = p.codeVol === selectedCode;
              const badgeCls = p.statut.includes("Accepté")
                ? "bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300"
                : p.statut.includes("Proposé")
                ? "bg-blue-100 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300"
                : "bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-400";
              return (
                <button
                  key={p.codeVol}
                  type="button"
                  onClick={() => selectPlan(p)}
                  className={`w-full rounded-xl border p-3.5 text-left transition ${
                    active
                      ? "border-blue-600 bg-blue-50/70 ring-2 ring-blue-600/15 dark:border-blue-500 dark:bg-blue-950/40"
                      : "border-slate-200 bg-white hover:border-slate-300 dark:border-slate-800 dark:bg-slate-900"
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-bold text-sm text-slate-900 dark:text-white">
                      {p.codeVol}
                    </span>
                    <span className={`rounded-md px-2 py-0.5 text-[10px] font-semibold ${badgeCls}`}>
                      {p.statut}
                    </span>
                  </div>
                  <div className="mt-1.5 text-xs text-slate-500 dark:text-slate-400">
                    FL{p.niveauVol} · {p.distanceKm} km · {formatDuree(p.dureeMinutes)}
                  </div>
                  <div className="mt-1 text-[11px] text-slate-400 truncate">
                    CDB : {p.commandant || "—"} · OPL : {p.copilote || "—"}
                  </div>
                </button>
              );
            })}
          </div>
        )}
      </div>

      {/* Détail + Carte SVG */}
      <div className="lg:col-span-8 space-y-5">
        {current && (
          <>
            {/* Carte de route orthodromique SVG */}
            <div className="rounded-2xl border border-slate-200/80 bg-slate-900 p-5 text-white shadow-sm">
              <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
                <div className="flex items-center gap-2">
                  <Compass className="h-5 w-5 text-blue-400" />
                  <h3 className="text-base font-bold">
                    Route orthodromique — {current.codeVol}
                  </h3>
                </div>
                <div className="flex flex-wrap gap-2 text-xs">
                  <span className="inline-flex items-center gap-1 rounded-lg bg-white/10 px-2.5 py-1">
                    <Route className="h-3.5 w-3.5 text-blue-300" />
                    {current.distanceKm} km
                  </span>
                  <span className="inline-flex items-center gap-1 rounded-lg bg-white/10 px-2.5 py-1">
                    <Gauge className="h-3.5 w-3.5 text-emerald-300" />
                    FL{current.niveauVol} · {formatDuree(current.dureeMinutes)}
                  </span>
                  <span className="inline-flex items-center gap-1 rounded-lg bg-white/10 px-2.5 py-1">
                    <Fuel className="h-3.5 w-3.5 text-orange-300" />
                    {current.carburantKg.toLocaleString("fr-FR")} kg
                  </span>
                </div>
              </div>

              <RouteMapSvg route={current.route} />
            </div>

            {/* Équipage & Actions */}
            <div className="rounded-2xl border border-slate-200/80 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              {isAgent ? (
                <form onSubmit={sauvegarder} className="space-y-4">
                  <h4 className="text-sm font-bold text-slate-900 dark:text-white">
                    Paramètres & affectation équipage
                  </h4>
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                    <div>
                      <label className="block text-xs font-semibold text-slate-500 mb-1">
                        Niveau de vol (FL150–410)
                      </label>
                      <input
                        type="number"
                        min={150}
                        max={410}
                        step={10}
                        value={niveauVol}
                        onChange={(e) => setNiveauVol(Number(e.target.value))}
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-500 mb-1">
                        Commandant (CDB)
                      </label>
                      <select
                        value={commandant}
                        onChange={(e) => setCommandant(e.target.value)}
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                      >
                        <option value="">— Non affecté —</option>
                        {pilotes
                          .filter((p) => p.grade === "CDB")
                          .map((p) => (
                            <option key={p.matricule} value={p.matricule}>
                              {p.matricule} · {p.nomComplet}
                            </option>
                          ))}
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-500 mb-1">
                        Copilote (OPL / CDB)
                      </label>
                      <select
                        value={copilote}
                        onChange={(e) => setCopilote(e.target.value)}
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                      >
                        <option value="">— Non affecté —</option>
                        {pilotes.map((p) => (
                          <option key={p.matricule} value={p.matricule}>
                            {p.matricule} · {p.nomComplet} ({p.grade})
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-500 mb-1">
                      Remarques opérationnelles
                    </label>
                    <textarea
                      rows={2}
                      value={remarques}
                      onChange={(e) => setRemarques(e.target.value)}
                      placeholder="Météo, NOTAM, consignes particulières…"
                      className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                    />
                  </div>
                  <div className="flex justify-end">
                    <button
                      type="submit"
                      disabled={saving}
                      className="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-blue-700"
                    >
                      {saving ? (
                        <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      ) : (
                        <Save className="h-3.5 w-3.5" />
                      )}
                      Enregistrer & proposer à l&apos;équipage
                    </button>
                  </div>
                </form>
              ) : (
                <div className="space-y-4">
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
                    <div className="rounded-xl bg-slate-50 dark:bg-slate-950 p-3.5">
                      <div className="text-slate-400">Commandant de bord</div>
                      <div className="mt-1 font-semibold text-slate-900 dark:text-white">
                        {nomPilote(current.commandant)}
                      </div>
                    </div>
                    <div className="rounded-xl bg-slate-50 dark:bg-slate-950 p-3.5">
                      <div className="text-slate-400">Copilote</div>
                      <div className="mt-1 font-semibold text-slate-900 dark:text-white">
                        {nomPilote(current.copilote)}
                      </div>
                    </div>
                  </div>
                  {current.remarques && (
                    <div className="rounded-xl bg-amber-50 dark:bg-amber-950/30 p-3.5 text-xs text-amber-800 dark:text-amber-300">
                      <strong>Remarques :</strong> {current.remarques}
                    </div>
                  )}
                  {isCdtOfPlan && !current.statut.includes("Accepté") && (
                    <button
                      type="button"
                      disabled={saving}
                      onClick={accepter}
                      className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-emerald-700"
                    >
                      {saving ? (
                        <Loader2 className="h-4 w-4 animate-spin" />
                      ) : (
                        <CheckCircle2 className="h-4 w-4" />
                      )}
                      Accepter ce plan de vol (CDB)
                    </button>
                  )}
                </div>
              )}
            </div>
          </>
        )}
      </div>
    </div>
  );
}

function RouteMapSvg({ route }: { route: PlanDeVol["route"] }) {
  if (!route || route.length === 0) return null;
  const lats = route.map((p) => p.latitude);
  const lons = route.map((p) => p.longitude);
  const minLat = Math.min(...lats) - 2;
  const maxLat = Math.max(...lats) + 2;
  const minLon = Math.min(...lons) - 3;
  const maxLon = Math.max(...lons) + 3;
  const W = 640;
  const H = 220;
  const pad = 36;

  const project = (lat: number, lon: number) => {
    const x = pad + ((lon - minLon) / Math.max(0.1, maxLon - minLon)) * (W - pad * 2);
    const y = H - pad - ((lat - minLat) / Math.max(0.1, maxLat - minLat)) * (H - pad * 2);
    return { x, y };
  };

  const pts = route.map((p) => ({ ...p, ...project(p.latitude, p.longitude) }));
  const polyline = pts.map((p) => `${p.x},${p.y}`).join(" ");

  return (
    <svg
      viewBox={`0 0 ${W} ${H}`}
      className="w-full h-auto rounded-xl bg-slate-950/70 ring-1 ring-white/10"
    >
      {/* Grille légère */}
      {[1, 2, 3].map((i) => (
        <line
          key={`h-${i}`}
          x1={0}
          x2={W}
          y1={(H / 4) * i}
          y2={(H / 4) * i}
          stroke="rgba(148,163,184,0.12)"
          strokeDasharray="4 4"
        />
      ))}
      <polyline
        points={polyline}
        fill="none"
        stroke="#38bdf8"
        strokeWidth={2.5}
        strokeDasharray="6 4"
      />
      {pts.map((p, idx) => (
        <g key={`${p.nom}-${idx}`}>
          <circle
            cx={p.x}
            cy={p.y}
            r={p.aeroport ? 6 : 3.5}
            fill={p.aeroport ? "#f97316" : "#38bdf8"}
            stroke="#0f172a"
            strokeWidth={2}
          />
          <text
            x={p.x}
            y={p.y - 10}
            textAnchor="middle"
            fill={p.aeroport ? "#ffffff" : "#94a3b8"}
            fontSize={p.aeroport ? 12 : 10}
            fontWeight={p.aeroport ? "bold" : "normal"}
            fontFamily="monospace"
          >
            {p.nom}
          </text>
        </g>
      ))}
    </svg>
  );
}
