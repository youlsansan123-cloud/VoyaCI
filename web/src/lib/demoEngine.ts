import type {
  Affectation,
  AgenceInfo,
  ApiEnvelope,
  ConfigurationCabine,
  Indisponibilite,
  NoeudSupervision,
  OccupationSiege,
  OccupationVol,
  Pilote,
  PlanDeVol,
  Reservation,
  ResultatPlanning,
  ResultatRecherche,
  SessionData,
  TableauDeBord,
  Utilisateur,
  Vol,
} from "./types";

const CONFIGS: Record<string, ConfigurationCabine> = {
  A320neo: {
    typeAvion: "A320neo",
    rangsAffaires: 3,
    rangsEco: 24,
    totalRangs: 27,
    dispositionAffaires: "AB-CD",
    dispositionEco: "ABC-DEF",
    nombreSieges: 156,
    vitesseCroisiereKmh: 840,
    consommationKgH: 2400,
  },
  "A330-300": {
    typeAvion: "A330-300",
    rangsAffaires: 4,
    rangsEco: 26,
    totalRangs: 30,
    dispositionAffaires: "AB-CD-EF",
    dispositionEco: "AB-CDEF-GH",
    nombreSieges: 232,
    vitesseCroisiereKmh: 870,
    consommationKgH: 5600,
  },
  "B737-800": {
    typeAvion: "B737-800",
    rangsAffaires: 3,
    rangsEco: 25,
    totalRangs: 28,
    dispositionAffaires: "AB-CD",
    dispositionEco: "ABC-DEF",
    nombreSieges: 162,
    vitesseCroisiereKmh: 842,
    consommationKgH: 2550,
  },
};

const USERS: Record<string, { mdp: string; user: Utilisateur }> = {
  "agent.plateau": {
    mdp: "agent123",
    user: {
      login: "agent.plateau",
      nomComplet: "Aya KOUASSI",
      role: "AGENT",
      roleLibelle: "Personnel de l'agence",
      agence: "PLT",
      matriculePilote: null,
      email: "aya.kouassi@voyaci.ci",
    },
  },
  "agent.cocody": {
    mdp: "agent123",
    user: {
      login: "agent.cocody",
      nomComplet: "Moussa TRAORÉ",
      role: "AGENT",
      roleLibelle: "Personnel de l'agence",
      agence: "COC",
      matriculePilote: null,
      email: "moussa.traore@voyaci.ci",
    },
  },
  "agent.yamoussoukro": {
    mdp: "agent123",
    user: {
      login: "agent.yamoussoukro",
      nomComplet: "Clarisse N'GUESSAN",
      role: "AGENT",
      roleLibelle: "Personnel de l'agence",
      agence: "YAM",
      matriculePilote: null,
      email: "clarisse.nguessan@voyaci.ci",
    },
  },
  "kouame.yao": {
    mdp: "client123",
    user: {
      login: "kouame.yao",
      nomComplet: "Kouamé YAO",
      role: "CLIENT",
      roleLibelle: "Client de l'agence",
      agence: null,
      matriculePilote: null,
      email: "kouame.yao@mail.ci",
    },
  },
  "awa.diallo": {
    mdp: "client123",
    user: {
      login: "awa.diallo",
      nomComplet: "Awa DIALLO",
      role: "CLIENT",
      roleLibelle: "Client de l'agence",
      agence: null,
      matriculePilote: null,
      email: "awa.diallo@mail.ci",
    },
  },
  "pil.kone": {
    mdp: "pilote123",
    user: {
      login: "pil.kone",
      nomComplet: "Cdt Ibrahim KONÉ",
      role: "PILOTE",
      roleLibelle: "Pilote (CDB)",
      agence: "PLT",
      matriculePilote: "P001",
      email: "ibrahim.kone@voyaci.ci",
    },
  },
};

