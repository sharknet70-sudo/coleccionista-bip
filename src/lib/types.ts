export type CardCategory =
  | 'Marca'
  | 'Pelicula'
  | 'Personaje'
  | 'Evento'
  | 'Conmemoracion'
  | 'CampanaSocial'
  | 'Organizacion';

export type CardCondition = 'excelente' | 'bueno' | 'danado';

export type SortOrder =
  | 'fecha_asc'
  | 'fecha_desc'
  | 'nombre_asc'
  | 'nombre_desc'
  | 'anios_carpetas'
  | 'nro_orden';

export type AlbumTab = 'catalogo' | 'coleccion' | 'conseguir' | 'repetidas';

export type FontPreset = 'small' | 'normal' | 'large';

export interface BipCard {
  id: string;
  titulo: string;
  fecha: string; // YYYY, YYYY-MM, or YYYY-MM-DD
  nroOrden?: number;
  tipo: CardCategory;
  descripcion: string;
  franjaTexto?: string;
  franjaColor?: string;
  noComercializada?: boolean;
  retirada?: boolean;
  tengo: boolean;
  numSerie: string;
  estado?: CardCondition;
  repetidas: number;
  imgBase64?: string | null;
}

export interface PhysicalPhotos {
  id: string;
  front?: string | null;
  back?: string | null;
}

export interface ParsedBackup {
  datosCatalogo: BipCard[];
  datosFotos: PhysicalPhotos[];
  fotosDescartadas: number;
}

export const CATEGORIES: { key: CardCategory; label: string; plural: string; color: string }[] = [
  { key: 'Marca', label: 'Marca', plural: 'Marcas', color: '#6366f1' },
  { key: 'Pelicula', label: 'Película/Serie', plural: 'Películas/Series', color: '#db2777' },
  { key: 'Personaje', label: 'Personaje', plural: 'Personajes', color: '#a855f7' },
  { key: 'Evento', label: 'Evento', plural: 'Eventos', color: '#0052cc' },
  { key: 'Conmemoracion', label: 'Conmemoración', plural: 'Conmemoraciones', color: '#0891b2' },
  { key: 'CampanaSocial', label: 'Campaña Social', plural: 'Campañas Sociales', color: '#16a34a' },
  { key: 'Organizacion', label: 'Organización', plural: 'Organizaciones', color: '#ea580c' },
];

export const CONDITIONS: Record<
  CardCondition,
  { nombre: string; nivel: number; color: string; desc: string }
> = {
  excelente: {
    nombre: 'Excelente',
    nivel: 3,
    color: '#16a34a',
    desc: 'Como nueva: brillo intacto, sin desgaste, rayas ni marcas, y con los bordes perfectos.',
  },
  bueno: {
    nombre: 'Bueno',
    nivel: 2,
    color: '#eab308',
    desc: 'Tiene desgaste por uso, pero está bien cuidada. Puede tener rayas leves, alguna picadura pequeña o el film de los bordes un poco gastado.',
  },
  danado: {
    nombre: 'Dañada',
    nivel: 1,
    color: '#dc2626',
    desc: 'Tiene daños a simple vista: film despegado o roto, rayas profundas, picaduras notorias o bordes muy gastados.',
  },
};

export const FRANJA_COLORES = [
  { nombre: 'Dorado', hex: '#b8860b' },
  { nombre: 'Rojo', hex: '#dc2626' },
  { nombre: 'Azul', hex: '#0052cc' },
  { nombre: 'Verde', hex: '#16a34a' },
  { nombre: 'Morado', hex: '#7c3aed' },
  { nombre: 'Naranjo', hex: '#ea580c' },
  { nombre: 'Gris', hex: '#64748b' },
];

export const SORT_OPTIONS: { key: SortOrder; label: string }[] = [
  { key: 'fecha_asc', label: 'Fecha (antiguo)' },
  { key: 'fecha_desc', label: 'Fecha (reciente)' },
  { key: 'nombre_asc', label: 'Nombre A-Z' },
  { key: 'nombre_desc', label: 'Nombre Z-A' },
  { key: 'anios_carpetas', label: 'Año' },
  { key: 'nro_orden', label: 'N° de orden' },
];

export const MONTH_NAMES = [
  '',
  'Enero',
  'Febrero',
  'Marzo',
  'Abril',
  'Mayo',
  'Junio',
  'Julio',
  'Agosto',
  'Septiembre',
  'Octubre',
  'Noviembre',
  'Diciembre',
];
