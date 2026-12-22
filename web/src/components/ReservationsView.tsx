"use client";

import { useEffect, useMemo, useState } from "react";
import {
  CheckCircle2,
  Edit3,
  Loader2,
  RefreshCw,
  Search,
  Trash2,
  X,
} from "lucide-react";
import { api, formatDateHeure, formatFcfa } from "@/lib/api";
import type { Reservation, SessionData } from "@/lib/types";

interface Props {
  session: SessionData;
  onNotify: (type: "success" | "error" | "info", text: string) => void;
}

export function ReservationsView({ session, onNotify }: Props) {
  const [items, setItems] = useState<Reservation[]>([]);
  const [loading, setLoading] = useState(true);
  const [filtre, setFiltre] = useState("");
  const [editing, setEditing] = useState<Reservation | null>(null);
  const [saving, setSaving] = useState(false);

  const charger = async () => {
    setLoading(true);
    const res = await api.reservations(session.token);
    if (res.succes) setItems(res.donnees);
    else onNotify("error", res.message);
    setLoading(false);
  };

  useEffect(() => {
    charger();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [session.token]);

  const filtres = useMemo(() => {
    const q = filtre.trim().toLowerCase();
    if (!q) return items;
    return items.filter(
      (r) =>
        r.id.toLowerCase().includes(q) ||
        r.codeVol.toLowerCase().includes(q) ||
        r.siege.toLowerCase().includes(q) ||
        r.nomPassager.toLowerCase().includes(q) ||
        r.agence.toLowerCase().includes(q)
    );
  }, [items, filtre]);

  const sauvegarder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    setSaving(true);
    const res = await api.modifierReservation(session.token, editing.id, {
      codeVol: editing.codeVol,
      siege: editing.siege,
      nom: editing.nom,
      prenom: editing.prenom,
      passeport: editing.passeport,
      nationalite: editing.nationalite,
      email: editing.email,
      telephone: editing.telephone,
    });
    setSaving(false);
    if (res.succes) {
      onNotify("success", res.message);
      setEditing(null);
      charger();
    } else {
      onNotify("error", res.message);
    }
  };

  const supprimer = async (r: Reservation) => {
    if (
      !window.confirm(
        `Supprimer la réservation ${r.id} (vol ${r.codeVol}, siège ${r.siege}) ?`
      )
    ) {
      return;
    }
    const res = await api.supprimerReservation(session.token, r.id);
    if (res.succes) {
      onNotify("success", res.message);
      charger();
    } else {
      onNotify("error", res.message);
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="relative flex-1 min-w-[220px] max-w-md">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={filtre}
            onChange={(e) => setFiltre(e.target.value)}
            placeholder="Rechercher par référence, passager, vol, siège…"
            className="w-full rounded-xl border border-slate-200 bg-white pl-10 pr-4 py-2.5 text-sm outline-none focus:border-blue-500 dark:border-slate-800 dark:bg-slate-900"
          />
        </div>
        <button
          type="button"
          onClick={charger}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-200"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
          Actualiser ({filtres.length})
        </button>
      </div>

      {loading && items.length === 0 ? (
        <div className="flex items-center justify-center py-20 text-slate-500 gap-2">
          <Loader2 className="h-5 w-5 animate-spin text-blue-600" />
          Chargement des réservations…
        </div>
      ) : filtres.length === 0 ? (
        <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center text-sm text-slate-500 dark:border-slate-800 dark:bg-slate-900">
          Aucune réservation trouvée.
        </div>
      ) : (
        <div className="rounded-2xl border border-slate-200/80 bg-white shadow-sm overflow-hidden dark:border-slate-800 dark:bg-slate-900">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs sm:text-sm">
              <thead className="bg-slate-50 text-[11px] uppercase tracking-wider text-slate-500 dark:bg-slate-950/60 dark:text-slate-400">
                <tr>
                  <th className="px-4 py-3">Référence</th>
                  <th className="px-4 py-3">Vol / Siège</th>
                  <th className="px-4 py-3">Passager</th>
                  <th className="px-4 py-3 hidden md:table-cell">Classe / Prix</th>
                  <th className="px-4 py-3 hidden lg:table-cell">Agence / Date</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {filtres.slice(0, 100).map((r) => (
                  <tr
                    key={r.id}
                    className="hover:bg-slate-50/70 dark:hover:bg-slate-800/40 transition"
                  >
                    <td className="px-4 py-3 font-mono font-semibold text-blue-700 dark:text-blue-400 whitespace-nowrap">
                      {r.id}
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className="font-semibold text-slate-900 dark:text-white">
                        {r.codeVol}
                      </span>{" "}
                      <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs dark:bg-slate-800">
                        {r.siege}
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <div className="font-medium text-slate-900 dark:text-white">
                        {r.nomPassager}
                      </div>
                      <div className="text-[11px] text-slate-400">{r.email}</div>
                    </td>
                    <td className="px-4 py-3 hidden md:table-cell whitespace-nowrap">
                      <div className="text-slate-700 dark:text-slate-200 font-medium">
                        {formatFcfa(r.prix)}
                      </div>
                      <div className="text-[11px] text-slate-400">{r.classe}</div>
                    </td>
                    <td className="px-4 py-3 hidden lg:table-cell whitespace-nowrap">
                      <span className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-700 dark:bg-slate-800 dark:text-slate-300">
                        {r.agence}
                      </span>
                      <div className="text-[11px] text-slate-400 mt-0.5">
                        {formatDateHeure(r.dateCreation)}
                      </div>
                    </td>
                    <td className="px-4 py-3 text-right whitespace-nowrap">
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => setEditing({ ...r })}
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:border-blue-500 hover:text-blue-600 dark:border-slate-700 dark:text-slate-300"
                          title="Modifier"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => supprimer(r)}
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:border-rose-500 hover:text-rose-600 dark:border-slate-700 dark:text-slate-300"
                          title="Supprimer"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {filtres.length > 100 && (
            <div className="border-t border-slate-100 px-4 py-2.5 text-xs text-slate-400 dark:border-slate-800">
              Affichage des 100 premières réservations sur {filtres.length}. Affinez votre recherche pour filtrer.
            </div>
          )}
        </div>
      )}

      {/* Modal modification */}
      {editing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-slate-800 dark:bg-slate-900">
            <div className="flex items-center justify-between mb-4">
              <div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white">
                  Modifier {editing.id}
                </h3>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Vol {editing.codeVol} · Agence {editing.agence}
                  {editing.agence !== session.agence.id && " (relais automatique)"}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setEditing(null)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <form onSubmit={sauvegarder} className="space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  placeholder="Nom"
                  value={editing.nom}
                  onChange={(e) => setEditing({ ...editing, nom: e.target.value })}
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
                <input
                  required
                  placeholder="Prénom"
                  value={editing.prenom}
                  onChange={(e) =>
                    setEditing({ ...editing, prenom: e.target.value })
                  }
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  placeholder="Siège"
                  value={editing.siege}
                  onChange={(e) =>
                    setEditing({ ...editing, siege: e.target.value.toUpperCase() })
                  }
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm font-mono dark:border-slate-700 dark:bg-slate-950"
                />
                <input
                  required
                  placeholder="Passeport"
                  value={editing.passeport}
                  onChange={(e) =>
                    setEditing({ ...editing, passeport: e.target.value })
                  }
                  className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
                />
              </div>
              <input
                required
                type="email"
                placeholder="E-mail"
                value={editing.email}
                onChange={(e) =>
                  setEditing({ ...editing, email: e.target.value })
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
              />
              <input
                placeholder="Téléphone"
                value={editing.telephone}
                onChange={(e) =>
                  setEditing({ ...editing, telephone: e.target.value })
                }
                className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-950"
              />
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setEditing(null)}
                  className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-600 dark:border-slate-700 dark:text-slate-300"
                >
                  Annuler
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700"
                >
                  {saving ? (
                    <Loader2 className="h-3.5 w-3.5 animate-spin" />
                  ) : (
                    <CheckCircle2 className="h-3.5 w-3.5" />
                  )}
                  Enregistrer
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