const PILOTES: Pilote[] = [
  { matricule: "P001", nom: "KONÉ", prenom: "Ibrahim", nomComplet: "Ibrahim KONÉ", grade: "CDB", qualifications: ["A320neo", "A330-300"], heuresVolTotal: 4820 },
  { matricule: "P002", nom: "ASSI", prenom: "Koffi", nomComplet: "Koffi ASSI", grade: "CDB", qualifications: ["A320neo", "A330-300"], heuresVolTotal: 4210 },
  { matricule: "P003", nom: "BAMBA", prenom: "Fatou", nomComplet: "Fatou BAMBA", grade: "OPL", qualifications: ["A320neo", "B737-800"], heuresVolTotal: 2150 },
  { matricule: "P004", nom: "DIBY", prenom: "Jean-Marc", nomComplet: "Jean-Marc DIBY", grade: "OPL", qualifications: ["A320neo", "A330-300"], heuresVolTotal: 1890 },
  { matricule: "P005", nom: "OUATTARA", prenom: "Aminata", nomComplet: "Aminata OUATTARA", grade: "CDB", qualifications: ["A320neo", "B737-800"], heuresVolTotal: 5120 },
  { matricule: "P006", nom: "YAO", prenom: "Didier", nomComplet: "Didier YAO", grade: "OPL", qualifications: ["A320neo", "B737-800"], heuresVolTotal: 2430 },
  { matricule: "P007", nom: "COULIBALY", prenom: "Salimata", nomComplet: "Salimata COULIBALY", grade: "OPL", qualifications: ["A320neo", "A330-300"], heuresVolTotal: 1960 },
  { matricule: "P008", nom: "KOUADIO", prenom: "Hervé", nomComplet: "Hervé KOUADIO", grade: "CDB", qualifications: ["B737-800", "A320neo"], heuresVolTotal: 3980 },
  { matricule: "P009", nom: "TANOH", prenom: "Estelle", nomComplet: "Estelle TANOH", grade: "OPL", qualifications: ["A330-300", "A320neo"], heuresVolTotal: 2310 },
  { matricule: "P010", nom: "KONAN", prenom: "Serge", nomComplet: "Serge KONAN", grade: "OPL", qualifications: ["B737-800", "A320neo"], heuresVolTotal: 1740 },
];

const VOLS_INIT: Vol[] = [
  { code: "VC501", origine: "ABJ", destination: "CDG", libelleTrajet: "Abidjan (ABJ) → Paris-CDG (CDG)", depart: "2026-12-14T08:00:00", arrivee: "2026-12-14T14:20:00", dureeMinutes: 380, typeAvion: "A320neo", prixEco: 345000, prixAffaires: 920000, statut: "PROGRAMME", placesTotales: 156, placesOccupees: 18 },
  { code: "VC703", origine: "ABJ", destination: "DKR", libelleTrajet: "Abidjan (ABJ) → Dakar (DKR)", depart: "2026-12-14T09:45:00", arrivee: "2026-12-14T12:35:00", dureeMinutes: 170, typeAvion: "B737-800", prixEco: 185000, prixAffaires: 460000, statut: "PROGRAMME", placesTotales: 162, placesOccupees: 14 },
  { code: "VC311", origine: "ABJ", destination: "CMN", libelleTrajet: "Abidjan (ABJ) → Casablanca (CMN)", depart: "2026-12-14T23:30:00", arrivee: "2026-12-15T04:15:00", dureeMinutes: 285, typeAvion: "A330-300", prixEco: 290000, prixAffaires: 780000, statut: "PROGRAMME", placesTotales: 232, placesOccupees: 22 },
  { code: "VC521", origine: "ABJ", destination: "ACC", libelleTrajet: "Abidjan (ABJ) → Accra (ACC)", depart: "2026-12-15T08:30:00", arrivee: "2026-12-15T09:35:00", dureeMinutes: 65, typeAvion: "A320neo", prixEco: 95000, prixAffaires: 240000, statut: "PROGRAMME", placesTotales: 156, placesOccupees: 12 },
  { code: "VC405", origine: "ABJ", destination: "LOS", libelleTrajet: "Abidjan (ABJ) → Lagos (LOS)", depart: "2026-12-15T12:00:00", arrivee: "2026-12-15T13:35:00", dureeMinutes: 95, typeAvion: "A320neo", prixEco: 115000, prixAffaires: 295000, statut: "PROGRAMME", placesTotales: 156, placesOccupees: 15 },
  { code: "VC601", origine: "ABJ", destination: "DLA", libelleTrajet: "Abidjan (ABJ) → Douala (DLA)", depart: "2026-12-15T15:30:00", arrivee: "2026-12-15T18:10:00", dureeMinutes: 160, typeAvion: "A320neo", prixEco: 175000, prixAffaires: 430000, statut: "PROGRAMME", placesTotales: 156, placesOccupees: 11 },
  { code: "VC209", origine: "ABJ", destination: "BKO", libelleTrajet: "Abidjan (ABJ) → Bamako (BKO)", depart: "2026-12-16T11:00:00", arrivee: "2026-12-16T12:50:00", dureeMinutes: 110, typeAvion: "A320neo", prixEco: 125000, prixAffaires: 310000, statut: "PROGRAMME", placesTotales: 156, placesOccupees: 9 },
  { code: "VC812", origine: "ABJ", destination: "OUA", libelleTrajet: "Abidjan (ABJ) → Ouagadougou (OUA)", depart: "2026-12-16T14:20:00", arrivee: "2026-12-16T16:00:00", dureeMinutes: 100, typeAvion: "B737-800", prixEco: 120000, prixAffaires: 300000, statut: "PROGRAMME", placesTotales: 162, placesOccupees: 10 },
];

