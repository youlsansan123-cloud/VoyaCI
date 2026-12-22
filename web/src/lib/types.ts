export type Role = "AGENT" | "CLIENT" | "PILOTE";

export interface AgenceInfo {
  id: string;
  nom: string;
  hote?: string;
  port: number;
  enLigne: boolean;
  latenceMs?: number;
  nbReservations?: number;
  derniereVerification?: string;
  coordinatrice?: boolean;
}

export interface Utilisateur {
  login: string;
  nomComplet: string;
  role: Role;
  roleLibelle: string;
  agence: string | null;
  matriculePilote: string | null;
  email: string;
}

export interface SessionData {
  token: string;
  utilisateur: Utilisateur;
  agence: AgenceInfo;
  coordinatrice: string;
  reseau: AgenceInfo[];
}

export interface Vol {
  code: string;
  origine: string;
  destination: string;
  libelleTrajet: string;
  depart: string;
  arrivee: string;
  dureeMinutes: number;
  typeAvion: string;
  prixEco: number;
  prixAffaires: number;
  statut: string;
  placesTotales: number;
  placesOccupees: number;
}

export interface ConfigurationCabine {
  typeAvion: string;
  rangsAffaires: number;
  rangsEco: number;
  totalRangs: number;
  dispositionAffaires: string;
  dispositionEco: string;
  nombreSieges: number;
  vitesseCroisiereKmh: number;
  consommationKgH: number;
}

export interface OccupationSiege {
  siege: string;
  etat: "LIBRE" | "OCCUPE" | "HORS_LIGNE";
  agenceProprietaire: string;
  classe: string;
  reserveParMoi: boolean;
}

export interface OccupationVol {
  vol: Vol;
  configuration: ConfigurationCabine;
  sieges: OccupationSiege[];
}

export interface Reservation {
  id: string;
  codeVol: string;
  siege: string;
  nom: string;
  prenom: string;
  nomPassager: string;
  passeport: string;
  nationalite: string;
  email: string;
  telephone: string;
  classe: string;
  prix: number;
  dateCreation: string;
  dateModification: string;
  agence: string;
  creePar: string;
  statut: string;
}

export interface ResultatRecherche {
  trouve: boolean;
  siege: string | null;
  agence: string | null;
  classe: string | null;
  prix: number;
  trace: string[];
}

export interface TableauDeBord {
  nbVols: number;
  nbReservationsLocales: number;
  nbReservationsReseau: number;
  placesTotales: number;
  placesOccupees: number;
  chiffreAffairesLocal: number;
  agencesEnLigne: number;
  agencesTotal: number;
  plansAcceptes: number;
  plansTotal: number;
  tauxRemplissageParVol: Record<string, number>;
  dernieresOperations: string[];
}

export interface PointRoute {
  nom: string;
  latitude: number;
  longitude: number;
  aeroport: boolean;
}

export interface PlanDeVol {
  codeVol: string;
  commandant: string | null;
  copilote: string | null;
  route: PointRoute[];
  niveauVol: number;
  distanceKm: number;
  dureeMinutes: number;
  carburantKg: number;
  statut: string;
  remarques: string;
  dateMaj: string | null;
}

export interface Pilote {
  matricule: string;
  nom: string;
  prenom: string;
  nomComplet: string;
  grade: "CDB" | "OPL";
  qualifications: string[];
  heuresVolTotal: number;
}

export interface Indisponibilite {
  id: string;
  matricule: string;
  debut: string;
  fin: string;
  motif: string;
  agence: string;
}

export interface Affectation {
  codeVol: string;
  trajet: string;
  typeAvion: string;
  debutService: string;
  finService: string;
  commandant: string;
  copilote: string;
}

export interface ResultatPlanning {
  affectations: Affectation[];
  volsNonCouverts: string[];
  heuresParPilote: Record<string, number>;
  nomsPilotes: Record<string, string>;
  journal: string[];
  agencesConsultees: string[];
  ecartTypeHeures: number;
  dureeCalculMs: number;
  noeudsExplores: number;
  indisponibilitesPrises: number;
}

export interface NoeudSupervision {
  id: string;
  nom: string;
  port: number;
  enLigne: boolean;
  coordinatrice: boolean;
  connexionsActives: number;
  requetesTraitees: number;
  persistance: string;
  nbReservationsLocales: number;
  journaux: string[];
}

export interface ApiEnvelope<T> {
  succes: boolean;
  message: string;
  donnees: T;
}
