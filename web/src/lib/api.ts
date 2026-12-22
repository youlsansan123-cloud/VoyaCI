import type {
  AgenceInfo,
  ApiEnvelope,
  Indisponibilite,
  NoeudSupervision,
  OccupationVol,
  Pilote,
  PlanDeVol,
  Reservation,
  ResultatPlanning,
  ResultatRecherche,
  SessionData,
  TableauDeBord,
  Vol,
} from "./types";
import { handleDemoRequest } from "./demoEngine";

const ENV_API = process.env.NEXT_PUBLIC_API_URL;
const BASE = ENV_API || "http://localhost:8080/api";

function shouldUseCloudDemo(): boolean {
  if (ENV_API) return false;
  if (typeof window === "undefined") return false;
  const host = window.location.hostname;
  return host !== "localhost" && host !== "127.0.0.1";
}

async function req<T>(
  path: string,
  options: { method?: string; token?: string; body?: unknown } = {}
): Promise<ApiEnvelope<T>> {
  if (shouldUseCloudDemo()) {
    return handleDemoRequest<T>(path, options);
  }
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
  };
  if (options.token) {
    headers["Authorization"] = `Bearer ${options.token}`;
  }
  try {
    const res = await fetch(`${BASE}${path}`, {
      method: options.method || "GET",
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
      cache: "no-store",
    });
    const json = (await res.json()) as ApiEnvelope<T>;
    return json;
  } catch {
    return {
      succes: false,
      message:
        "Impossible de joindre la passerelle Java (http://localhost:8080). Vérifiez que PasserelleHttp est démarrée.",
      donnees: null as unknown as T,
    };
  }
}

export const api = {
  agences: () => req<AgenceInfo[]>("/agences"),
  connexion: (agenceId: string, login: string, motDePasse: string) =>
    req<SessionData>("/connexion", {
      method: "POST",
      body: { agenceId, login, motDePasse },
    }),
  deconnexion: (token: string) =>
    req<null>("/deconnexion", { method: "POST", token }),

  tableauDeBord: (token: string) =>
    req<TableauDeBord>("/tableau-de-bord", { token }),
  vols: (token: string) => req<Vol[]>("/vols", { token }),
  occupationVol: (token: string, codeVol: string) =>
    req<OccupationVol>(`/vols/${encodeURIComponent(codeVol)}/occupation`, {
      token,
    }),
  chercherPlace: (
    token: string,
    codeVol: string,
    classe: string,
    preference: string
  ) =>
    req<ResultatRecherche>("/recherche", {
      method: "POST",
      token,
      body: { codeVol, classe, preference },
    }),

  reservations: (token: string) => req<Reservation[]>("/reservations", { token }),
  creerReservation: (token: string, data: Record<string, string>) =>
    req<Reservation>("/reservations", { method: "POST", token, body: data }),
  modifierReservation: (
    token: string,
    id: string,
    data: Record<string, string>
  ) =>
    req<Reservation>(`/reservations/${encodeURIComponent(id)}`, {
      method: "PUT",
      token,
      body: data,
    }),
  supprimerReservation: (token: string, id: string) =>
    req<null>(`/reservations/${encodeURIComponent(id)}`, {
      method: "DELETE",
      token,
    }),
  infosPassager: (
    token: string,
    codeVol: string,
    siege: string,
    login: string,
    motDePasse: string
  ) =>
    req<Reservation>("/passager", {
      method: "POST",
      token,
      body: { codeVol, siege, login, motDePasse },
    }),

  plans: (token: string) => req<PlanDeVol[]>("/plans", { token }),
  majPlan: (
    token: string,
    codeVol: string,
    data: {
      niveauVol?: number;
      commandant?: string;
      copilote?: string;
      remarques?: string;
    }
  ) =>
    req<PlanDeVol>(`/plans/${encodeURIComponent(codeVol)}`, {
      method: "PUT",
      token,
      body: data,
    }),
  accepterPlan: (token: string, codeVol: string) =>
    req<PlanDeVol>(`/plans/${encodeURIComponent(codeVol)}/accepter`, {
      method: "POST",
      token,
    }),

  pilotes: (token: string) => req<Pilote[]>("/pilotes", { token }),
  indisponibilites: (token: string) =>
    req<Indisponibilite[]>("/indisponibilites", { token }),
  ajouterIndisponibilite: (
    token: string,
    data: { matricule: string; debut: string; fin: string; motif: string }
  ) =>
    req<Indisponibilite>("/indisponibilites", {
      method: "POST",
      token,
      body: data,
    }),
  supprimerIndisponibilite: (token: string, id: string) =>
    req<null>(`/indisponibilites/${encodeURIComponent(id)}`, {
      method: "DELETE",
      token,
    }),
  optimiserPlanning: (token: string, consulterPartenaires: boolean) =>
    req<ResultatPlanning>("/planning/optimiser", {
      method: "POST",
      token,
      body: { consulterPartenaires },
    }),
  appliquerPlanning: (token: string) =>
    req<null>("/planning/appliquer", { method: "POST", token }),

  reseau: (token: string) => req<AgenceInfo[]>("/reseau", { token }),
  supervision: (token: string) =>
    req<NoeudSupervision[]>("/supervision", { token }),
  arreterAgence: (token: string, id: string) =>
    req<null>(`/supervision/${encodeURIComponent(id)}/arreter`, {
      method: "POST",
      token,
    }),
  demarrerAgence: (token: string, id: string) =>
    req<null>(`/supervision/${encodeURIComponent(id)}/demarrer`, {
      method: "POST",
      token,
    }),
};

export function formatFcfa(montant: number): string {
  return new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 0 }).format(
    montant
  ) + " FCFA";
}

export function formatDateHeure(iso: string | null | undefined): string {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString("fr-FR", {
    day: "2-digit",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function formatDuree(minutes: number): string {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return `${h}h${m.toString().padStart(2, "0")}`;
}