function buildSeatsForVol(vol: Vol): Array<{ siege: string; classe: string; agence: string }> {
  const cfg = CONFIGS[vol.typeAvion] || CONFIGS.A320neo;
  const affCols = cfg.dispositionAffaires.replace(/-/g, "").split("");
  const ecoCols = cfg.dispositionEco.replace(/-/g, "").split("");
  const seats: Array<{ siege: string; classe: string; agence: string }> = [];
  const total = cfg.totalRangs;
  for (let r = 1; r <= total; r++) {
    const isAff = r <= cfg.rangsAffaires;
    const cols = isAff ? affCols : ecoCols;
    const agence = r <= Math.ceil(total / 3) ? "PLT" : r <= Math.ceil((2 * total) / 3) ? "COC" : "YAM";
    for (const c of cols) {
      seats.push({ siege: `${r}${c}`, classe: isAff ? "Affaires" : "Économique", agence });
    }
  }
  return seats;
}

class DemoState {
  agences: AgenceInfo[] = [
    { id: "PLT", nom: "Agence Plateau", port: 5001, enLigne: true, coordinatrice: true, latenceMs: 2 },
    { id: "COC", nom: "Agence Cocody", port: 5002, enLigne: true, latenceMs: 5 },
    { id: "YAM", nom: "Agence Yamoussoukro", port: 5003, enLigne: true, latenceMs: 8 },
  ];

  reqCounts: Record<string, number> = { PLT: 48, COC: 34, YAM: 29 };
  logs: Record<string, string[]> = {
    PLT: [
      "[DEMO] [PLT] INFO  Agence Plateau à l'écoute sur le port 5001 — coordinatrice",
      "[DEMO] [PLT] INFO  Persistance : Mode Démo Cloud (simulation 3 nœuds TCP)",
      "[DEMO] [PLT] INFO  Agences COC et YAM synchronisées",
    ],
    COC: [
      "[DEMO] [COC] INFO  Agence Cocody à l'écoute sur le port 5002",
      "[DEMO] [COC] INFO  Relais TCP actif vers PLT et YAM",
    ],
    YAM: [
      "[DEMO] [YAM] INFO  Agence Yamoussoukro à l'écoute sur le port 5003",
      "[DEMO] [YAM] INFO  Relais TCP actif vers PLT et COC",
    ],
  };

