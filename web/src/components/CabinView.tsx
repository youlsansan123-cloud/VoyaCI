"use client";

import { useEffect, useMemo, useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  Loader2,
  Lock,
  Plane,
  RefreshCw,
  UserCheck,
  X,
} from "lucide-react";
import { api, formatDateHeure, formatFcfa } from "@/lib/api";
import type {
  OccupationSiege,
  OccupationVol,
  Reservation,
  SessionData,
  Vol,
} from "@/lib/types";

interface Props {
  session: SessionData;
  initialFlight: string;
  highlightSeat?: string | null;
  onSelectFlight: (code: string) => void;
  onNotify: (type: "success" | "error" | "info", text: string) => void;
}

const AGENCE_BADGE: Record<string, string> = {
  PLT: "bg-blue-100 text-blue-700 border-blue-300 dark:bg-blue-950/60 dark:text-blue-300 dark:border-blue-800",
  COC: "bg-teal-100 text-teal-700 border-teal-300 dark:bg-teal-950/60 dark:text-teal-300 dark:border-teal-800",
  YAM: "bg-amber-100 text-amber-800 border-amber-300 dark:bg-amber-950/60 dark:text-amber-300 dark:border-amber-800",
};

export function CabinView({
  session,
  initialFlight,
  highlightSeat,
  onSelectFlight,
  onNotify,
}: Props) {
  const [vols, setVols] = useState<Vol[]>([]);
  const [codeVol, setCodeVol] = useState(initialFlight || "VC501");
  const [occ, setOcc] = useState<OccupationVol | null>(null);
  const [loading, setLoading] = useState(true);

  // Modal réservation
  const [seatToBook, setSeatToBook] = useState<OccupationSiege | null>(null);
  const [form, setForm] = useState({
    nom: "",
    prenom: "",
    passeport: "",
    nationalite: "Ivoirienne",
    email: "",
    telephone: "+225 07 00 00 00",
  });
  const [submitting, setSubmitting] = useState(false);

  // Modal infos passager (ré-authentification)
  const [seatToInspect, setSeatToInspect] = useState<OccupationSiege | null>(null);
  const [authLogin, setAuthLogin] = useState(session.utilisateur.login);
  const [authMdp, setAuthMdp] = useState("");
  const [passengerInfo, setPassengerInfo] = useState<Reservation | null>(null);
  const [inspectError, setInspectError] = useState<string | null>(null);
  const [inspecting, setInspecting] = useState(false);

  useEffect(() => {
    setCodeVol(initialFlight);
  }, [initialFlight]);

  useEffect(() => {
    api.vols(session.token).then((r) => {
      if (r.succes) setVols(r.donnees);
    });
  }, [session.token]);

  const chargerCabine = async (volCode = codeVol) => {
    setLoading(true);
    const res = await api.occupationVol(session.token, volCode);
    if (res.succes) setOcc(res.donnees);
    else onNotify("error", res.message);
    setLoading(false);
  };

  useEffect(() => {
    chargerCabine(codeVol);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [codeVol, session.token]);

  const seatMap = useMemo(() => {
    const m = new Map<string, OccupationSiege>();
    occ?.sieges.forEach((s) => m.set(s.siege, s));
    return m;
  }, [occ]);

  const stats = useMemo(() => {
    let libres = 0;
    let occupes = 0;
    let horsLigne = 0;
    occ?.sieges.forEach((s) => {
      if (s.etat === "LIBRE") libres++;
      else if (s.etat === "OCCUPE") occupes++;
      else horsLigne++;
    });
    return { libres, occupes, horsLigne };
  }, [occ]);

  const onSeatClick = (s: OccupationSiege) => {
    if (s.etat === "HORS_LIGNE") {
      onNotify(
        "error",
        `Siège ${s.siege} géré par ${s.agenceProprietaire} (actuellement hors ligne).`
      );
      return;
    }
    if (s.etat === "LIBRE") {
      setSeatToBook(s);
    } else {
      setSeatToInspect(s);
      setPassengerInfo(null);
      setInspectError(null);
      setAuthLogin(session.utilisateur.login);
      setAuthMdp("");
    }
  };

  const confirmerReservation = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!seatToBook) return;
    setSubmitting(true);
    const res = await api.creerReservation(session.token, {
      codeVol,
      siege: seatToBook.siege,
      ...form,
    });
    setSubmitting(false);
    if (res.succes) {
      onNotify("success", res.message);
      setSeatToBook(null);
      setForm({
        nom: "",
        prenom: "",
        passeport: "",
        nationalite: "Ivoirienne",
        email: "",
        telephone: "+225 07 00 00 00",
      });
      chargerCabine(codeVol);
    } else {
      onNotify("error", res.message);
    }
  };

  const consulterPassager = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!seatToInspect) return;
    setInspecting(true);
    setInspectError(null);
    const res = await api.infosPassager(
      session.token,
      codeVol,
      seatToInspect.siege,
      authLogin,
      authMdp
    );
    setInspecting(false);
    if (res.succes) {
      setPassengerInfo(res.donnees);
    } else {
      setInspectError(res.message);
    }
  };

  const cfg = occ?.configuration;

  return (
    <div className="space-y-6">
      {/* Barre supérieure : sélecteur de vol + stats */}
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200/80 bg-white p-4 sm:p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="flex flex-wrap items-center gap-3">
          <select
            value={codeVol}
            onChange={(e) => {
              setCodeVol(e.target.value);
              onSelectFlight(e.target.value);
            }}
            className="rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm font-semibold dark:border-slate-700 dark:bg-slate-950"
          >
            {vols.map((v) => (
              <option key={v.code} value={v.code}>
                {v.code} — {v.libelleTrajet} ({v.typeAvion})
              </option>
            ))}
          </select>
          <button
            type="button"
            onClick={() => chargerCabine(codeVol)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3 py-2.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
            Actualiser
          </button>
        </div>

        <div className="flex flex-wrap items-center gap-2 text-xs">
          <span className="rounded-lg bg-emerald-50 px-2.5 py-1 font-semibold text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300">
            {stats.libres} libres
          </span>
          <span className="rounded-lg bg-slate-100 px-2.5 py-1 font-semibold text-slate-700 dark:bg-slate-800 dark:text-slate-300">
            {stats.occupes} occupés
          </span>
          {stats.horsLigne > 0 && (
            <span className="inline-flex items-center gap-1 rounded-lg bg-amber-100 px-2.5 py-1 font-semibold text-amber-800 dark:bg-amber-950/70 dark:text-amber-300">
              <AlertTriangle className="h-3.5 w-3.5" />
              {stats.horsLigne} hors ligne (mode dégradé)
            </span>
          )}
        </div>
      </div>

      {/* Légende */}
      <div className="flex flex-wrap items-center gap-3 text-xs text-slate-600 dark:text-slate-400">
        <span className="font-semibold text-slate-800 dark:text-slate-200">
          Légende :
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="h-4 w-4 rounded border border-blue-400 bg-blue-100 dark:bg-blue-950" />
          Libre (PLT)
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="h-4 w-4 rounded border border-teal-400 bg-teal-100 dark:bg-teal-950" />
          Libre (COC)
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="h-4 w-4 rounded border border-amber-400 bg-amber-100 dark:bg-amber-950" />
          Libre (YAM)
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="h-4 w-4 rounded bg-slate-700 dark:bg-slate-600" />
          Occupé (clic = infos passager)
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="h-4 w-4 rounded bg-emerald-600" />
          Réservé par moi
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="h-4 w-4 rounded border border-dashed border-amber-500 bg-amber-50 dark:bg-amber-950/40" />
          Agence hors ligne
        </span>
      </div>

      {/* Fuselage interactif */}
      {loading && !occ ? (
        <div className="flex items-center justify-center py-20 text-slate-500 gap-2">
          <Loader2 className="h-5 w-5 animate-spin text-blue-600" />
          Chargement du plan de cabine…
        </div>
      ) : (
        occ &&
        cfg && (
          <div className="overflow-x-auto pb-4">
            <div className="mx-auto w-fit min-w-[340px] rounded-[3rem] border-2 border-slate-200 bg-white px-6 sm:px-10 py-8 shadow-sm dark:border-slate-800 dark:bg-slate-900">
              {/* Nez de l'avion */}
              <div className="flex flex-col items-center mb-6 pb-5 border-b border-dashed border-slate-200 dark:border-slate-800">
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-blue-50 text-blue-600 dark:bg-blue-950/60 dark:text-blue-400">
                  <Plane className="h-6 w-6 -rotate-90" />
                </div>
                <div className="mt-2 text-sm font-bold text-slate-900 dark:text-white">
                  {occ.vol.code} · {occ.vol.libelleTrajet}
                </div>
                <div className="text-xs text-slate-500 dark:text-slate-400">
                  {cfg.typeAvion} · {formatDateHeure(occ.vol.depart)} · {cfg.nombreSieges} sièges
                </div>
              </div>

              {/* Rangs */}
              <div className="space-y-1.5">
                {Array.from({ length: cfg.totalRangs }, (_, idx) => {
                  const rang = idx + 1;
                  const estAffaires = rang <= cfg.rangsAffaires;
                  const disp = estAffaires
                    ? cfg.dispositionAffaires
                    : cfg.dispositionEco;
                  const showEcoDivider = rang === cfg.rangsAffaires + 1;

                  return (
                    <div key={rang}>
                      {rang === 1 && (
                        <div className="mb-2 text-center text-[10px] font-bold uppercase tracking-widest text-orange-600 dark:text-orange-400">
                          Classe Affaires · {formatFcfa(occ.vol.prixAffaires)}
                        </div>
                      )}
                      {showEcoDivider && (
                        <div className="my-4 flex items-center gap-3">
                          <div className="h-px flex-1 bg-slate-200 dark:bg-slate-700" />
                          <span className="text-[10px] font-bold uppercase tracking-widest text-slate-400">
                            Classe Économique · {formatFcfa(occ.vol.prixEco)}
                          </span>
                          <div className="h-px flex-1 bg-slate-200 dark:bg-slate-700" />
                        </div>
                      )}

                      <div className="flex items-center justify-center gap-1.5">
                        <span className="w-6 text-right font-mono text-[11px] text-slate-400 mr-1">
                          {rang}
                        </span>
                        {disp.split("").map((ch, i) => {
                          if (ch === "|") {
                            return <span key={`aisle-${i}`} className="w-5 sm:w-7" />;
                          }
                          const code = `${rang}${ch}`;
                          const info = seatMap.get(code);
                          if (!info) return null;
                          const isHi = highlightSeat === code;
                          let cls =
                            "border text-[11px] font-mono font-semibold transition transform hover:scale-105 ";
                          if (info.etat === "HORS_LIGNE") {
                            cls +=
                              "border-dashed border-amber-400 bg-amber-50/70 text-amber-700 cursor-not-allowed dark:bg-amber-950/30 dark:text-amber-400";
                          } else if (info.reserveParMoi) {
                            cls +=
                              "border-emerald-600 bg-emerald-600 text-white shadow-sm";
                          } else if (info.etat === "OCCUPE") {
                            cls +=
                              "border-slate-700 bg-slate-700 text-slate-200 hover:bg-slate-800 dark:border-slate-600 dark:bg-slate-700";
                          } else {
                            cls +=
                              AGENCE_BADGE[info.agenceProprietaire] ||
                              "border-blue-300 bg-blue-50 text-blue-700";
                          }
                          if (isHi) {
                            cls += " ring-4 ring-orange-500 scale-110 z-10";
                          }

                          return (
                            <button
                              key={code}
                              type="button"
                              onClick={() => onSeatClick(info)}
                              title={`Siège ${code} (${info.classe}) · ${info.etat} · Agence ${info.agenceProprietaire}`}
                              className={`flex items-center justify-center rounded-lg ${
                                estAffaires ? "h-9 w-11" : "h-8 w-9"
                              } ${cls}`}
                            >
                              {ch}
                            </button>
                          );
                        })}
                        <span className="w-6 text-left font-mono text-[11px] text-slate-400 ml-1">
                          {rang}
                        </span>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        )
      )}

      {/* Modal Réservation */}
      {seatToBook && occ && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-center justify-between mb-4">
              <div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white">
                  Réserver le siège {seatToBook.siege}
                </h3>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  {occ.vol.code} · {seatToBook.classe} · Géré par{" "}
                  <strong>{seatToBook.agenceProprietaire}</strong>
                  {seatToBook.agenceProprietaire !== session.agence.id &&
                    " (relais automatique)"}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSeatToBook(null)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <form onSubmit={confirmerReservation} className="space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  placeholder="Nom *"
                  value={form.nom}
                  onChange={(e) => setForm({ ...form, nom: e.target.value })}
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
                <input
                  required
                  placeholder="Prénom *"
                  value={form.prenom}
                  onChange={(e) => setForm({ ...form, prenom: e.target.value })}
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  placeholder="N° Passeport *"
                  value={form.passeport}
                  onChange={(e) =>
                    setForm({ ...form, passeport: e.target.value })
                  }
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
                <input
                  placeholder="Nationalité"
                  value={form.nationalite}
                  onChange={(e) =>
                    setForm({ ...form, nationalite: e.target.value })
                  }
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
              </div>
              <input
                required
                type="email"
                placeholder="Adresse e-mail *"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
              />
              <input
                placeholder="Téléphone"
                value={form.telephone}
                onChange={(e) =>
                  setForm({ ...form, telephone: e.target.value })
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
              />

              <div className="pt-2 flex items-center justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setSeatToBook(null)}
                  className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-600 dark:border-slate-700 dark:text-slate-300"
                >
                  Annuler
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700 disabled:opacity-60"
                >
                  {submitting ? (
                    <Loader2 className="h-3.5 w-3.5 animate-spin" />
                  ) : (
                    <CheckCircle2 className="h-3.5 w-3.5" />
                  )}
                  Confirmer la réservation
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Infos Passager (Accès protégé par ré-authentification) */}
      {seatToInspect && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-center justify-between mb-4">
              <div className="flex items-center gap-2">
                <Lock className="h-4 w-4 text-blue-600" />
                <h3 className="text-base font-bold text-slate-900 dark:text-white">
                  Passager du siège {seatToInspect.siege}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setSeatToInspect(null)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            {!passengerInfo ? (
              <form onSubmit={consulterPassager} className="space-y-3">
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Données personnelles protégées. Confirmez votre identité (agent ou client propriétaire de la réservation).
                </p>
                <input
                  required
                  placeholder="Identifiant"
                  value={authLogin}
                  onChange={(e) => setAuthLogin(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
                <input
                  required
                  type="password"
                  placeholder="Mot de passe"
                  value={authMdp}
                  onChange={(e) => setAuthMdp(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
                {inspectError && (
                  <div className="rounded-xl bg-rose-50 border border-rose-200 px-3 py-2 text-xs text-rose-700 dark:bg-rose-950/40 dark:border-rose-900 dark:text-rose-300">
                    {inspectError}
                  </div>
                )}
                <div className="flex justify-end gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => setSeatToInspect(null)}
                    className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-600 dark:border-slate-700 dark:text-slate-300"
                  >
                    Fermer
                  </button>
                  <button
                    type="submit"
                    disabled={inspecting}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700"
                  >
                    {inspecting ? (
                      <Loader2 className="h-3.5 w-3.5 animate-spin" />
                    ) : (
                      <UserCheck className="h-3.5 w-3.5" />
                    )}
                    Vérifier et afficher
                  </button>
                </div>
              </form>
            ) : (
              <div className="space-y-2.5 text-sm">
                <div className="rounded-xl bg-slate-50 dark:bg-slate-950 p-4 space-y-1.5 text-xs">
                  <div>
                    <span className="text-slate-400">Référence :</span>{" "}
                    <strong className="font-mono">{passengerInfo.id}</strong>
                  </div>
                  <div>
                    <span className="text-slate-400">Passager :</span>{" "}
                    <strong>{passengerInfo.nomPassager}</strong>
                  </div>
                  <div>
                    <span className="text-slate-400">Passeport :</span>{" "}
                    {passengerInfo.passeport} ({passengerInfo.nationalite})
                  </div>
                  <div>
                    <span className="text-slate-400">E-mail :</span>{" "}
                    {passengerInfo.email}
                  </div>
                  <div>
                    <span className="text-slate-400">Téléphone :</span>{" "}
                    {passengerInfo.telephone}
                  </div>
                  <div>
                    <span className="text-slate-400">Tarif :</span>{" "}
                    <strong>{formatFcfa(passengerInfo.prix)}</strong> ({passengerInfo.classe})
                  </div>
                  <div>
                    <span className="text-slate-400">Agence / Créé par :</span>{" "}
                    {passengerInfo.agence} · {passengerInfo.creePar}
                  </div>
                </div>
                <div className="flex justify-end">
                  <button
                    type="button"
                    onClick={() => setSeatToInspect(null)}
                    className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-semibold text-white dark:bg-blue-600"
                  >
                    Fermer
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
