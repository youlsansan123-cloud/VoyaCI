"use client";

import { useEffect, useState } from "react";
import {
  AlertCircle,
  Building2,
  CheckCircle2,
  Loader2,
  Lock,
  Plane,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  User,
  Wifi,
  WifiOff,
} from "lucide-react";
import { api } from "@/lib/api";
import type { AgenceInfo, SessionData } from "@/lib/types";

interface Props {
  onSuccess: (session: SessionData) => void;
}

const DEMO_ACCOUNTS = [
  {
    label: "Agent Plateau",
    sub: "Coordinatrice · Tous droits",
    agence: "PLT",
    login: "agent.plateau",
    mdp: "agent123",
    badge: "AGENT",
    color:
      "border-blue-200 bg-blue-50/70 hover:bg-blue-100/80 dark:border-blue-900/60 dark:bg-blue-950/40 dark:hover:bg-blue-900/50",
  },
  {
    label: "Agent Cocody",
    sub: "Agence partenaire · Relais",
    agence: "COC",
    login: "agent.cocody",
    mdp: "agent123",
    badge: "AGENT",
    color:
      "border-indigo-200 bg-indigo-50/70 hover:bg-indigo-100/80 dark:border-indigo-900/60 dark:bg-indigo-950/40 dark:hover:bg-indigo-900/50",
  },
  {
    label: "Client Yao",
    sub: "Réservations & cabine",
    agence: "PLT",
    login: "kouame.yao",
    mdp: "client123",
    badge: "CLIENT",
    color:
      "border-emerald-200 bg-emerald-50/70 hover:bg-emerald-100/80 dark:border-emerald-900/60 dark:bg-emerald-950/40 dark:hover:bg-emerald-900/50",
  },
  {
    label: "Cdt Koné",
    sub: "Plans de vol & acceptation",
    agence: "PLT",
    login: "pil.kone",
    mdp: "pilote123",
    badge: "PILOTE",
    color:
      "border-amber-200 bg-amber-50/70 hover:bg-amber-100/80 dark:border-amber-900/60 dark:bg-amber-950/40 dark:hover:bg-amber-900/50",
  },
];