  reservations: Reservation[] = [
    { id: "R-PLT-0101", codeVol: "VC501", siege: "1A", nom: "KOUASSI", prenom: "Jean", nomPassager: "Jean KOUASSI", passeport: "CI204918", nationalite: "Ivoirienne", email: "j.kouassi@mail.ci", telephone: "+225 07 11 22 33", classe: "Affaires", prix: 920000, dateCreation: "2026-12-10T09:12:00", dateModification: "2026-12-10T09:12:00", agence: "PLT", creePar: "agent.plateau", statut: "CONFIRMEE" },
    { id: "R-PLT-0102", codeVol: "VC501", siege: "2B", nom: "YAO", prenom: "Kouamé", nomPassager: "Kouamé YAO", passeport: "CI883412", nationalite: "Ivoirienne", email: "kouame.yao@mail.ci", telephone: "+225 07 44 55 66", classe: "Affaires", prix: 920000, dateCreation: "2026-12-10T10:30:00", dateModification: "2026-12-10T10:30:00", agence: "PLT", creePar: "kouame.yao", statut: "CONFIRMEE" },
    { id: "R-COC-0201", codeVol: "VC501", siege: "12C", nom: "DIALLO", prenom: "Awa", nomPassager: "Awa DIALLO", passeport: "CI552901", nationalite: "Ivoirienne", email: "awa.diallo@mail.ci", telephone: "+225 05 22 11 99", classe: "Économique", prix: 345000, dateCreation: "2026-12-11T14:20:00", dateModification: "2026-12-11T14:20:00", agence: "COC", creePar: "awa.diallo", statut: "CONFIRMEE" },
    { id: "R-YAM-0301", codeVol: "VC501", siege: "21A", nom: "KONAN", prenom: "Paul", nomPassager: "Paul KONAN", passeport: "CI774310", nationalite: "Ivoirienne", email: "p.konan@mail.ci", telephone: "+225 01 33 44 55", classe: "Économique", prix: 345000, dateCreation: "2026-12-11T16:45:00", dateModification: "2026-12-11T16:45:00", agence: "YAM", creePar: "agent.yamoussoukro", statut: "CONFIRMEE" },
    { id: "R-PLT-0103", codeVol: "VC703", siege: "1C", nom: "TOURE", prenom: "Mariam", nomPassager: "Mariam TOURE", passeport: "CI991204", nationalite: "Ivoirienne", email: "m.toure@mail.ci", telephone: "+225 07 88 99 00", classe: "Affaires", prix: 460000, dateCreation: "2026-12-12T08:15:00", dateModification: "2026-12-12T08:15:00", agence: "PLT", creePar: "agent.plateau", statut: "CONFIRMEE" },
    { id: "R-COC-0202", codeVol: "VC311", siege: "11D", nom: "N'DIAYE", prenom: "Mamadou", nomPassager: "Mamadou N'DIAYE", passeport: "SN401928", nationalite: "Sénégalaise", email: "m.ndiaye@mail.sn", telephone: "+221 77 123 45 67", classe: "Économique", prix: 290000, dateCreation: "2026-12-12T11:05:00", dateModification: "2026-12-12T11:05:00", agence: "COC", creePar: "agent.cocody", statut: "CONFIRMEE" },
  ];

  indispos: Indisponibilite[] = [
    { id: "IND-1", matricule: "P003", debut: "2026-12-15", fin: "2026-12-16", motif: "Congé annuel", agence: "PLT" },
    { id: "IND-2", matricule: "P006", debut: "2026-12-14", fin: "2026-12-14", motif: "Visite médicale", agence: "COC" },
    { id: "IND-3", matricule: "P009", debut: "2026-12-15", fin: "2026-12-15", motif: "Simulateur A330", agence: "YAM" },
  ];

  plans: PlanDeVol[] = VOLS_INIT.map((v, idx) => ({
    codeVol: v.code,
    commandant: idx % 2 === 0 ? "P001" : "P002",
    copilote: idx % 2 === 0 ? "P004" : "P007",
    route: [
      { nom: v.origine, latitude: 5.26, longitude: -3.93, aeroport: true },
      { nom: "WPT-1", latitude: 12.4, longitude: -4.2, aeroport: false },
      { nom: v.destination, latitude: 18.5, longitude: -2.1, aeroport: true },
    ],
    niveauVol: 350,
    distanceKm: Math.round((v.dureeMinutes / 60) * 820),
    dureeMinutes: v.dureeMinutes,
    carburantKg: Math.round((v.dureeMinutes / 60) * 2500),
    statut: idx < 3 ? "ACCEPTE" : "PROPOSE",
    remarques: "Plan généré par l'agence coordinatrice (PLT).",
    dateMaj: "2026-12-13T10:00:00",
  }));

  sessions = new Map<string, SessionData>();
  dernierPlanning: ResultatPlanning | null = null;
  seq = 400;

  log(agenceId: string, msg: string) {
    const now = new Date().toTimeString().slice(0, 8);
    this.logs[agenceId] = [...(this.logs[agenceId] || []), `[${now}] [${agenceId}] ${msg}`].slice(-40);
  }

  getSession(token?: string): SessionData | null {
    if (!token) return null;
    if (this.sessions.has(token)) return this.sessions.get(token)!;
    // Restore seamlessly after page refresh in demo mode
    const saved = typeof window !== "undefined" ? sessionStorage.getItem("voyaci-session") : null;
    if (saved) {
      try {
        const parsed = JSON.parse(saved) as SessionData;
        if (parsed.token === token) {
          this.sessions.set(token, parsed);
          return parsed;
        }
      } catch {
        // ignore
      }
    }
    return null;
  }

  isOnline(id: string) {
    return this.agences.find((a) => a.id === id)?.enLigne ?? false;
  }
}

const state = new DemoState();

function ok<T>(donnees: T, message = "OK"): ApiEnvelope<T> {
  return { succes: true, message, donnees };
}
function fail<T>(message: string): ApiEnvelope<T> {
  return { succes: false, message, donnees: null as unknown as T };
}

export async function handleDemoRequest<T>(
  path: string,
  options: { method?: string; token?: string; body?: unknown } = {}
): Promise<ApiEnvelope<T>> {
  await new Promise((r) => setTimeout(r, 90));
  const method = (options.method || "GET").toUpperCase();
  const body = (options.body || {}) as Record<string, string>;

  if (method === "GET" && path === "/agences") {
    return ok(state.agences.map((a) => ({ ...a })) as unknown as T);
  }

  if (method === "POST" && path === "/connexion") {
    const entry = USERS[body.login];
    if (!entry || entry.mdp !== body.motDePasse) {
      return fail("Authentification échouée : identifiant ou mot de passe incorrect.");
    }
    const ag = state.agences.find((a) => a.id === body.agenceId) || state.agences[0];
    if (!ag.enLigne) {
      return fail(`L'agence ${ag.nom} est actuellement hors ligne.`);
    }
    const token = `demo-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
    const session: SessionData = {
      token,
      utilisateur: entry.user,
      agence: { ...ag },
      coordinatrice: "PLT",
      reseau: state.agences.map((a) => ({ ...a })),
    };
    state.sessions.set(token, session);
    state.reqCounts[ag.id] = (state.reqCounts[ag.id] || 0) + 1;
    state.log(ag.id, `INFO  Connexion de ${entry.user.login} (${entry.user.role})`);
    return ok(session as unknown as T, `Bienvenue ${entry.user.nomComplet}`);
  }

  const session = state.getSession(options.token);
  if (!session) {
    return fail("Session expirée : veuillez vous reconnecter.");
  }
  state.reqCounts[session.agence.id] = (state.reqCounts[session.agence.id] || 0) + 1;

  if (method === "POST" && path === "/deconnexion") {
    state.sessions.delete(session.token);
    return ok(null as unknown as T, "Déconnecté");
  }

  if (method === "GET" && path === "/tableau-de-bord") {
    const locales = state.reservations.filter((r) => r.agence === session.agence.id);
    const taux: Record<string, number> = {};
    let placesTotales = 0;
    let placesOccupees = 0;
    for (const v of VOLS_INIT) {
      const count = state.reservations.filter((r) => r.codeVol === v.code).length + v.placesOccupees;
      placesTotales += v.placesTotales;
      placesOccupees += count;
      taux[v.code] = Math.round((count / v.placesTotales) * 100);
    }
    const tdb: TableauDeBord = {
      nbVols: VOLS_INIT.length,
      nbReservationsLocales: locales.length,
      nbReservationsReseau: state.reservations.length,
      placesTotales,
      placesOccupees,
      chiffreAffairesLocal: locales.reduce((s, r) => s + r.prix, 0),
      agencesEnLigne: state.agences.filter((a) => a.enLigne).length,
      agencesTotal: state.agences.length,
      plansAcceptes: state.plans.filter((p) => p.statut === "ACCEPTE").length,
      plansTotal: state.plans.length,
      tauxRemplissageParVol: taux,
      dernieresOperations: [
        `Connexion active sur ${session.agence.nom} (Mode Démo Cloud)`,
        ...state.reservations.slice(-4).reverse().map((r) => `Réservation ${r.id} — ${r.codeVol} siège ${r.siege} (${r.agence})`),
      ],
    };
    return ok(tdb as unknown as T);
  }

  if (method === "GET" && path === "/vols") {
    const vols = VOLS_INIT.map((v) => ({
      ...v,
      placesOccupees: v.placesOccupees + state.reservations.filter((r) => r.codeVol === v.code).length,
    }));
    return ok(vols as unknown as T);
  }

  if (method === "GET" && path.startsWith("/vols/") && path.endsWith("/occupation")) {
    const codeVol = decodeURIComponent(path.slice(6, -11));
    const vol = VOLS_INIT.find((v) => v.code === codeVol) || VOLS_INIT[0];
    const cfg = CONFIGS[vol.typeAvion] || CONFIGS.A320neo;
    const rawSeats = buildSeatsForVol(vol);
    const resMap = new Map(
      state.reservations.filter((r) => r.codeVol === vol.code).map((r) => [r.siege, r])
    );
    const sieges: OccupationSiege[] = rawSeats.map((s) => {
      if (!state.isOnline(s.agence)) {
        return { siege: s.siege, etat: "HORS_LIGNE", agenceProprietaire: s.agence, classe: s.classe, reserveParMoi: false };
      }
      const r = resMap.get(s.siege);
      return {
        siege: s.siege,
        etat: r ? "OCCUPE" : "LIBRE",
        agenceProprietaire: s.agence,
        classe: s.classe,
        reserveParMoi: r?.creePar === session.utilisateur.login,
      };
    });
    const occ: OccupationVol = { vol, configuration: cfg, sieges };
    return ok(occ as unknown as T);
  }

  if (method === "POST" && path === "/recherche") {
    const vol = VOLS_INIT.find((v) => v.code === body.codeVol) || VOLS_INIT[0];
    const seats = buildSeatsForVol(vol);
    const taken = new Set(state.reservations.filter((r) => r.codeVol === vol.code).map((r) => r.siege));
    const found = seats.find(
      (s) =>
        state.isOnline(s.agence) &&
        !taken.has(s.siege) &&
        (!body.classe || s.classe.toLowerCase().includes(body.classe.toLowerCase()))
    );
    const res: ResultatRecherche = found
      ? {
          trouve: true,
          siege: found.siege,
          agence: found.agence,
          classe: found.classe,
          prix: found.classe === "Affaires" ? vol.prixAffaires : vol.prixEco,
          trace: [`${session.agence.id} → interrogation locale`, `Place ${found.siege} disponible chez ${found.agence}`],
        }
      : { trouve: false, siege: null, agence: null, classe: null, prix: 0, trace: ["Aucune place disponible."] };
    return ok(res as unknown as T);
  }

  if (method === "GET" && path === "/reservations") {
    const list =
      session.utilisateur.role === "CLIENT"
        ? state.reservations.filter((r) => r.creePar === session.utilisateur.login)
        : state.reservations;
    return ok([...list] as unknown as T);
  }

  if (method === "POST" && path === "/reservations") {
    const vol = VOLS_INIT.find((v) => v.code === body.codeVol);
    if (!vol) return fail("Vol introuvable.");
    const seatMeta = buildSeatsForVol(vol).find((s) => s.siege === body.siege);
    if (!seatMeta) return fail(`Le siège ${body.siege} n'existe pas sur ${vol.typeAvion}.`);
    if (!state.isOnline(seatMeta.agence)) {
      return fail(`L'agence ${seatMeta.agence} est indisponible : impossible de réserver ce siège pour l'instant.`);
    }
    if (state.reservations.some((r) => r.codeVol === vol.code && r.siege === body.siege)) {
      return fail(`Le siège ${body.siege} du vol ${vol.code} est déjà réservé.`);
    }
    if (!body.email || !body.email.includes("@")) {
      return fail(`L'adresse e-mail « ${body.email || ""} » n'est pas valide.`);
    }
    state.seq += 1;
    const now = new Date().toISOString();
    const res: Reservation = {
      id: `R-${seatMeta.agence}-0${state.seq}`,
      codeVol: vol.code,
      siege: body.siege,
      nom: body.nom || "PASSAGER",
      prenom: body.prenom || "Démo",
      nomPassager: `${body.prenom || "Démo"} ${body.nom || "PASSAGER"}`,
      passeport: body.passeport || "CI000001",
      nationalite: body.nationalite || "Ivoirienne",
      email: body.email,
      telephone: body.telephone || "+225 07 00 00 00",
      classe: seatMeta.classe,
      prix: seatMeta.classe === "Affaires" ? vol.prixAffaires : vol.prixEco,
      dateCreation: now,
      dateModification: now,
      agence: seatMeta.agence,
      creePar: session.utilisateur.login,
      statut: "CONFIRMEE",
    };
    state.reservations.push(res);
    state.log(seatMeta.agence, `INFO  Réservation ${res.id} enregistrée (${res.codeVol} siège ${res.siege})`);
    return ok(res as unknown as T, `Réservation ${res.id} enregistrée (siège ${res.siege}).`);
  }

  if (method === "PUT" && path.startsWith("/reservations/")) {
    const id = decodeURIComponent(path.slice(14));
    const idx = state.reservations.findIndex((r) => r.id === id);
    if (idx < 0) return fail("Réservation introuvable.");
    const cur = state.reservations[idx];
    const updated: Reservation = {
      ...cur,
      nom: body.nom || cur.nom,
      prenom: body.prenom || cur.prenom,
      nomPassager: `${body.prenom || cur.prenom} ${body.nom || cur.nom}`,
      passeport: body.passeport || cur.passeport,
      nationalite: body.nationalite || cur.nationalite,
      email: body.email || cur.email,
      telephone: body.telephone || cur.telephone,
      dateModification: new Date().toISOString(),
    };
    state.reservations[idx] = updated;
    return ok(updated as unknown as T, `Réservation ${id} modifiée.`);
  }

  if (method === "DELETE" && path.startsWith("/reservations/")) {
    const id = decodeURIComponent(path.slice(14));
    state.reservations = state.reservations.filter((r) => r.id !== id);
    return ok(null as unknown as T, `Réservation ${id} supprimée.`);
  }

  if (method === "POST" && path === "/passager") {
    const entry = USERS[body.login];
    if (!entry || entry.mdp !== body.motDePasse) {
      return fail("Authentification échouée : identifiant ou mot de passe incorrect.");
    }
    const r = state.reservations.find((x) => x.codeVol === body.codeVol && x.siege === body.siege);
    if (!r) return fail("Aucune réservation sur ce siège.");
    if (entry.user.role === "PILOTE") return fail("Accès refusé : les pilotes ne peuvent pas consulter les données passagers.");
    if (entry.user.role === "CLIENT" && r.creePar !== entry.user.login) {
      return fail("Accès refusé : cette place a été réservée par une autre personne.");
    }
    return ok(r as unknown as T);
  }

  if (method === "GET" && path === "/plans") {
    return ok([...state.plans] as unknown as T);
  }

  if (method === "PUT" && path.startsWith("/plans/")) {
    const code = decodeURIComponent(path.slice(7));
    const p = state.plans.find((x) => x.codeVol === code);
    if (!p) return fail("Plan introuvable.");
    const b = options.body as { niveauVol?: number; commandant?: string; copilote?: string; remarques?: string };
    if (b.niveauVol) p.niveauVol = b.niveauVol;
    if (b.commandant !== undefined) p.commandant = b.commandant;
    if (b.copilote !== undefined) p.copilote = b.copilote;
    if (b.remarques !== undefined) p.remarques = b.remarques;
    p.dateMaj = new Date().toISOString();
    return ok({ ...p } as unknown as T, `Plan de vol ${code} mis à jour.`);
  }

  if (method === "POST" && path.startsWith("/plans/") && path.endsWith("/accepter")) {
    const code = decodeURIComponent(path.slice(7, -9));
    const p = state.plans.find((x) => x.codeVol === code);
    if (!p) return fail("Plan introuvable.");
    p.statut = "ACCEPTE";
    p.dateMaj = new Date().toISOString();
    return ok({ ...p } as unknown as T, `Plan de vol ${code} accepté.`);
  }

  if (method === "GET" && path === "/pilotes") {
    return ok([...PILOTES] as unknown as T);
  }

  if (method === "GET" && path === "/indisponibilites") {
    return ok([...state.indispos] as unknown as T);
  }

  if (method === "POST" && path === "/indisponibilites") {
    const item: Indisponibilite = {
      id: `IND-${Date.now().toString().slice(-4)}`,
      matricule: body.matricule,
      debut: body.debut,
      fin: body.fin,
      motif: body.motif,
      agence: session.agence.id,
    };
    state.indispos.push(item);
    return ok(item as unknown as T, "Indisponibilité enregistrée.");
  }

  if (method === "DELETE" && path.startsWith("/indisponibilites/")) {
    const id = decodeURIComponent(path.slice(18));
    state.indispos = state.indispos.filter((i) => i.id !== id);
    return ok(null as unknown as T, "Indisponibilité supprimée.");
  }

  if (method === "POST" && path === "/planning/optimiser") {
    const cdbs = PILOTES.filter((p) => p.grade === "CDB");
    const opls = PILOTES.filter((p) => p.grade === "OPL");
    const heures: Record<string, number> = {};
    const noms: Record<string, string> = {};
    PILOTES.forEach((p) => {
      heures[p.matricule] = 0;
      noms[p.matricule] = `${p.nomComplet} (${p.grade})`;
    });
    const affectations: Affectation[] = VOLS_INIT.map((v, i) => {
      const cdb = cdbs[i % cdbs.length];
      const opl = opls[i % opls.length];
      const h = +(v.dureeMinutes / 60).toFixed(1);
      heures[cdb.matricule] = +(heures[cdb.matricule] + h).toFixed(1);
      heures[opl.matricule] = +(heures[opl.matricule] + h).toFixed(1);
      return {
        codeVol: v.code,
        trajet: `${v.origine} → ${v.destination}`,
        typeAvion: v.typeAvion,
        debutService: v.depart,
        finService: v.arrivee,
        commandant: cdb.matricule,
        copilote: opl.matricule,
      };
    });
    const vals = Object.values(heures);
    const avg = vals.reduce((a, b) => a + b, 0) / vals.length;
    const sigma = +Math.sqrt(vals.reduce((a, b) => a + (b - avg) ** 2, 0) / vals.length).toFixed(2);
    const res: ResultatPlanning = {
      affectations,
      volsNonCouverts: [],
      heuresParPilote: heures,
      nomsPilotes: noms,
      journal: [
        `Consolidation des indisponibilités (${state.indispos.length} actives)`,
        `${affectations.length}/${VOLS_INIT.length} vols couverts avec équité σ = ${sigma} h`,
      ],
      agencesConsultees: state.agences.filter((a) => a.enLigne).map((a) => a.id),
      ecartTypeHeures: sigma,
      dureeCalculMs: 18,
      noeudsExplores: 142,
      indisponibilitesPrises: state.indispos.length,
    };
    state.dernierPlanning = res;
    state.log("PLT", `INFO  Optimisation planning : ${affectations.length} vols en 18 ms (σ=${sigma} h)`);
    return ok(res as unknown as T);
  }

  if (method === "POST" && path === "/planning/appliquer") {
    if (state.dernierPlanning) {
      for (const a of state.dernierPlanning.affectations) {
        const p = state.plans.find((x) => x.codeVol === a.codeVol);
        if (p) {
          p.commandant = a.commandant;
          p.copilote = a.copilote;
          p.statut = "PROPOSE";
        }
      }
    }
    return ok(null as unknown as T, "Planning appliqué à tous les plans de vol.");
  }

  if (method === "GET" && path === "/reseau") {
    return ok(state.agences.map((a) => ({ ...a })) as unknown as T);
  }

  if (method === "GET" && path === "/supervision") {
    const nodes: NoeudSupervision[] = state.agences.map((a) => ({
      id: a.id,
      nom: a.nom,
      port: a.port,
      enLigne: a.enLigne,
      coordinatrice: Boolean(a.coordinatrice),
      connexionsActives: a.enLigne ? 2 : 0,
      requetesTraitees: state.reqCounts[a.id] || 0,
      persistance: "Mode Démo Cloud (SQLite JDBC en local)",
      nbReservationsLocales: a.enLigne
        ? state.reservations.filter((r) => r.agence === a.id).length
        : -1,
      journaux: state.logs[a.id] || [],
    }));
    return ok(nodes as unknown as T);
  }

  if (method === "POST" && path.startsWith("/supervision/") && path.endsWith("/arreter")) {
    const id = decodeURIComponent(path.slice(13, -8));
    const ag = state.agences.find((a) => a.id === id);
    if (ag) {
      ag.enLigne = false;
      state.log("PLT", `ALERTE Agence ${id} injoignable — passage en mode dégradé`);
      return ok(null as unknown as T, `Agence ${id} arrêtée (panne simulée).`);
    }
    return fail("Agence introuvable.");
  }

  if (method === "POST" && path.startsWith("/supervision/") && path.endsWith("/demarrer")) {
    const id = decodeURIComponent(path.slice(13, -9));
    const ag = state.agences.find((a) => a.id === id);
    if (ag) {
      ag.enLigne = true;
      state.log(id, `INFO  ${ag.nom} redémarrée — port ${ag.port}`);
      state.log("PLT", `INFO  Agence ${id} de nouveau joignable`);
      return ok(null as unknown as T, `Agence ${id} redémarrée.`);
    }
    return fail("Agence introuvable.");
  }

  return fail(`Route non supportée en mode démo : ${method} ${path}`);
}