export function LoginView({ onSuccess }: Props) {
  const [agences, setAgences] = useState<AgenceInfo[]>([
    { id: "PLT", nom: "Agence Plateau", port: 5001, enLigne: true, coordinatrice: true },
    { id: "COC", nom: "Agence Cocody", port: 5002, enLigne: true },
    { id: "YAM", nom: "Agence Yamoussoukro", port: 5003, enLigne: true },
  ]);
  const [agenceId, setAgenceId] = useState("PLT");
  const [login, setLogin] = useState("agent.plateau");
  const [motDePasse, setMotDePasse] = useState("agent123");
  const [loading, setLoading] = useState(false);
  const [checking, setChecking] = useState(true);
  const [gatewayOk, setGatewayOk] = useState(true);
  const [erreur, setErreur] = useState<string | null>(null);

  const chargerAgences = async () => {
    setChecking(true);
    const res = await api.agences();
    if (res.succes && Array.isArray(res.donnees)) {
      setAgences(res.donnees);
      setGatewayOk(true);
    } else {
      setGatewayOk(false);
    }
    setChecking(false);
  };

  useEffect(() => {
    chargerAgences();
  }, []);

  const soumettre = async (
    targetAgence = agenceId,
    targetLogin = login,
    targetMdp = motDePasse
  ) => {
    if (!targetLogin.trim() || !targetMdp) {
      setErreur("Veuillez saisir votre identifiant et votre mot de passe.");
      return;
    }
    setErreur(null);
    setLoading(true);
    const res = await api.connexion(targetAgence, targetLogin.trim(), targetMdp);
    setLoading(false);
    if (!res.succes) {
      setErreur(res.message || "Échec de connexion.");
      return;
    }
    onSuccess(res.donnees);
  };

  return (
    <div className="min-h-screen grid lg:grid-cols-12 bg-slate-50 dark:bg-slate-950">
      {/* Panneau gauche : marque & état temps réel du réseau distribué */}
      <div className="relative lg:col-span-5 xl:col-span-5 flex flex-col justify-between p-8 sm:p-12 bg-gradient-to-br from-slate-900 via-blue-950 to-slate-900 text-white overflow-hidden">
        <div className="pointer-events-none absolute -top-24 -right-24 h-72 w-72 rounded-full bg-blue-500/20 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 -left-24 h-72 w-72 rounded-full bg-orange-500/15 blur-3xl" />

        <div className="relative z-10">
          <div className="inline-flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-blue-500 to-indigo-600 shadow-lg shadow-blue-500/30">
              <Plane className="h-6 w-6 text-white -rotate-45" />
            </div>
            <div>
              <h1 className="text-2xl font-bold tracking-tight">VoyaCI</h1>
              <p className="text-xs text-blue-200/80">
                Réseau distribué · Aéroport ABJ
              </p>
            </div>
          </div>

          <div className="mt-10 space-y-4">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white/10 px-3 py-1 text-xs font-medium text-blue-200 ring-1 ring-white/15">
              <Sparkles className="h-3.5 w-3.5 text-orange-400" />
              Architecture Java TCP + Next.js
            </span>
            <h2 className="text-3xl sm:text-4xl font-bold leading-tight tracking-tight">
              Gestion d&apos;agences de voyages{" "}
              <span className="text-transparent bg-clip-text bg-gradient-to-r from-blue-300 to-orange-300">
                distribuée
              </span>
            </h2>
            <p className="text-sm sm:text-base text-slate-300 leading-relaxed max-w-md">
              Réservations temps réel partitionnées sans verrou distribué,
              plans de cabine interactifs, optimisation d&apos;équipages par
              backtracking et tolérance aux pannes.
            </p>
          </div>
        </div>

        {/* État des 3 nœuds */}
        <div className="relative z-10 mt-10 space-y-3">
          <div className="flex items-center justify-between text-xs uppercase tracking-wider text-slate-400">
            <span>Nœuds du réseau (TCP)</span>
            <button
              type="button"
              onClick={chargerAgences}
              className="inline-flex items-center gap-1 text-blue-300 hover:text-white transition"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${checking ? "animate-spin" : ""}`} />
              Actualiser
            </button>
          </div>

          <div className="grid gap-2.5">
            {agences.map((a) => (
              <div
                key={a.id}
                className="flex items-center justify-between rounded-xl bg-white/5 px-4 py-3 ring-1 ring-white/10 backdrop-blur"
              >
                <div className="flex items-center gap-3">
                  <span
                    className={`h-2.5 w-2.5 rounded-full ${
                      gatewayOk && a.enLigne
                        ? "bg-emerald-400 shadow-[0_0_8px_rgba(52,211,153,0.8)]"
                        : "bg-rose-400"
                    }`}
                  />
                  <div>
                    <div className="text-sm font-medium flex items-center gap-2">
                      {a.nom}
                      {a.coordinatrice && (
                        <span className="rounded bg-blue-500/20 px-1.5 py-0.5 text-[10px] font-semibold text-blue-200">
                          COORDINATRICE
                        </span>
                      )}
                    </div>
                    <div className="text-xs text-slate-400">
                      {a.id} · localhost:{a.port}
                    </div>
                  </div>
                </div>
                {gatewayOk && a.enLigne ? (
                  <Wifi className="h-4 w-4 text-emerald-400" />
                ) : (
                  <WifiOff className="h-4 w-4 text-rose-400" />
                )}
              </div>
            ))}
          </div>

          {!gatewayOk && (
            <div className="rounded-xl bg-rose-500/15 border border-rose-400/30 p-3 text-xs text-rose-200 flex items-start gap-2">
              <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
              <span>
                Passerelle Java hors ligne sur <code className="font-mono">localhost:8080</code>.
                Lancez <code className="font-mono">lancer-web.bat</code> pour démarrer les 3 agences.
              </span>
            </div>
          )}
        </div>
      </div>

      {/* Panneau droit : formulaire + accès rapide démo */}
      <div className="lg:col-span-7 xl:col-span-7 flex items-center justify-center p-6 sm:p-12">
        <div className="w-full max-w-lg space-y-7">
          <div>
            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
              Connexion à l&apos;espace agence
            </h2>
            <p className="mt-1.5 text-sm text-slate-500 dark:text-slate-400">
              Choisissez votre agence de rattachement ou testez un profil en 1 clic.
            </p>
          </div>

          {/* Sélecteur visuel d'agence */}
          <div className="space-y-2">
            <label className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
              Agence de connexion
            </label>
            <div className="grid grid-cols-3 gap-2.5">
              {agences.map((a) => {
                const selected = agenceId === a.id;
                return (
                  <button
                    key={a.id}
                    type="button"
                    onClick={() => setAgenceId(a.id)}
                    className={`rounded-xl border p-3 text-left transition ${
                      selected
                        ? "border-blue-600 bg-blue-50/80 ring-2 ring-blue-600/20 dark:border-blue-500 dark:bg-blue-950/50"
                        : "border-slate-200 bg-white hover:border-slate-300 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-slate-700"
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-blue-600 dark:text-blue-400">
                        {a.id}
                      </span>
                      <Building2 className="h-3.5 w-3.5 text-slate-400" />
                    </div>
                    <div className="mt-1 text-xs font-medium text-slate-800 dark:text-slate-200 truncate">
                      {a.nom.replace("Agence ", "")}
                    </div>
                    <div className="text-[11px] text-slate-400">:{a.port}</div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Formulaire */}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              soumettre();
            }}
            className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900"
          >
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5">
                Identifiant
              </label>
              <div className="relative">
                <User className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
                <input
                  type="text"
                  value={login}
                  onChange={(e) => setLogin(e.target.value)}
                  placeholder="ex. agent.plateau"
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 pl-10 pr-4 py-2.5 text-sm outline-none focus:border-blue-500 focus:bg-white focus:ring-4 focus:ring-blue-500/10 dark:border-slate-700 dark:bg-slate-950 dark:focus:bg-slate-900 transition"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5">
                Mot de passe
              </label>
              <div className="relative">
                <Lock className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
                <input
                  type="password"
                  value={motDePasse}
                  onChange={(e) => setMotDePasse(e.target.value)}
                  placeholder="••••••••"
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 pl-10 pr-4 py-2.5 text-sm outline-none focus:border-blue-500 focus:bg-white focus:ring-4 focus:ring-blue-500/10 dark:border-slate-700 dark:bg-slate-950 dark:focus:bg-slate-900 transition"
                />
              </div>
            </div>

            {erreur && (
              <div className="flex items-start gap-2 rounded-xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs text-rose-700 dark:bg-rose-950/40 dark:border-rose-900 dark:text-rose-300">
                <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
                <span>{erreur}</span>
              </div>
            )}

            <button
              type="submit"
              disabled={loading}
              className="w-full inline-flex items-center justify-center gap-2 rounded-xl bg-blue-600 px-4 py-3 text-sm font-semibold text-white shadow-sm shadow-blue-600/25 hover:bg-blue-700 disabled:opacity-60 transition"
            >
              {loading ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  Authentification sur {agenceId}…
                </>
              ) : (
                <>
                  <ShieldCheck className="h-4 w-4" />
                  Se connecter
                </>
              )}
            </button>
          </form>

          {/* Accès rapide démo 1-clic */}
          <div className="space-y-2.5">
            <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
              <CheckCircle2 className="h-3.5 w-3.5 text-emerald-500" />
              Connexion rapide (comptes de démonstration)
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {DEMO_ACCOUNTS.map((d) => (
                <button
                  key={d.login}
                  type="button"
                  disabled={loading}
                  onClick={() => {
                    setAgenceId(d.agence);
                    setLogin(d.login);
                    setMotDePasse(d.mdp);
                    soumettre(d.agence, d.login, d.mdp);
                  }}
                  className={`flex items-center justify-between rounded-xl border px-3.5 py-2.5 text-left transition ${d.color}`}
                >
                  <div>
                    <div className="text-xs font-semibold text-slate-900 dark:text-slate-100">
                      {d.label}
                    </div>
                    <div className="text-[11px] text-slate-500 dark:text-slate-400">
                      {d.sub}
                    </div>
                  </div>
                  <span className="rounded-md bg-white/80 dark:bg-slate-900/80 px-2 py-0.5 text-[10px] font-bold text-slate-700 dark:text-slate-300 ring-1 ring-slate-200/80 dark:ring-slate-700">
                    {d.badge}
                  </span>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
